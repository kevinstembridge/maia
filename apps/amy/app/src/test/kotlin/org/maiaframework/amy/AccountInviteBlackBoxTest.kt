package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.account.InvitationTokens
import org.maiaframework.amy.user.InvitationEntityFilters
import org.maiaframework.amy.user.InvitationPurpose
import org.maiaframework.amy.user.InvitationRepo
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserGroupEntity
import org.maiaframework.amy.user.UserGroupMembershipEntity
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.web.servlet.assertj.MvcTestResult
import java.time.Duration
import java.time.Instant
import java.util.UUID


/** Inviting a person and the open set-password endpoints, seen only from outside: requests, state and emails. */
class AccountInviteBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var invitationRepo: InvitationRepo

    @Autowired
    private lateinit var membershipRepo: UserGroupMembershipRepo

    @Autowired
    private lateinit var userGroupRepo: UserGroupRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    private val suffix = UUID.randomUUID().toString().take(8)

    private lateinit var sysadmin: MockHttpSession


    @BeforeAll
    fun signInSystemAdmin() {

        this.sysadmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

    }


    @Test
    fun `a system admin invites a person who is created invited with nothing and is emailed a link`() {

        val email = "new.person.$suffix@amy.test"

        val result = invite("  Ada Lovelace  ", "  ${email.uppercase()} ")

        assertThat(result).hasStatus(201)
        val user = this.userRepo.findOneByEmailAddress(EmailAddress(email))
        assertThat(user.name).isEqualTo("Ada Lovelace")
        assertThat(user.state).isEqualTo(UserState.INVITED)
        assertThat(user.encryptedPassword).isNull()
        assertThat(user.authorities).isEmpty()
        assertThat(this.membershipRepo.findByUser(user.id)).isEmpty()
        assertThat(user.inviteExpiresTimestamp).isBetween(Instant.now().plus(Duration.ofDays(7)).minusSeconds(60), Instant.now().plus(Duration.ofDays(7)).plusSeconds(60))

        val mail = latestEmailTo(email)!!
        assertThat(mail.subject).isEqualTo("You are invited to amy")
        assertThat(mail.body).contains("Ada Lovelace").contains("http://amy.test/set-password?token=")
        mail.expectFromAddress("amy@amy.test")
        val expiry = java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.ENGLISH)
            .withZone(java.time.ZoneOffset.UTC).format(user.inviteExpiresTimestamp)
        assertThat(mail.body).contains(expiry)

        // Neither the response nor the database holds the token
        val token = tokenEmailedTo(email)
        assertThat(result.response.contentAsString).doesNotContain(token)
        val stored = this.invitationRepo.findAllBy(InvitationEntityFilters().user `eq` user.id).single()
        assertThat(stored.tokenHash).isEqualTo(InvitationTokens.hash(token)).hasSize(64).isNotEqualTo(token)
        assertThat(stored.purpose).isEqualTo(InvitationPurpose.INVITE)
        assertThat(stored.expiresTimestamp).isEqualTo(user.inviteExpiresTimestamp)

    }


    @Test
    fun `the Users blotter lists the invited user with the invite expiry`() {

        val email = "listed.$suffix@amy.test"
        assertThat(invite("Listed Person", email)).hasStatus(201)

        val all = send("GET", "/api/user-blotter/find-all", this.sysadmin)

        assertThat(all).hasStatusOk()
        assertThat(all.response.contentAsString)
            .contains(email, "INVITED", "inviteExpiresTimestamp")
            .doesNotContain("encryptedPassword", "tokenHash")

    }


    @Test
    fun `a duplicate address, an invalid address and an empty name are refused with a clear message`() {

        val email = "dup.$suffix@amy.test"
        assertThat(invite("First", email)).hasStatus(201)

        val duplicate = invite("Second", email.uppercase())
        assertThat(duplicate).hasStatus(409)
        assertThat(duplicate.response.contentAsString).contains("already exists")

        // The seeded system admin is an account too
        assertThat(invite("Impostor", ADMIN_EMAIL)).hasStatus(409)

        val invalid = invite("Someone", "not-an-email")
        assertThat(invalid).hasStatus(400)
        assertThat(invalid.response.contentAsString).contains("valid email address")

        val noName = invite("   ", "noname.$suffix@amy.test")
        assertThat(noName).hasStatus(400)
        assertThat(noName.response.contentAsString).contains("Enter a name")
        assertThat(this.userRepo.existsByEmailAddress(EmailAddress("noname.$suffix@amy.test"))).isFalse()

    }


    @Test
    fun `an unknown, used and expired link all give the same answer`() {

        val email = "links.$suffix@amy.test"
        assertThat(invite("Link Person", email)).hasStatus(201)
        val token = tokenEmailedTo(email)

        val valid = checkLink(token)
        assertThat(valid).hasStatusOk()
        assertThat(valid).bodyJson().extractingPath("$.emailAddress").isEqualTo(email)

        val unknown = checkLink("not-a-real-token")

        // Expired
        this.jdbcTemplate.update(
            "update amy.invitation set expires_timestamp = now() - interval '1 second' where token_hash = ?",
            InvitationTokens.hash(token)
        )
        val expired = checkLink(token)

        assertThat(unknown).hasStatus(410)
        assertThat(expired).hasStatus(410)
        assertThat(expired.response.contentAsString).isEqualTo(unknown.response.contentAsString)
        assertThat(unknown.response.contentAsString).contains("This link is no longer valid. Ask a system admin to send a new invite")

        // Used
        this.jdbcTemplate.update(
            "update amy.invitation set expires_timestamp = now() + interval '1 day' where token_hash = ?",
            InvitationTokens.hash(token)
        )
        assertThat(setPassword(token, "a-fine-password-123")).hasStatus(204)
        val used = checkLink(token)
        assertThat(used).hasStatus(410)
        assertThat(used.response.contentAsString).isEqualTo(unknown.response.contentAsString)
        assertThat(setPassword(token, "another-fine-password-123")).hasStatus(410)

    }


    @Test
    fun `each password rule is refused with a message naming it and the link stays usable`() {

        val email = "rules.$suffix@amy.test"
        assertThat(invite("Grace Hopper", email)).hasStatus(201)
        val token = tokenEmailedTo(email)

        fun refused(password: String, message: String) {
            val result = setPassword(token, password)
            assertThat(result).hasStatus(400)
            assertThat(result.response.contentAsString).contains(message)
        }

        refused("short-pw", "at least 12 characters")
        refused("x".repeat(129), "at most 128 characters")
        refused(email, "must not be your email address")
        refused(email.uppercase(), "must not be your email address")
        refused("grace hopper", "must not be your name")
        refused("GRACE HOPPER", "must not be your name")

        assertThat(this.userRepo.findOneByEmailAddress(EmailAddress(email)).state).isEqualTo(UserState.INVITED)
        assertThat(checkLink(token)).hasStatusOk()

        // The edges of the length range are fine
        assertThat(setPassword(token, "x".repeat(128))).hasStatus(204)

    }


    @Test
    fun `setting a password activates the user, uses the token up and does not sign the person in`() {

        val email = "joiner.$suffix@amy.test"
        assertThat(invite("Join Er", email)).hasStatus(201)
        val token = tokenEmailedTo(email)

        // Invited people cannot sign in yet
        assertThat(login(email, "a-fine-password-123")).hasStatus(423)

        val result = setPassword(token, "a-fine-password-123")

        assertThat(result).hasStatus(204)
        assertThat(result.response.getHeaders("Set-Cookie").filter { it.startsWith("JSESSIONID") || it.startsWith("SESSION") }).isEmpty()
        val user = this.userRepo.findOneByEmailAddress(EmailAddress(email))
        assertThat(user.state).isEqualTo(UserState.ACTIVE)
        assertThat(user.inviteExpiresTimestamp).isNull()
        assertThat(user.encryptedPassword).isNotNull().doesNotContain("a-fine-password-123")
        assertThat(this.passwordEncoder.matches("a-fine-password-123", user.encryptedPassword)).isTrue()
        assertThat(this.invitationRepo.findAllBy(InvitationEntityFilters().user `eq` user.id).all { it.usedTimestamp != null }).isTrue()

        assertThat(login(email, "a-fine-password-123")).hasStatusOk()

    }


    @Test
    fun `two simultaneous submissions of one link cannot both succeed`() {

        val pool = java.util.concurrent.Executors.newFixedThreadPool(2)

        try {

            repeat(5) { round ->

                val email = "race$round.$suffix@amy.test"
                assertThat(invite("Race Person", email)).hasStatus(201)
                val token = tokenEmailedTo(email)

                val start = java.util.concurrent.CountDownLatch(1)
                val attempts = listOf("first-fine-password-123", "second-fine-password-123").map { password ->
                    pool.submit<Int> {
                        start.await()
                        setPassword(token, password).response.status
                    }
                }
                start.countDown()

                val statuses = attempts.map { it.get() }.sorted()

                assertThat(statuses).`as`("round $round").containsExactly(204, 410)

                // Exactly one of the two passwords is the one that was stored
                val stored = this.userRepo.findOneByEmailAddress(EmailAddress(email)).encryptedPassword
                val matching = listOf("first-fine-password-123", "second-fine-password-123")
                    .count { this.passwordEncoder.matches(it, stored) }
                assertThat(matching).isEqualTo(1)

            }

        } finally {
            pool.shutdownNow()
        }

    }


    @Test
    fun `sign-in answers for each state of an account, before and after the account flow`() {

        val email = "states.$suffix@amy.test"
        val password = "a-fine-password-123"

        // Invited: locked, whatever the password
        assertThat(invite("State Person", email)).hasStatus(201)
        assertThat(login(email, password)).hasStatus(423)
        assertThat(login(email, "wrong-password-entirely")).hasStatus(423)

        // Active: the right password works, a wrong one is plainly refused
        assertThat(setPassword(tokenEmailedTo(email), password)).hasStatus(204)
        assertThat(login(email, password)).hasStatusOk()
        assertThat(login(email, "wrong-password-entirely")).hasStatus(401)

        // Deactivated: locked again
        val id = this.userRepo.findOneByEmailAddress(EmailAddress(email)).id
        assertThat(send("POST", "/api/amy/admin/users/$id/deactivate", this.sysadmin)).hasStatus(204)
        assertThat(login(email, password)).hasStatus(423)
        assertThat(login(email, "wrong-password-entirely")).hasStatus(423)

    }


    @Test
    fun `the open endpoints need the CSRF token like login does`() {

        val email = "csrf.$suffix@amy.test"
        assertThat(invite("Csrf Person", email)).hasStatus(201)
        val token = tokenEmailedTo(email)

        val noCsrf = mockMvc.post().uri("/api/amy/open/set-password")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""{"token":"$token","password":"a-fine-password-123"}""")
            .exchange()
        val noCsrfCheck = mockMvc.post().uri("/api/amy/open/set-password/check")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""{"token":"$token"}""")
            .exchange()

        assertThat(noCsrf).hasStatus(403)
        assertThat(noCsrfCheck).hasStatus(403)
        assertThat(checkLink(token)).hasStatusOk()

    }


    @Test
    fun `account endpoints by kind of user`() {

        val ordinary = createActiveUser("ordinary", emptyList(), null)
        val projectAdmin = createActiveUser("padmin", emptyList(), "AMY_PROJECT_ADMIN")
        val viewer = createActiveUser("viewer", emptyList(), "AMY_PROJECT_VIEW")

        fun invitingAs(session: MockHttpSession?, n: String): Int =
            send("POST", "/api/amy/admin/users/invite", session ?: MockHttpSession(), """{"name":"T $n","emailAddress":"table.$n.$suffix@amy.test"}""").response.status

        assertThat(invitingAs(null, "anon")).isIn(401, 403)
        assertThat(invitingAs(signedIn(ordinary, PASSWORD), "ordinary")).isEqualTo(403)
        assertThat(invitingAs(signedIn(projectAdmin, PASSWORD), "padmin")).isEqualTo(403)
        assertThat(invitingAs(signedIn(viewer, PASSWORD), "viewer")).isEqualTo(403)
        assertThat(invitingAs(this.sysadmin, "sysadmin")).isEqualTo(201)
        for (n in listOf("anon", "ordinary", "padmin", "viewer")) {
            assertThat(this.userRepo.existsByEmailAddress(EmailAddress("table.$n.$suffix@amy.test"))).isFalse()
        }

        // The Users blotter is system admin only too
        assertThat(send("GET", "/api/user-blotter/find-all", signedIn(projectAdmin, PASSWORD))).hasStatus(403)
        assertThat(send("GET", "/api/user-blotter/find-all", MockHttpSession()).response.status).isIn(401, 403)

        // The open endpoints answer anyone, signed in or not
        for (session in listOf(MockHttpSession(), signedIn(viewer, PASSWORD), this.sysadmin)) {
            assertThat(send("POST", "/api/amy/open/set-password/check", session, """{"token":"nope"}""")).hasStatus(410)
        }

    }


    private fun invite(name: String, email: String): MvcTestResult {

        return send("POST", "/api/amy/admin/users/invite", this.sysadmin, """{"name":"$name","emailAddress":"$email"}""")

    }


    private fun checkLink(token: String): MvcTestResult {

        return send("POST", "/api/amy/open/set-password/check", MockHttpSession(), """{"token":"$token"}""")

    }


    private fun setPassword(token: String, password: String): MvcTestResult {

        return send("POST", "/api/amy/open/set-password", MockHttpSession(), """{"token":"$token","password":"$password"}""")

    }


    private fun createActiveUser(name: String, authorities: List<String>, groupAuthority: String?): String {

        val email = "$name.$suffix@amy.test"
        val user = UserEntity.newInstance(
            authorities = authorities.map { Authority(it) },
            emailAddress = EmailAddress(email),
            encryptedPassword = this.passwordEncoder.encode(PASSWORD),
            inviteExpiresTimestamp = null,
            name = name,
            state = UserState.ACTIVE
        )
        this.userRepo.insert(user)

        if (groupAuthority != null) {
            val group = UserGroupEntity.newInstance(listOf(Authority(groupAuthority)), null, "$name group $suffix")
            this.userGroupRepo.insert(group)
            this.membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = user.id, userGroup = group.id))
        }

        return email

    }


    private companion object {

        const val PASSWORD = "a-black-box-password-123"

    }


}
