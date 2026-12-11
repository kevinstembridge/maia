package org.maiaframework.amy.project

import org.maiaframework.amy.jira.JiraBoardConfiguration
import org.maiaframework.amy.jira.JiraClient
import org.maiaframework.amy.jira.JiraIssue
import org.maiaframework.amy.jira.JiraProperties
import org.maiaframework.amy.jira.JiraRequestException
import org.maiaframework.amy.jira.JiraStatusTransition
import org.maiaframework.amy.jira.JiraCredentialException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.ConcurrentHashMap


class AmyProjectNotFoundException(message: String) : RuntimeException(message)


/** A stored Triage or Done column no longer exists on the board, or the board no longer reads as the roles require. Maps to HTTP 409. */
class BoardChangedException(message: String) : RuntimeException(message)


/** The project's Jira filter is gone or no longer visible to amy. Maps to HTTP 409. */
class FilterChangedException(message: String) : RuntimeException(message)


/**
 * Builds the chart data for one Amy project from Jira, on demand (ADR-0009): nothing is kept after a request. Requests
 * for the same project that arrive while a fetch is running share it, so a double click costs one trip to Jira.
 */
@Service
class ChartDataService(
    private val jira: JiraClient,
    private val jiraProperties: JiraProperties,
    private val amyProjectRepo: AmyProjectRepo,
    private val filterScopes: FilterScopeResolver
) {


    private val logger = LoggerFactory.getLogger(javaClass)


    private val inFlight = ConcurrentHashMap<UUID, CompletableFuture<ChartData>>()


    fun chartData(projectId: UUID): ChartData {

        val mine = CompletableFuture<ChartData>()
        val shared = this.inFlight.putIfAbsent(projectId, mine)

        if (shared != null) {
            try {
                return shared.join()
            } catch (e: CompletionException) {
                throw e.cause ?: e
            }
        }

        try {
            val data = fetch(projectId)
            mine.complete(data)
            return data
        } catch (t: Throwable) {
            mine.completeExceptionally(t)
            throw t
        } finally {
            this.inFlight.remove(projectId, mine)
        }

    }


    private fun fetch(projectId: UUID): ChartData {

        val project = this.amyProjectRepo.findByPrimaryKeyOrNull(projectId)
            ?: throw AmyProjectNotFoundException(ProjectAccessService.NOT_FOUND_MESSAGE)

        val board = boardConfiguration(project.boardId)
        val columnsWithStatuses = board.columns.filter { it.statusIds.isNotEmpty() }.map { it.name }
        val presentBacklog = project.backlogColumns.filter { it in columnsWithStatuses }
        val roles = WorkflowRoles(project.triageColumn, presentBacklog, project.doneColumn)

        // A lost Backlog column only affects the Lead Time chart, so it is reported in the data, not refused here
        if (WorkflowRoles.violation(columnsWithStatuses, roles, allowNoBacklog = true) != null) {
            throw BoardChangedException(BOARD_CHANGED_MESSAGE)
        }

        val roleOfColumn: List<ColumnRole> = board.columns.map { column ->
            when {
                column.statusIds.isEmpty() -> ColumnRole.NONE
                column.name == project.triageColumn -> ColumnRole.TRIAGE
                column.name in presentBacklog -> ColumnRole.BACKLOG
                column.name == project.doneColumn -> ColumnRole.DONE
                else -> ColumnRole.STARTED
            }
        }

        val boardIssues = this.jira.boardIssues(project.boardId)
        val onBoardIds = boardIssues.map { it.id }.toSet()
        // No filter: the project's scope is the board itself
        val issues = scopeJql(project)?.let { this.jira.searchIssues(it) } ?: boardIssues
        val history = this.jira.statusHistory(issues.map { it.id })

        val columnOfStatus: Map<String, Int> = board.columns.withIndex()
            .flatMap { (index, column) -> column.statusIds.map { it to index } }
            .toMap()

        val chartIssues = issues.map { issue ->
            chartIssue(issue, history[issue.id].orEmpty(), columnOfStatus, board, roleOfColumn, issue.id in onBoardIds)
        }

        logger.info("Fetched {} issues from Jira for project '{}'", chartIssues.size, project.name)

        return ChartData(
            projectId = project.id,
            projectName = project.name,
            fetchedAt = Instant.now(),
            columns = board.columns.map { ChartColumn(it.name, it.statusIds.isNotEmpty()) },
            triageColumn = project.triageColumn,
            backlogColumns = presentBacklog,
            missingBacklogColumns = project.backlogColumns.filter { it !in columnsWithStatuses },
            doneColumn = project.doneColumn,
            waitingColumns = project.waitingColumns,
            issues = chartIssues,
            unmappedIssueCount = chartIssues.count { it.column == null },
            excludedByBoardCount = chartIssues.count { !it.onBoard },
            releases = releases(project)
        )

    }


    /**
     * The board's releases that have a date, earliest first. Releases only decorate the charts, so a board that has none to
     * give (Jira refuses the request for a board without versions) or a failed request leaves them out instead of failing the
     * dashboard; a bad credential is still raised.
     */
    private fun releases(project: AmyProjectEntity): List<ChartRelease> {

        try {
            return this.jira.boardVersions(project.boardId)
                .mapNotNull { v -> v.releaseDate?.let { ChartRelease(v.name, it, v.released) } }
                .sortedBy { it.releaseDate }
        } catch (e: JiraCredentialException) {
            throw e
        } catch (e: JiraRequestException) {
            logger.info("No releases for project '{}': {}", project.name, e.message)
            return emptyList()
        }

    }


    /**
     * The JQL that bounds the project, or null when the board is the scope. A filter's JQL is read from Jira on every
     * pull (ADR-0009); a filter Jira no longer shows is never replaced by a guess.
     */
    private fun scopeJql(project: AmyProjectEntity): String? {

        val filterId = project.jiraFilterId ?: return null

        return this.filterScopes.resolve(filterId) { FilterChangedException(FILTER_CHANGED_MESSAGE) }.jql

    }


    private fun boardConfiguration(boardId: Long): JiraBoardConfiguration {

        try {
            return this.jira.boardConfiguration(boardId)
        } catch (e: JiraRequestException) {
            // Jira no longer knows the board: the same "board changed" situation as a missing column
            if (e.message?.contains("HTTP 404") == true) throw BoardChangedException(BOARD_CHANGED_MESSAGE)
            throw e
        }

    }


    /**
     * The issue's column timeline is its status at creation followed by each status change. Jira's changelog does not
     * record creation, so the first status is the `from` of the first change (or the current status if none).
     */
    private fun chartIssue(
        issue: JiraIssue,
        transitions: List<JiraStatusTransition>,
        columnOfStatus: Map<String, Int>,
        board: JiraBoardConfiguration,
        roleOfColumn: List<ColumnRole>,
        onBoard: Boolean
    ): ChartIssue {

        val timeline = mutableListOf<Pair<Instant, Int?>>()

        val initialStatus = transitions.firstOrNull()?.fromStatusId ?: if (transitions.isEmpty()) issue.statusId else null
        if (initialStatus != null) {
            timeline.add(issue.created to columnOfStatus[initialStatus])
        }
        transitions.forEach { timeline.add(it.at to columnOfStatus[it.toStatusId]) }

        val currentColumn = columnOfStatus[issue.statusId]

        val enteredCurrent = currentColumn?.let { current -> timeline.firstOrNull { it.second == current }?.first }
        val enteredBacklog = timeline.firstOrNull { (_, column) -> column != null && roleOfColumn[column] == ColumnRole.BACKLOG }?.first
        val enteredStartedOrDone = timeline.firstOrNull { (_, column) ->
            column != null && (roleOfColumn[column] == ColumnRole.STARTED || roleOfColumn[column] == ColumnRole.DONE)
        }?.first

        // The most recent entry into Done: the start of the unbroken run of Done entries ending now
        val enteredDone = if (currentColumn != null && roleOfColumn[currentColumn] == ColumnRole.DONE) {
            var at: Instant? = null
            for ((time, column) in timeline.asReversed()) {
                if (column != null && roleOfColumn[column] == ColumnRole.DONE) at = time else break
            }
            at
        } else {
            null
        }

        return ChartIssue(
            key = issue.key,
            summary = issue.summary,
            issueType = issue.issueType,
            url = this.jiraProperties.baseUrl.trimEnd('/') + "/browse/" + issue.key,
            column = currentColumn?.let { board.columns[it].name },
            onBoard = onBoard,
            enteredCurrentColumnAt = enteredCurrent,
            enteredBacklogAt = enteredBacklog,
            enteredStartedOrDoneAt = enteredStartedOrDone,
            enteredDoneAt = enteredDone,
            createdAt = issue.created,
            columnVisits = columnVisits(timeline, currentColumn, board)
        )

    }


    /**
     * The timeline folded into visits: consecutive entries in one column (several statuses of it) are a single visit, and a
     * status mapped to no column ends the visit without starting another. The last visit is open if the issue is in a column now.
     */
    private fun columnVisits(timeline: List<Pair<Instant, Int?>>, currentColumn: Int?, board: JiraBoardConfiguration): List<ChartColumnVisit> {

        val visits = mutableListOf<ChartColumnVisit>()
        var openColumn: Int? = null
        var openSince: Instant? = null

        fun close(at: Instant?) {
            val column = openColumn ?: return
            visits.add(ChartColumnVisit(board.columns[column].name, openSince!!, at))
            openColumn = null
            openSince = null
        }

        for ((at, column) in timeline) {
            if (column == openColumn) continue
            close(at)
            if (column != null) {
                openColumn = column
                openSince = at
            }
        }
        // Still in the last column it entered; if the issue sits in an unmapped status the visit was closed by that entry
        if (currentColumn != null) close(null)

        return visits

    }


    private enum class ColumnRole { NONE, TRIAGE, BACKLOG, STARTED, DONE }


    companion object {

        const val BOARD_CHANGED_MESSAGE =
            "The board's columns have changed in Jira. Ask a project admin to re-pick the Triage, Backlog and Done columns."

        const val FILTER_CHANGED_MESSAGE =
            "The project's Jira filter is no longer available in Jira. Ask a project admin to re-pick the filter."

    }


}
