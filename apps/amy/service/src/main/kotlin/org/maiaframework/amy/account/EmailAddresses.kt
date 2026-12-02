package org.maiaframework.amy.account


/** How amy writes and checks the email addresses people type: trimmed and lower case, so one address is one account. */
object EmailAddresses {


    private val PATTERN = Regex("""[^@\s]+@[^@\s]+\.[^@\s]+""")


    fun normalise(raw: String): String = raw.trim().lowercase()


    /** The normalised address, or null when it is not a plausible email address. */
    fun normalisedOrNull(raw: String): String? {

        val email = normalise(raw)
        return if (email.length > 320 || !PATTERN.matches(email)) null else email

    }


}
