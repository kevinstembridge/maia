package org.maiaframework.sendgrid


/**
 * Indicates that SendGrid refused to accept an email, for example because the API key is missing or has been revoked.
 */
class EmailRejectedException(
    val statusCode: Int,
    val responseBody: String?
) : RuntimeException("SendGrid rejected the email with HTTP status $statusCode: $responseBody")
