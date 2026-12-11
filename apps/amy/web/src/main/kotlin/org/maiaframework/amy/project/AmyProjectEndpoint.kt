package org.maiaframework.amy.project

import org.maiaframework.amy.jira.JiraBoard
import org.maiaframework.amy.jira.JiraCredentialException
import org.maiaframework.amy.jira.JiraFilter
import org.maiaframework.amy.jira.JiraRequestException
import org.maiaframework.webapp.domain.auth.MaiaUserDetails
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.util.UUID


data class ScopeSummaryRequest(val jiraFilterId: String? = null, val boardId: Long? = null)


/** One row of a saved matrix; the days arrive untyped so that 1.5, text and null are refused with a clear message rather than coerced. */
data class AgeThresholdRowRequest(
    val columnName: String? = null,
    val warningDays: Any? = null,
    val overdueDays: Any? = null,
    val criticalDays: Any? = null
)


data class SaveAgeThresholdsRequest(val thresholds: List<AgeThresholdRowRequest>? = null)


data class ProjectMarkerRowRequest(val date: String? = null, val label: String? = null)


data class SaveProjectMarkersRequest(val markers: List<ProjectMarkerRowRequest>? = null)


data class CreateAmyProjectRequest(
    val name: String = "",
    val jiraFilterId: String? = null,
    val boardId: Long = 0,
    /** Null or blank means not chosen: the service refuses it with the rule's message, whatever the form did. */
    val triageColumn: String? = null,
    val backlogColumns: List<String>? = null,
    val doneColumn: String? = null,
    /** Optional: the Started columns marked as Waiting columns. */
    val waitingColumns: List<String>? = null
) {

    fun toNewProject() = NewAmyProject(
        name, boardId, triageColumn.orEmpty(), backlogColumns.orEmpty(), doneColumn.orEmpty(), jiraFilterId, waitingColumns.orEmpty()
    )

}


/**
 * The create-project page, the Projects list, the chart data and the project settings (details, delete). Any signed-in user may reach these paths; the
 * project access service decides, per project, who may see the chart data.
 */
@RestController
@RequestMapping("/api/amy")
class AmyProjectEndpoint(
    private val service: AmyProjectService,
    private val chartDataService: ChartDataService,
    private val ageThresholdService: AgeThresholdService,
    private val projectMarkerService: ProjectMarkerService,
    private val projectAccessService: ProjectAccessService
) {


    @GetMapping("/boards")
    fun boards(): List<JiraBoard> = this.service.boards()


    @GetMapping("/jira-filters")
    fun jiraFilters(@RequestParam(required = false) name: String?): List<JiraFilter> = this.service.jiraFilters(name)


    @GetMapping("/boards/{boardId}/columns")
    fun columns(@PathVariable boardId: Long): BoardColumns = this.service.columns(boardId)


    @PostMapping("/projects/scope-summary")
    fun scopeSummary(@RequestBody request: ScopeSummaryRequest): ScopeSummary {

        return this.service.scopeSummary(request.jiraFilterId, request.boardId)

    }


    @PostMapping("/projects")
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestBody request: CreateAmyProjectRequest, @AuthenticationPrincipal user: MaiaUserDetails): AmyProjectSummary {

        return this.service.create(
            request.toNewProject(),
            user.userId
        )

    }


    @GetMapping("/projects/{projectId}/chart-data")
    fun chartData(@PathVariable projectId: UUID, @AuthenticationPrincipal user: MaiaUserDetails): ChartData {

        this.projectAccessService.requireView(user.userId, user.isSystemAdmin(), projectId)
        return this.chartDataService.chartData(projectId)

    }


    @GetMapping("/projects/{projectId}/age-thresholds")
    fun ageThresholds(@PathVariable projectId: UUID, @AuthenticationPrincipal user: MaiaUserDetails): AgeThresholds {

        this.projectAccessService.requireView(user.userId, user.isSystemAdmin(), projectId)
        return this.ageThresholdService.thresholds(projectId)

    }


    @PutMapping("/projects/{projectId}/age-thresholds")
    fun saveAgeThresholds(
        @PathVariable projectId: UUID,
        @RequestBody request: SaveAgeThresholdsRequest,
        @AuthenticationPrincipal user: MaiaUserDetails
    ): AgeThresholds {

        this.projectAccessService.requireAdmin(user.userId, user.isSystemAdmin(), projectId)
        val rows = (request.thresholds ?: throw AgeThresholdRequestException("Send the thresholds to save."))
            .map { AgeThresholdRowInput(it.columnName, it.warningDays, it.overdueDays, it.criticalDays) }
        return this.ageThresholdService.replace(projectId, rows)

    }


    @GetMapping("/projects/{projectId}/markers")
    fun markers(@PathVariable projectId: UUID, @AuthenticationPrincipal user: MaiaUserDetails): ProjectMarkers {

        this.projectAccessService.requireView(user.userId, user.isSystemAdmin(), projectId)
        return this.projectMarkerService.markers(projectId)

    }


    @PutMapping("/projects/{projectId}/markers")
    fun saveMarkers(
        @PathVariable projectId: UUID,
        @RequestBody request: SaveProjectMarkersRequest,
        @AuthenticationPrincipal user: MaiaUserDetails
    ): ProjectMarkers {

        this.projectAccessService.requireAdmin(user.userId, user.isSystemAdmin(), projectId)
        val rows = (request.markers ?: throw ProjectMarkerRequestException("Send the markers to save."))
            .map { ProjectMarkerRowInput(it.date, it.label) }
        return this.projectMarkerService.replace(projectId, rows)

    }


    @GetMapping("/projects/{projectId}")
    fun details(@PathVariable projectId: UUID, @AuthenticationPrincipal user: MaiaUserDetails): AmyProjectDetails {

        this.projectAccessService.requireAdmin(user.userId, user.isSystemAdmin(), projectId)
        return this.service.details(projectId)

    }


    @PutMapping("/projects/{projectId}")
    fun update(
        @PathVariable projectId: UUID,
        @RequestBody request: CreateAmyProjectRequest,
        @AuthenticationPrincipal user: MaiaUserDetails
    ): AmyProjectSummary {

        this.projectAccessService.requireAdmin(user.userId, user.isSystemAdmin(), projectId)
        return this.service.update(
            projectId,
            request.toNewProject()
        )

    }


    @DeleteMapping("/projects/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable projectId: UUID, @AuthenticationPrincipal user: MaiaUserDetails) {

        this.projectAccessService.requireAdmin(user.userId, user.isSystemAdmin(), projectId)
        this.service.delete(projectId)

    }


    @GetMapping("/projects")
    fun myProjects(@AuthenticationPrincipal user: MaiaUserDetails): List<AmyProjectSummary> {

        return this.service.projectsFor(user.userId, user.isSystemAdmin())

    }


}


