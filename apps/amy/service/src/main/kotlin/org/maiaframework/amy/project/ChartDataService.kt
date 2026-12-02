package org.maiaframework.amy.project

import org.maiaframework.amy.jira.JiraBoardConfiguration
import org.maiaframework.amy.jira.JiraClient
import org.maiaframework.amy.jira.JiraIssue
import org.maiaframework.amy.jira.JiraProjectAllowlistEntryRepo
import org.maiaframework.amy.jira.JiraProperties
import org.maiaframework.amy.jira.JiraRequestException
import org.maiaframework.amy.jira.JiraStatusTransition
import org.maiaframework.common.logging.getLogger
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.ConcurrentHashMap


class AmyProjectNotFoundException(message: String) : RuntimeException(message)


/** The project has no allowlisted Jira project left, so there is nothing amy may show. Maps to HTTP 409. */
class NoAccessibleJiraProjectsException(message: String) : RuntimeException(message)


/** A stored Start or Done column no longer exists on the board. Maps to HTTP 409. */
class BoardChangedException(message: String) : RuntimeException(message)


/**
 * Builds the chart data for one Amy project from Jira, on demand (ADR-0009): nothing is kept after a request. Requests
 * for the same project that arrive while a fetch is running share it, so a double click costs one trip to Jira.
 * The allowlist is read on every fetch, so a removed Jira project's issues disappear on the next request.
 */
@Service
class ChartDataService(
    private val jira: JiraClient,
    private val jiraProperties: JiraProperties,
    private val amyProjectRepo: AmyProjectRepo,
    private val allowlistRepo: JiraProjectAllowlistEntryRepo
) {


    private val logger = getLogger<ChartDataService>()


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

        val allowed = this.allowlistRepo.findAllAsSequence().map { it.jiraProjectKey }.toSet()
        val keys = project.jiraProjectKeys.filter { it in allowed }
        val disallowed = project.jiraProjectKeys.filter { it !in allowed }

        if (keys.isEmpty()) {
            throw NoAccessibleJiraProjectsException("This project has no accessible Jira projects.")
        }

        val board = boardConfiguration(project.boardId)
        val columnsWithStatuses = board.columns.filter { it.statusIds.isNotEmpty() }.map { it.name }
        val startIndex = board.columns.indexOfFirst { it.name == project.startColumn && it.statusIds.isNotEmpty() }
        val doneIndex = board.columns.indexOfFirst { it.name == project.doneColumn && it.statusIds.isNotEmpty() }

        if (project.startColumn !in columnsWithStatuses || project.doneColumn !in columnsWithStatuses || startIndex >= doneIndex) {
            throw BoardChangedException(BOARD_CHANGED_MESSAGE)
        }

        val issues = this.jira.searchIssues(ScopeJql.of(keys, project.jql))
        val onBoardIds = this.jira.boardIssues(project.boardId).map { it.id }.toSet()
        val history = this.jira.statusHistory(issues.map { it.id })

        val columnOfStatus: Map<String, Int> = board.columns.withIndex()
            .flatMap { (index, column) -> column.statusIds.map { it to index } }
            .toMap()

        val chartIssues = issues.map { issue ->
            chartIssue(issue, history[issue.id].orEmpty(), columnOfStatus, board, startIndex, doneIndex, issue.id in onBoardIds)
        }

        logger.info("Fetched {} issues from Jira for project '{}'", chartIssues.size, project.name)

        return ChartData(
            projectId = project.id,
            projectName = project.name,
            fetchedAt = Instant.now(),
            columns = board.columns.map { ChartColumn(it.name, it.statusIds.isNotEmpty()) },
            startColumn = project.startColumn,
            doneColumn = project.doneColumn,
            issues = chartIssues,
            unmappedIssueCount = chartIssues.count { it.column == null },
            excludedByBoardCount = chartIssues.count { !it.onBoard },
            neverInProgressCount = chartIssues.count { it.enteredDoneOrLaterAt != null && !it.everInProgress },
            disallowedJiraProjectKeys = disallowed
        )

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
        startIndex: Int,
        doneIndex: Int,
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
        val enteredStart = timeline.firstOrNull { (_, column) -> column != null && column >= startIndex }?.first

        // The most recent entry into done-or-later: the start of the unbroken run of done-or-later entries ending now
        val enteredDone = if (currentColumn != null && currentColumn >= doneIndex) {
            var at: Instant? = null
            for ((time, column) in timeline.asReversed()) {
                if (column != null && column >= doneIndex) at = time else break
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
            enteredStartOrLaterAt = enteredStart,
            enteredDoneOrLaterAt = enteredDone,
            everInProgress = timeline.any { (_, column) -> column != null && column >= startIndex && column < doneIndex }
        )

    }


    companion object {

        const val BOARD_CHANGED_MESSAGE =
            "The board's columns have changed in Jira. Ask a project admin to re-pick the Start and Done columns."

    }


}
