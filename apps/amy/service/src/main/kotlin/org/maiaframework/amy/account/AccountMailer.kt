package org.maiaframework.amy.account

import org.maiaframework.amy.mail.AmyMailProperties
import org.maiaframework.common.logging.getLogger
import org.maiaframework.domain.contact.EmailAddress
import org.maiaframework.mail.EmailFacade
import org.maiaframework.mail.EmailTemplateContext
import org.maiaframework.mail.EmailTemplateLocation
import org.maiaframework.sendgrid.SendGridEmailService
import com.sendgrid.SendGridAPI
import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Service
import org.thymeleaf.TemplateEngine
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale


/**
 * Sends amy's account emails through Maia's email facade. Never throws: a failure is logged (without the link) and
 * reported as false, so the caller can keep the account and tell the system admin to resend.
 */
@Service
class AccountMailer(
    private val sendGridApi: ObjectProvider<SendGridAPI>,
    private val templateEngine: TemplateEngine,
    private val properties: AmyMailProperties
) {


    private val logger = getLogger<AccountMailer>()


    fun sendInvite(name: String, emailAddress: EmailAddress, token: String, expires: Instant): Boolean {

        return send(
            emailAddress, "You are invited to amy", "account-invite", name, token,
            DATE_FORMAT.format(expires)
        )

    }


    fun sendReset(name: String, emailAddress: EmailAddress, token: String, expires: Instant): Boolean {

        return send(
            emailAddress, "Reset your amy password", "account-reset", name, token,
            DATE_TIME_FORMAT.format(expires)
        )

    }


    private fun send(to: EmailAddress, subject: String, template: String, name: String, token: String, expires: String): Boolean {

        try {

            val api = this.sendGridApi.getIfAvailable()
                ?: error("No email sender is configured: set amy.mail.sendgrid-api-key (or use the dev profile)")

            check(this.properties.fromAddress.isNotBlank()) { "amy.mail.from-address is not set" }

            val link = "${this.properties.publicBaseUrl.trimEnd('/')}/set-password?token=$token"

            EmailFacade(SendGridEmailService(api), this.templateEngine).send(
                recipientEmailAddress = to,
                fromAddress = EmailAddress(this.properties.fromAddress),
                subject = subject,
                templateContext = EmailTemplateContext(
                    EmailTemplateLocation(template),
                    mapOf("name" to name, "link" to link, "expires" to expires)
                )
            )

            return true

        } catch (e: Exception) {
            this.logger.error("Could not send the '{}' email to {}: {}", subject, to, e.message)
            return false
        }

    }


    private companion object {

        val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH).withZone(ZoneOffset.UTC)

        val DATE_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy HH:mm 'UTC'", Locale.ENGLISH).withZone(ZoneOffset.UTC)

    }


}
