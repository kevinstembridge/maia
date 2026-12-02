package org.maiaframework.amy.jira

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration


/**
 * How amy reaches Jira. The base URL and email are ordinary properties; the token is a secret and comes only from the
 * environment (`AMY_JIRA_TOKEN`), never from a file in the repo or the database.
 */
@ConfigurationProperties("amy.jira")
class JiraProperties(
    val baseUrl: String = "",
    val email: String = "",
    val token: String = "",
    val pageSize: Int = 500,
    val maxRetries: Int = 4,
    val retryBaseDelay: Duration = Duration.ofSeconds(2),
    val retryMaxDelay: Duration = Duration.ofSeconds(60),
    val connectTimeout: Duration = Duration.ofSeconds(10),
    val responseTimeout: Duration = Duration.ofSeconds(60),
    /** Connect and response timeout of the health check's single identity call. */
    val healthTimeout: Duration = Duration.ofSeconds(5),
    /** How long the health check's result is reused before Jira is asked again. */
    val healthCacheTtl: Duration = Duration.ofMinutes(1)
) {


    // Keeps the token out of any log line or exception that prints the properties.
    override fun toString(): String = "JiraProperties(baseUrl=$baseUrl, email=$email, token=MASKED)"


}
