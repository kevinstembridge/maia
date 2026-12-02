package org.maiaframework.amy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.contact.EmailAddress
import org.maiaframework.mail.SendGridApiStub
import org.mockito.Mockito
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean


/** A mail outage must not lose the account: the user exists, still invited, and the system admin is told to resend. */
class AccountInviteSendFailureBlackBoxTest : AbstractBlackBoxTest() {


    @MockitoSpyBean
    private lateinit var spiedStub: SendGridApiStub

    @Autowired
    private lateinit var userRepo: UserRepo


    @Test
    fun `a failed send still creates the invited user and says the invite can be resent`() {

        Mockito.doThrow(java.io.UncheckedIOException(java.io.IOException("SendGrid is down"))).`when`(spiedStub).api(Mockito.any(com.sendgrid.Request::class.java) ?: com.sendgrid.Request())
        val email = "outage.${System.nanoTime()}@amy.test"

        val result = send(
            "POST", "/api/amy/admin/users/invite", signedIn(ADMIN_EMAIL, ADMIN_PASSWORD),
            """{"name":"Outage Person","emailAddress":"$email"}"""
        )

        assertThat(result).hasStatus(502)
        assertThat(result.response.contentAsString).contains("The user was created").contains("can be resent")
        val user = this.userRepo.findOneByEmailAddress(EmailAddress(email))
        assertThat(user.state).isEqualTo(UserState.INVITED)
        assertThat(user.inviteExpiresTimestamp).isNotNull()
        assertThat(latestEmailTo(email)).isNull()

    }



    @Test
    fun `a failed resend says so, leaves the user invited and can be retried`() {

        val email = "resend.outage.${System.nanoTime()}@amy.test"
        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        assertThat(send("POST", "/api/amy/admin/users/invite", session, """{"name":"Resend Outage","emailAddress":"$email"}""")).hasStatus(201)
        val id = this.userRepo.findOneByEmailAddress(EmailAddress(email)).id
        val firstToken = tokenEmailedTo(email)

        Mockito.doThrow(java.io.UncheckedIOException(java.io.IOException("SendGrid is down"))).`when`(spiedStub).api(Mockito.any(com.sendgrid.Request::class.java) ?: com.sendgrid.Request())
        val failed = send("POST", "/api/amy/admin/users/$id/resend-invite", session)

        assertThat(failed).hasStatus(502)
        assertThat(failed.response.contentAsString).contains("could not be sent").contains("try again")
        assertThat(this.userRepo.findOneByEmailAddress(EmailAddress(email)).state).isEqualTo(UserState.INVITED)

        Mockito.reset(spiedStub)
        assertThat(send("POST", "/api/amy/admin/users/$id/resend-invite", session)).hasStatus(204)
        assertThat(tokenEmailedTo(email)).isNotEqualTo(firstToken)

    }


}
