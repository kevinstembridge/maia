package org.maiaframework.amy.config

import org.maiaframework.amy.jira.JiraClient
import org.maiaframework.amy.jira.JiraCredentialException
import org.maiaframework.amy.jira.JiraProperties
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
            CREDENTIALS_REJECTED
        } catch (e: Exception) {
            UNREACHABLE_OR_ERRORING
        }

        cached = Cached(reason, clock.instant().plus(properties.healthCacheTtl))
        return reason

    }


    private companion object {

        const val CREDENTIALS_REJECTED = "credentials rejected"
        const val UNREACHABLE_OR_ERRORING = "unreachable or erroring"

    }


}
