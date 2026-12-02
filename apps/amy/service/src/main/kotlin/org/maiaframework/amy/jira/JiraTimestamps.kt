package org.maiaframework.amy.jira

import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter


internal object JiraTimestamps {


    // Jira writes offsets without a colon: 2026-03-02T09:15:00.000+0000
    private val jiraFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSxx")


    fun parse(text: String): Instant {

        return try {
            OffsetDateTime.parse(text, jiraFormat).toInstant()
        } catch (_: Exception) {
            OffsetDateTime.parse(text).toInstant()
        }

    }


}
