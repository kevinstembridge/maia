package org.maiaframework.amy.jira

import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter


internal object JiraTimestamps {


    // Jira writes offsets without a colon: 2026-03-02T09:15:00.000+0000
    private val jiraFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSxx")


    /**
     * Jira is not consistent: most endpoints give ISO-8601 text, but the bulk changelog gives epoch milliseconds
     * (`1749080124560`), so a text of only digits is read as that.
     */
    fun parse(text: String): Instant {

        if (text.isNotEmpty() && text.all { it.isDigit() }) {
            return Instant.ofEpochMilli(text.toLong())
        }

        return try {
            OffsetDateTime.parse(text, jiraFormat).toInstant()
        } catch (_: Exception) {
            OffsetDateTime.parse(text).toInstant()
        }

    }


}
