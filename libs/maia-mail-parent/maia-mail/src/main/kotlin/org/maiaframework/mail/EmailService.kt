package org.maiaframework.mail

import org.maiaframework.domain.contact.EmailAddress


/**
 * Delivers an email whose body has already been rendered.
 */
interface EmailService {


    fun send(
        recipientEmailAddress: EmailAddress,
        fromAddress: EmailAddress,
        ccAddress: EmailAddress?,
        bccAddress: EmailAddress?,
        subject: String,
        contentType: String,
        messageBody: String
    )


}
