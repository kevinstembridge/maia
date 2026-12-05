package org.maiaframework.amy.jira


/**
 * Jira rejected amy's credentials (HTTP 401 or 403). Never retried. The message carries the status code and the
 * configured email, which a system admin may see; it never carries the token.
 */
class JiraCredentialException(val status: Int, val email: String) :
    RuntimeException("amy can't sign in to Jira (HTTP $status, signing in as $email)")


/** Any other failure talking to Jira: unreachable, throttled past the retry cap, an unexpected status or body. */
class JiraRequestException(message: String, cause: Throwable? = null, val status: Int? = null,
    /** For a 400: Jira's own explanation, fit to show a person. */
    val jiraMessage: String? = null
) : RuntimeException(message, cause)
