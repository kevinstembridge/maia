package org.maiaframework.amy.account


/** The one password rule: 12 to 128 characters, not the user's email address or name (without regard to case). */
object PasswordPolicy {

    const val MIN_LENGTH = 12

    const val MAX_LENGTH = 128

    val LENGTH_RANGE = MIN_LENGTH..MAX_LENGTH


    /** The broken rule as a message the person can act on, or null when the password is acceptable. */
    fun violation(password: String, emailAddress: String, name: String): String? {

        return when {
            password.length < MIN_LENGTH -> "The password must be at least $MIN_LENGTH characters long."
            password.length > MAX_LENGTH -> "The password must be at most $MAX_LENGTH characters long."
            password.equals(emailAddress, ignoreCase = true) -> "The password must not be your email address."
            password.equals(name, ignoreCase = true) -> "The password must not be your name."
            else -> null
        }

    }

}
