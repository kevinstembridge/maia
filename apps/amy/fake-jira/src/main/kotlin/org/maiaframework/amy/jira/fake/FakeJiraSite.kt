package org.maiaframework.amy.jira.fake

import java.time.Instant


/** The data a [FakeJiraServer] serves: one Jira site with its projects, statuses, boards and issues. */
data class FakeJiraSite(
    val projects: List<String>,
    val statuses: List<FakeStatus>,
    val boards: List<FakeBoard>,
    val issues: List<FakeIssue>,
    /** The saved Jira filters the site offers; tests script these. */
    val filters: List<FakeFilter> = emptyList()
) {


    fun statusName(id: String): String = statuses.first { it.id == id }.name


}


/** A saved Jira filter: a named JQL query with an owner. */
data class FakeFilter(val id: String, val name: String, val owner: String, val jql: String)


data class FakeStatus(val id: String, val name: String)


data class FakeColumn(val name: String, val statusIds: List<String>)


/** [excludedIssueTypes] stands in for the board's saved filter (on LA board the filter drops epics). */
data class FakeBoard(
    val id: Long,
    val name: String,
    val type: String = "kanban",
    val projectKeys: List<String>,
    val columns: List<FakeColumn>,
    val excludedIssueTypes: List<String> = emptyList(),
    /** The releases of the board's project; a board with none answers an empty list. */
    val versions: List<FakeVersion> = emptyList()
)


/** A release (Jira version). [releaseDate] is a yyyy-MM-dd date, or null for a version with no date. */
data class FakeVersion(val name: String, val releaseDate: String? = null, val released: Boolean = false)


data class FakeIssue(
    val id: String,
    val key: String,
    val summary: String,
    val issueType: String,
    val statusId: String,
    val created: Instant,
    val resolved: Instant? = null,
    /** Status changes, oldest first. */
    val transitions: List<FakeTransition> = emptyList(),
    /** Extra changelog entries on other fields (labels, assignee...), to give an issue a long changelog. */
    val otherChangelogEntries: Int = 0
) {


    val projectKey: String get() = key.substringBefore('-')


}


data class FakeTransition(val at: Instant, val fromStatusId: String?, val toStatusId: String)
