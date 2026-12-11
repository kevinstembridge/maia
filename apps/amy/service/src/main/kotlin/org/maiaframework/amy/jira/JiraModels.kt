package org.maiaframework.amy.jira

import java.time.Instant
import java.time.LocalDate


data class JiraIssue(
    val id: String,
    val key: String,
    val summary: String,
    val issueType: String,
    val statusId: String,
    val statusName: String,
    val created: Instant,
    val resolved: Instant?
)


/**
 * One change of an issue's status. Jira's changelog does not record creation, so an issue's initial status is not
 * here: it is the `fromStatusId` of the issue's first transition (or its current status if it never changed).
 */
data class JiraStatusTransition(
    val issueId: String,
    val at: Instant,
    val fromStatusId: String?,
    val toStatusId: String
)


/** A saved Jira filter. [owner] is the owner's display name. */
data class JiraFilter(val id: String, val name: String, val owner: String, val jql: String)


/** A release (Jira calls it a version) of a board's project. [releaseDate] is null for a version with no date set. */
data class JiraVersion(val name: String, val releaseDate: LocalDate?, val released: Boolean)


data class JiraBoard(val id: Long, val name: String, val type: String)


data class JiraBoardColumn(val name: String, val statusIds: List<String>)


/** [columns] are in board order. A column may have no statuses (the Kanban "Backlog" column often has none). */
data class JiraBoardConfiguration(val id: Long, val name: String, val columns: List<JiraBoardColumn>)
