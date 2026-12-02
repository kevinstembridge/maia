package org.maiaframework.amy.mail

import org.springframework.boot.context.properties.ConfigurationProperties


/**
 * How amy sends email. The from-address and the public base URL (used to build links in emails) are ordinary
 * properties; the SendGrid API key is a secret and comes only from the environment (`AMY_MAIL_SENDGRID_API_KEY`).
 */
@ConfigurationProperties("amy.mail")
class AmyMailProperties(
    val sendgridApiKey: String = "",
    val fromAddress: String = "",
    val publicBaseUrl: String = "http://localhost:3300"
) {


    // Keeps the key out of any log line or exception that prints the properties.
    override fun toString(): String = "AmyMailProperties(fromAddress=$fromAddress, publicBaseUrl=$publicBaseUrl, sendgridApiKey=MASKED)"


}
