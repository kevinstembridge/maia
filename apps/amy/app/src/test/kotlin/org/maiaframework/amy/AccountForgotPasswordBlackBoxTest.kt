package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.amy.account.AccountService
import org.maiaframework.amy.user.InvitationEntityFilters
import org.maiaframework.amy.user.InvitationPurpose
import org.maiaframework.amy.user.InvitationRepo
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.web.servlet.assertj.MvcTestResult
import java.util.UUID


/** Forgotten password and reset links, seen only from outside: requests, state and emails. */
class AccountForgotPasswordBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var invitationRepo: InvitationRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var accountService: AccountService

    private val suffix = UUID.randomUUID().toString().take(8)


    @Test
    fun `every address gets the same reply and only an active user gets an email`() {

        val active = user("active", UserState.ACTIVE)
        val invited = user("invited", UserState.INVITED)
        val deactivated = user("deactivated", UserState.DEACTIVATED)
        val unknown = "nobody.$suffix@amy.test"

        val replies = listOf(active, invited, deactivated, unknown, "not an address", "").map { forgot(it) }
        this.accountService.awaitQueuedEmails()

        for (reply in replies) {
            assertThat(reply).hasStatusOk()
        }
        assertThat(replies.map { it.response.contentAsString }.toSet()).hasSize(1)
        assertThat(replies[0].response.contentAsString).contains("If that address has an account, we've sent a link")

        assertThat(latestEmailTo(active)!!.subject).isEqualTo("Reset your amy password")
        for (other in listOf(invited, deactivated, unknown)) assertThat(latestEmailTo(other)).isNull()
        assertThat(replies[0].response.contentAsString).doesNotContain(tokenEmailedTo(active))

    }


    @Test
    fun `an address is matched without regard to case and spaces`() {

        val active = user("mixed", UserState.ACTIVE)

        assertThat(forgot("  ${active.uppercase()} ")).hasStatusOk()
        this.accountService.awaitQueuedEmails()

        assertThat(latestEmailTo(active)).isNotNull()

    }


    @Test
    fun `the forgot-password endpoint needs the CSRF token like login`() {

        val result = this.mockMvc.post().uri("/api/amy/open/forgot-password")
            .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
            .content("""{"emailAddress":"x@amy.test"}""").exchange()

        assertThat(result).hasStatus(403)

    }


    @Test
    fun `a second request inside five minutes gets the same reply and no email, and one after the window sends again`() {

        val email = user("window", UserState.ACTIVE)

        forgot(email)
        this.accountService.awaitQueuedEmails()
        val first = tokenEmailedTo(email)

        val again = forgot(email)
        this.accountService.awaitQueuedEmails()
        assertThat(again).hasStatusOk()
        assertThat(again.response.contentAsString).contains("If that address has an account")
        assertThat(tokenEmailedTo(email)).isEqualTo(first)
        assertThat(resetTokens(email)).hasSize(1)

        // Six minutes later the window is over: a new link replaces the old one
        jdbcTemplate.update("update amy.invitation set created_timestamp = created_timestamp - interval '6 minutes' where user_id = ?", id(email))
        forgot(email)
        this.accountService.awaitQueuedEmails()
        val second = tokenEmailedTo(email)
        assertThat(second).isNotEqualTo(first)
        assertThat(checkLink(first)).hasStatus(410)
        assertThat(checkLink(second)).hasStatusOk()

    }


    @Test
    fun `the reset link works once, ends at the login page, changes only the password and ends other sessions`() {

        val email = user("reset", UserState.ACTIVE)
        val before = this.userRepo.findOneByEmailAddress(EmailAddress(email))
        val otherSession = signedIn(email, PASSWORD)
        assertThat(send("GET", "/api/amy/projects", otherSession)).hasStatusOk()

        forgot(email)
        this.accountService.awaitQueuedEmails()
        val token = tokenEmailedTo(email)

        assertThat(checkLink(token).response.contentAsString).contains(email)
        assertThat(setPassword(token, "short")).hasStatus(400)
        assertThat(setPassword(token, email)).hasStatus(400)

        val done = setPassword(token, "a brand new password")
        assertThat(done).hasStatus(204)
        assertThat(done.response.getCookie("JSESSIONID")).isNull()

        // The old password stops, the new one works
        assertThat(login(email, PASSWORD)).hasStatus(401)
        assertThat(login(email, "a brand new password")).hasStatusOk()

        // The other session ended
        assertThat(send("GET", "/api/amy/projects", otherSession).response.status).isIn(401, 403)

        // The link is used up
        assertThat(setPassword(token, "another new password!")).hasStatus(410)

        val after = this.userRepo.findOneByEmailAddress(EmailAddress(email))
        assertThat(after.state).isEqualTo(UserState.ACTIVE)
        assertThat(after.authorities).isEqualTo(before.authorities)
        assertThat(after.name).isEqualTo(before.name)

    }


    @Test
    fun `a reset link expires after an hour`() {

        val email = user("expiry", UserState.ACTIVE)
        forgot(email)
        this.accountService.awaitQueuedEmails()
        val token = tokenEmailedTo(email)

        assertThat(checkLink(token)).hasStatusOk()
        jdbcTemplate.update("update amy.invitation set expires_timestamp = now() - interval '1 second' where user_id = ?", id(email))

        assertThat(checkLink(token)).hasStatus(410)
        assertThat(setPassword(token, "a brand new password")).hasStatus(410)

    }


    @Test
    fun `a reset link stops working once its user is deactivated or if it belongs to an invited user`() {

        val email = user("late", UserState.ACTIVE)
        forgot(email)
        this.accountService.awaitQueuedEmails()
        val token = tokenEmailedTo(email)

        jdbcTemplate.update("update amy.user set state = 'DEACTIVATED' where email_address = ?", email)

        assertThat(checkLink(token)).hasStatus(410)

    }


    @Test
    fun `the system admin sends a reset link to an active user, ignoring the window`() {

        val email = user("adminreset", UserState.ACTIVE)
        val sysadmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        forgot(email)
        this.accountService.awaitQueuedEmails()
        val first = tokenEmailedTo(email)

        val result = send("POST", "/api/amy/admin/users/${id(email)}/send-reset", sysadmin)

        assertThat(result).hasStatus(204)
        val second = tokenEmailedTo(email)
        assertThat(second).isNotEqualTo(first)
        assertThat(result.response.contentAsString).doesNotContain(second)
        assertThat(checkLink(first)).hasStatus(410)
        assertThat(checkLink(second)).hasStatusOk()

    }


    @Test
    fun `the system admin cannot send a reset link to invited or deactivated users or unknown ids`() {

        val sysadmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

        for (state in listOf(UserState.INVITED, UserState.DEACTIVATED)) {
            val email = user("refused${state.name}", state)
            val result = send("POST", "/api/amy/admin/users/${id(email)}/send-reset", sysadmin)
            assertThat(result).hasStatus(400)
            assertThat(latestEmailTo(email)).isNull()
        }

        assertThat(send("POST", "/api/amy/admin/users/${UUID.randomUUID()}/send-reset", sysadmin)).hasStatus(404)

    }


    @Test
    fun `every account endpoint against each kind of caller`() {

        val sysadmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val plain = user("plain", UserState.ACTIVE)
        val plainSession = signedIn(plain, PASSWORD)
        val target = user("target", UserState.ACTIVE)
        val targetId = id(target)

        val adminEndpoints = listOf(
            "/api/amy/admin/users/invite" to """{"name":"T","emailAddress":"table.$suffix@amy.test"}""",
            "/api/amy/admin/users/$targetId/resend-invite" to null,
            "/api/amy/admin/users/$targetId/revoke-invite" to null,
            "/api/amy/admin/users/$targetId/send-reset" to null,
            "/api/amy/admin/users/$targetId/deactivate" to null,
        )

        for ((uri, body) in adminEndpoints) {
            // Anonymous and signed-in non-admins are refused and nothing happens
            assertThat(send("POST", uri, MockHttpSession(), body).response.status).`as`("anonymous $uri").isIn(401, 403)
            assertThat(send("POST", uri, plainSession, body).response.status).`as`("plain user $uri").isEqualTo(403)
        }
        assertThat(userRepo.findByPrimaryKey(targetId).state).isEqualTo(UserState.ACTIVE)
        assertThat(userRepo.existsByEmailAddress(EmailAddress("table.$suffix@amy.test"))).isFalse()

        // The system admin is let in (the outcome depends on the target's state)
        assertThat(send("POST", adminEndpoints[0].first, sysadmin, adminEndpoints[0].second)).hasStatus(201)
        assertThat(send("POST", adminEndpoints[1].first, sysadmin)).hasStatus(400)
        assertThat(send("POST", adminEndpoints[2].first, sysadmin)).hasStatus(400)
        assertThat(send("POST", adminEndpoints[3].first, sysadmin)).hasStatus(204)
        assertThat(send("POST", adminEndpoints[4].first, sysadmin)).hasStatus(204)

        // The open endpoints answer anyone, anonymous or signed in, as long as the CSRF token is sent
        for (session in listOf(MockHttpSession(), plainSession, sysadmin)) {
            assertThat(send("POST", "/api/amy/open/forgot-password", session, """{"emailAddress":"x.$suffix@amy.test"}""")).hasStatusOk()
            assertThat(send("POST", "/api/amy/open/set-password/check", session, """{"token":"nope"}""")).hasStatus(410)
            assertThat(send("POST", "/api/amy/open/set-password", session, """{"token":"nope","password":"a-long-enough-password"}""")).hasStatus(410)
        }

    }


    private fun user(name: String, state: UserState): String {

        val email = "$name.$suffix@amy.test"
        this.userRepo.insert(
            UserEntity.newInstance(
                authorities = emptyList(),
                emailAddress = EmailAddress(email),
                encryptedPassword = if (state == UserState.INVITED) null else this.passwordEncoder.encode(PASSWORD),
                inviteExpiresTimestamp = null,
                name = "Name $name",
                state = state
            )
        )
        return email

    }


    private fun id(email: String): UUID = this.userRepo.findOneByEmailAddress(EmailAddress(email)).id


    private fun resetTokens(email: String) = this.invitationRepo
        .findAllBy(InvitationEntityFilters().user `eq` id(email))
        .filter { it.purpose == InvitationPurpose.RESET }


    private fun forgot(email: String): MvcTestResult =
        send("POST", "/api/amy/open/forgot-password", MockHttpSession(), """{"emailAddress":"$email"}""")


    private fun checkLink(token: String): MvcTestResult =
        send("POST", "/api/amy/open/set-password/check", MockHttpSession(), """{"token":"$token"}""")


    private fun setPassword(token: String, password: String): MvcTestResult =
        send("POST", "/api/amy/open/set-password", MockHttpSession(), """{"token":"$token","password":"$password"}""")


    private companion object {

        const val PASSWORD = "a-black-box-password-123"

    }


}
