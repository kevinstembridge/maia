package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.user.InvitationEntityFilters
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.web.servlet.assertj.MvcTestResult
import org.maiaframework.amy.user.InvitationRepo
import java.util.UUID


/** Resending and revoking invites, seen only from outside: requests, state and emails. */
class AccountResendRevokeBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var invitationRepo: InvitationRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    private val suffix = UUID.randomUUID().toString().take(8)

    private lateinit var sysadmin: MockHttpSession


    @BeforeAll
    fun signInSystemAdmin() {

        this.sysadmin = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)

    }


    @Test
    fun `resend makes a new token and email and every earlier link stops working`() {

        val email = "resend.$suffix@amy.test"
        val id = invitedUser("Re Send", email)
        val first = tokenEmailedTo(email)

        val result = post(id, "resend-invite")

        assertThat(result).hasStatus(204)
        val second = tokenEmailedTo(email)
        assertThat(second).isNotEqualTo(first)
        assertThat(latestEmailTo(email)!!.subject).isEqualTo("You are invited to amy")
        assertThat(result.response.contentAsString).doesNotContain(second)
        assertThat(checkLink(first)).hasStatus(410)
        assertThat(checkLink(second)).hasStatusOk()
        assertThat(setPassword(first, "a-fine-password-123")).hasStatus(410)
        assertThat(this.userRepo.findByPrimaryKey(id).inviteExpiresTimestamp).isNotNull()
        assertThat(this.invitationRepo.findAllBy(InvitationEntityFilters().user `eq` id).count { it.usedTimestamp == null }).isEqualTo(1)

        // The new link works
        assertThat(setPassword(second, "a-fine-password-123")).hasStatus(204)
        assertThat(this.userRepo.findByPrimaryKey(id).state).isEqualTo(UserState.ACTIVE)

    }


    @Test
    fun `revoke kills every link, keeps the user invited, and a later resend works`() {

        val email = "revoke.$suffix@amy.test"
        val id = invitedUser("Re Voke", email)
        val token = tokenEmailedTo(email)

        val result = post(id, "revoke-invite")

        assertThat(result).hasStatus(204)
        val user = this.userRepo.findByPrimaryKey(id)
        assertThat(user.state).isEqualTo(UserState.INVITED)
        assertThat(user.inviteExpiresTimestamp).isNull()
        assertThat(this.invitationRepo.findAllBy(InvitationEntityFilters().user `eq` id).all { it.usedTimestamp != null }).isTrue()
        val gone = checkLink(token)
        assertThat(gone).hasStatus(410)
        assertThat(gone.response.contentAsString).contains("This link is no longer valid. Ask a system admin to send a new invite")
        assertThat(setPassword(token, "a-fine-password-123")).hasStatus(410)

        // Revoking again is harmless; resend brings the user back to an outstanding invite
        assertThat(post(id, "revoke-invite")).hasStatus(204)
        assertThat(post(id, "resend-invite")).hasStatus(204)
        val fresh = tokenEmailedTo(email)
        assertThat(fresh).isNotEqualTo(token)
        assertThat(checkLink(fresh)).hasStatusOk()
        assertThat(this.userRepo.findByPrimaryKey(id).inviteExpiresTimestamp).isNotNull()

    }


    @Test
    fun `resend and revoke are refused for active and deactivated users and unknown ids`() {

        val active = userWithState("active", UserState.ACTIVE)
        val deactivated = userWithState("deactivated", UserState.DEACTIVATED)

        for ((id, email) in listOf(active, deactivated)) {
            for (action in listOf("resend-invite", "revoke-invite")) {
                val result = post(id, action)
                assertThat(result).hasStatus(400)
                assertThat(result.response.contentAsString).contains("only be")
            }
            assertThat(latestEmailTo(email)).isNull()
        }
        assertThat(this.userRepo.findByPrimaryKey(active.first).state).isEqualTo(UserState.ACTIVE)
        assertThat(this.userRepo.findByPrimaryKey(deactivated.first).state).isEqualTo(UserState.DEACTIVATED)

        assertThat(post(UUID.randomUUID(), "resend-invite")).hasStatus(404)
        assertThat(post(UUID.randomUUID(), "revoke-invite")).hasStatus(404)

    }


    @Test
    fun `only a system admin may resend or revoke`() {

        val email = "guarded.$suffix@amy.test"
        val id = invitedUser("Guarded", email)
        val other = userWithState("other", UserState.ACTIVE).second

        for (action in listOf("resend-invite", "revoke-invite")) {
            assertThat(send("POST", "/api/amy/admin/users/$id/$action", MockHttpSession()).response.status).isIn(401, 403)
            assertThat(send("POST", "/api/amy/admin/users/$id/$action", signedIn(other, PASSWORD))).hasStatus(403)
        }
        assertThat(this.userRepo.findByPrimaryKey(id).inviteExpiresTimestamp).isNotNull()
        assertThat(checkLink(tokenEmailedTo(email))).hasStatusOk()

    }


    private fun invitedUser(name: String, email: String): UUID {

        val result = send("POST", "/api/amy/admin/users/invite", this.sysadmin, """{"name":"$name","emailAddress":"$email"}""")
        assertThat(result).hasStatus(201)
        return this.userRepo.findOneByEmailAddress(EmailAddress(email)).id

    }


    private fun userWithState(name: String, state: UserState): Pair<UUID, String> {

        val email = "$name.$suffix@amy.test"
        val user = UserEntity.newInstance(
            authorities = emptyList(),
            emailAddress = EmailAddress(email),
            encryptedPassword = this.passwordEncoder.encode(PASSWORD),
            inviteExpiresTimestamp = null,
            name = name,
            state = state
        )
        this.userRepo.insert(user)
        return user.id to email

    }


    private fun post(id: UUID, action: String): MvcTestResult = send("POST", "/api/amy/admin/users/$id/$action", this.sysadmin)


    private fun checkLink(token: String): MvcTestResult =
        send("POST", "/api/amy/open/set-password/check", MockHttpSession(), """{"token":"$token"}""")


    private fun setPassword(token: String, password: String): MvcTestResult =
        send("POST", "/api/amy/open/set-password", MockHttpSession(), """{"token":"$token","password":"$password"}""")


    private companion object {

        const val PASSWORD = "a-black-box-password-123"

    }


}
