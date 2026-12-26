package org.maiaframework.sendgrid

import com.sendgrid.Response
import com.sendgrid.SendGridAPI
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.maiaframework.domain.contact.EmailAddress


class SendGridEmailServiceTest {


    private val sendGridApi = mockk<SendGridAPI>()


    private val emailService = SendGridEmailService(sendGridApi)


    @ParameterizedTest
    @ValueSource(ints = [200, 202])
    fun `accepts a successful response`(statusCode: Int) {

        every { sendGridApi.api(any()) } returns Response(statusCode, "", emptyMap())

        sendEmail()

        verify(exactly = 1) { sendGridApi.api(any()) }

    }


    @ParameterizedTest
    @ValueSource(ints = [302, 400, 401, 403, 429, 500])
    fun `throws when SendGrid rejects the email`(statusCode: Int) {

        every { sendGridApi.api(any()) } returns Response(statusCode, "the reason", emptyMap())

        assertThatThrownBy { sendEmail() }
            .isInstanceOfSatisfying(EmailRejectedException::class.java) {
                assertThat(it.statusCode).isEqualTo(statusCode)
                assertThat(it.responseBody).isEqualTo("the reason")
                assertThat(it).hasMessageContaining("$statusCode").hasMessageContaining("the reason")
            }

    }


    private fun sendEmail() {

        this.emailService.send(
            recipientEmailAddress = EmailAddress("recipient@example.com"),
            fromAddress = EmailAddress("sender@example.com"),
            ccAddress = null,
            bccAddress = null,
            subject = "A subject",
            contentType = "text/html",
            messageBody = "A body"
        )

    }


}
