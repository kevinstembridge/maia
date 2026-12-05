package org.maiaframework.amy.project

import org.maiaframework.amy.jira.JiraClient
import org.maiaframework.amy.jira.JiraFilter
import org.maiaframework.amy.jira.JiraRequestException
import org.springframework.stereotype.Component


/** A Jira filter resolved for use as an Amy project's scope: its current JQL (no ORDER BY). */
class FilterScope(val filter: JiraFilter, val jql: String, val usesCurrentUser: Boolean)


/**
 * The one place that reads a project's Jira filter from Jira and turns it into a scope. What a missing filter means
 * differs by caller (a 400 refusal on save, a 409 "filter changed" on a pull), so the caller supplies the exception.
 */
@Component
class FilterScopeResolver(private val jira: JiraClient) {


    /**
     * The filter's current scope. [refuse] builds the exception for a filter Jira has no usable scope for, given a
     * message the person can act on: it is gone or not shared (404), its id is not accepted (400), or it has no query.
     * Any other Jira failure propagates unchanged.
     */
    fun resolve(filterId: String, refuse: (message: String) -> RuntimeException): FilterScope {

        val filter = try {
            this.jira.filter(filterId)
        } catch (e: JiraRequestException) {
            when (e.status) {
                404 -> throw refuse("Jira has no filter with id '$filterId', or it is not shared with amy.")
                400 -> throw refuse("Jira did not accept the filter id '$filterId': ${e.jiraMessage ?: e.message}")
                else -> throw e
            }
        }

        val jql = ScopeJql.of(filter.jql)
            ?: throw refuse("The Jira filter '${filter.name}' has no query to scope a project by.")

        return FilterScope(filter, jql, ScopeJql.usesCurrentUser(jql))

    }


    /** The filter as Jira shows it now, or null when Jira cannot show it (for display only). */
    fun find(filterId: String?): JiraFilter? {

        if (filterId == null) return null

        return try {
            this.jira.filter(filterId)
        } catch (e: RuntimeException) {
            null
        }

    }


    companion object {

        /** A request's filter id with surrounding blanks removed; null when none was given. */
        fun normalised(filterId: String?): String? = filterId?.trim()?.ifEmpty { null }

    }


}


/** The JQL that bounds an Amy project: its Jira filter's JQL with any ORDER BY removed. */
object ScopeJql {


    private val CURRENT_USER = Regex("\\bcurrentUser\\s*\\(\\s*\\)", RegexOption.IGNORE_CASE)


    private val ORDER_BY = Regex("order\\s+by\\b", RegexOption.IGNORE_CASE)


    /** The filter's JQL without any ORDER BY, or null when nothing is left: then the board is the scope. */
    fun of(jql: String): String? {

        val cut = orderByStart(jql)

        return (if (cut < 0) jql else jql.substring(0, cut)).trim().ifEmpty { null }

    }


    fun usesCurrentUser(jql: String): Boolean = CURRENT_USER.containsMatchIn(jql)


    /** Where the first ORDER BY outside a quoted string and not part of a longer word begins, or -1. */
    private fun orderByStart(jql: String): Int {

        var quote: Char? = null
        var i = 0

        while (i < jql.length) {
            val c = jql[i]
            when {
                quote != null -> when (c) {
                    '\\' -> i++
                    quote -> quote = null
                }
                c == '"' || c == '\'' -> quote = c
                isWordStart(jql, i) && ORDER_BY.matchesAt(jql, i) -> return i
            }
            i++
        }

        return -1

    }


    private fun isWordStart(jql: String, i: Int): Boolean = i == 0 || !(jql[i - 1].isLetterOrDigit() || jql[i - 1] == '_')


}
