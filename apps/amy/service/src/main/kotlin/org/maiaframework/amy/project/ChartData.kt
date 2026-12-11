package org.maiaframework.amy.project

import java.time.Instant
import java.time.LocalDate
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
    val triageColumn: String,
    /** The project's Backlog columns that are still on the board. Version 5. */
    val backlogColumns: List<String>,
    /** Backlog columns the project holds that the board no longer has; the Lead Time chart reports a changed board for them. Version 5. */
    val missingBacklogColumns: List<String>,
    val doneColumn: String,
    /** The project's waiting columns (Started columns held up rather than worked on); empty when none are marked. May name columns the board has lost. Version 6. */
    val waitingColumns: List<String>,
    val issues: List<ChartIssue>,
    /** Issues in scope whose status maps to no board column. They are listed with no column, and counted here. */
    val unmappedIssueCount: Int,
    /** Issues in scope that the board's filter does not return. They are listed with `onBoard` false. */
    val excludedByBoardCount: Int,
    /** The board's dated releases, earliest first; empty when the board has none or Jira would not say. Version 4. */
    val releases: List<ChartRelease> = emptyList()
) {

    companion object {

        const val CURRENT_VERSION = 6

    }

}


/** A release with a date, for the charts to mark. [releaseDate] is the calendar date Jira holds, with no time zone. */
data class ChartRelease(val name: String, val releaseDate: LocalDate, val released: Boolean)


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
    /** First time the issue was in any Backlog column; null if it never was. Version 5. */
    val enteredBacklogAt: Instant?,
    /** First time the issue was in any Started column or the Done column: where Cycle time starts. Version 5. */
    val enteredStartedOrDoneAt: Instant?,
    /** When the issue most recently entered the Done column, if it is there now. Version 5. */
    val enteredDoneAt: Instant?,
    /** When Jira created the issue; the Correctness chart dates a bug by it. Version 3. */
    val createdAt: Instant,
    /** Every visit to a board column, in order, so the browser can total time per column. Version 6. */
    val columnVisits: List<ChartColumnVisit>
)


/** One stay in a board column: [leftAt] is null while the issue is still there. */
data class ChartColumnVisit(val column: String, val enteredAt: Instant, val leftAt: Instant?)
