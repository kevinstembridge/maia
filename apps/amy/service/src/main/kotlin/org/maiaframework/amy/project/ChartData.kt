package org.maiaframework.amy.project

import java.time.Instant
import java.util.UUID


/**
 * What the dashboard's charts are drawn from. The browser turns the timestamps into ages and does all filtering and
 * plotting; it never sees raw status history. The shape only ever grows by adding fields: [version] says which fields
 * a reader can rely on.
 */
data class ChartData(
    val version: Int = CURRENT_VERSION,
    val projectId: UUID,
    val projectName: String,
    val fetchedAt: Instant,
    /** The board's columns in order; one with no statuses is kept here (flagged) so positions match the board. */
    val columns: List<ChartColumn>,
    val startColumn: String,
    val doneColumn: String,
    val issues: List<ChartIssue>,
    /** Issues in scope whose status maps to no board column. They are listed with no column, and counted here. */
    val unmappedIssueCount: Int,
    /** Issues in scope that the board's filter does not return. They are listed with `onBoard` false. */
    val excludedByBoardCount: Int,
    /** Issues now in the Done column or later that never spent time from the Start column up to Done. Version 2. */
    val neverInProgressCount: Int,
    /** Jira project keys stored on the Amy project that are no longer on the allowlist; their issues are left out. */
    val disallowedJiraProjectKeys: List<String>
) {

    companion object {

        const val CURRENT_VERSION = 2

    }

}


data class ChartColumn(val name: String, val hasStatuses: Boolean)


data class ChartIssue(
    val key: String,
    val summary: String,
    val issueType: String,
    val url: String,
    /** The board column holding the issue's current status, or null if that status maps to no column. */
    val column: String?,
    val onBoard: Boolean,
    /** First time the issue was ever in its current column (any of the column's statuses). */
    val enteredCurrentColumnAt: Instant?,
    /** First time the issue was in the Start column or a later one. */
    val enteredStartOrLaterAt: Instant?,
    /** When the issue most recently entered the Done column or a later one, if it is there now. */
    val enteredDoneOrLaterAt: Instant?,
    /** Whether the issue was ever in a column from the Start column up to, but not including, the Done column. Version 2. */
    val everInProgress: Boolean
)