@RestControllerAdvice
class AmyProjectExceptionHandler {


    @ExceptionHandler(AmyProjectRequestException::class)
    fun onBadRequest(e: AmyProjectRequestException): ProblemDetail = problem(HttpStatus.BAD_REQUEST, "Cannot save the project", e.message)


    @ExceptionHandler(ProjectMarkerRequestException::class)
    fun onBadMarkers(e: ProjectMarkerRequestException): ProblemDetail = problem(HttpStatus.BAD_REQUEST, "Cannot save the markers", e.message)


    @ExceptionHandler(AgeThresholdRequestException::class)
    fun onBadAgeThresholds(e: AgeThresholdRequestException): ProblemDetail = problem(HttpStatus.BAD_REQUEST, "Cannot save the Age thresholds", e.message)


    @ExceptionHandler(AmyProjectConflictException::class)
    fun onConflict(e: AmyProjectConflictException): ProblemDetail = problem(HttpStatus.CONFLICT, "Already exists", e.message)


    @ExceptionHandler(AmyProjectNotFoundException::class)
    fun onNotFound(e: AmyProjectNotFoundException): ProblemDetail = problem(HttpStatus.NOT_FOUND, "Project not found", e.message)


    @ExceptionHandler(AmyProjectForbiddenException::class)
    fun onForbidden(e: AmyProjectForbiddenException): ProblemDetail = problem(HttpStatus.FORBIDDEN, "Not allowed", e.message)


    /** The title is the whole explanation: the generated Admin delete dialogs show only the title. */
    @ExceptionHandler(LastAdminException::class)
    fun onLastAdmin(e: LastAdminException): ProblemDetail = problem(HttpStatus.CONFLICT, e.message ?: "Project would have no administrator", e.message)


    @ExceptionHandler(BoardChangedException::class)
    fun onBoardChanged(e: BoardChangedException): ProblemDetail = problem(HttpStatus.CONFLICT, "Board changed", e.message)


    @ExceptionHandler(FilterChangedException::class)
    fun onFilterChanged(e: FilterChangedException): ProblemDetail = problem(HttpStatus.CONFLICT, "Filter changed", e.message)


    @ExceptionHandler(JiraCredentialException::class)
    fun onJiraCredentials(e: JiraCredentialException): ProblemDetail = problem(HttpStatus.BAD_GATEWAY, "amy can't sign in to Jira", e.message)


    @ExceptionHandler(JiraRequestException::class)
    fun onJiraFailure(e: JiraRequestException): ProblemDetail = problem(HttpStatus.BAD_GATEWAY, "Jira could not be reached", e.message)


    private fun problem(status: HttpStatus, title: String, detail: String?): ProblemDetail {

        return ProblemDetail.forStatusAndDetail(status, detail ?: title).apply { this.title = title }

    }


}
