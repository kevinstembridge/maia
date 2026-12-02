package org.maiaframework.amy.config

import org.maiaframework.amy.jira.JiraClient
import org.maiaframework.amy.jira.JiraCredentialException
import org.maiaframework.amy.jira.JiraProperties
import org.maiaframework.amy.jira.JiraRequestException
import org.maiaframework.common.logging.getLogger
import org.springframework.boot.health.contributor.AbstractHealthIndicator
import org.springframework.boot.health.contributor.Health
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Instant


/**
 * Reports whether amy can reach Jira and sign in, with one identity call (no retries, short timeout) whose result is
 * reused for [JiraProperties.healthCacheTtl]. The reason is one of two fixed phrases: it never carries the token, the
 * account email or anything Jira said.
 */
@Component("jira")
class JiraHealthIndicator(
    private val jiraClient: JiraClient,
    private val properties: JiraProperties,
    private val clock: Clock
) : AbstractHealthIndicator() {


    private class Cached(val reason: String?, val expiresAt: Instant)


    @Volatile
    private var cached: Cached? = null


    /** Forgets the cached result so the next probe asks Jira. */
    fun clearCache() {

        cached = null

    }


    override fun doHealthCheck(builder: Health.Builder) {

        val reason = reason()

        if (reason == null) builder.up() else builder.down().withDetail("reason", reason)

    }


    @Synchronized
    private fun reason(): String? {

        val now = clock.instant()
        cached?.takeIf { now.isBefore(it.expiresAt) }?.let { return it.reason }

        val reason = try {
            jiraClient.myself()
            null
        } catch (e: JiraCredentialException) {
            logFailure(e, e.status)
            CREDENTIALS_REJECTED
        } catch (e: Exception) {
            logFailure(e, (e as? JiraRequestException)?.status)
            UNREACHABLE_OR_ERRORING
        }

        cached = Cached(reason, clock.instant().plus(properties.healthCacheTtl))
        return reason

    }


    /** Only the exception class and the HTTP status: the message, URL, email and any body could carry a secret. */
    private fun logFailure(e: Exception, status: Int?) {

        logger.warn("Jira health check failed: {} (HTTP status {})", e.javaClass.simpleName, status ?: "none")

    }


    private val logger = getLogger<JiraHealthIndicator>()


    private companion object {

        const val CREDENTIALS_REJECTED = "credentials rejected"
        const val UNREACHABLE_OR_ERRORING = "unreachable or erroring"

    }


}
