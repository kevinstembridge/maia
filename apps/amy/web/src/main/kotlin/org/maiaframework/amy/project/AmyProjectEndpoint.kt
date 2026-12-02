package org.maiaframework.amy.project

import org.maiaframework.amy.jira.JiraBoard
import org.maiaframework.amy.jira.JiraCredentialException
import org.maiaframework.amy.jira.JiraRequestException
import org.maiaframework.webapp.domain.auth.MaiaUserDetails
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.util.UUID


data class ScopeSummaryRequest(val jiraProjectKeys: List<String> = emptyList(), val jql: String? = null, val boardId: Long? = null)


data class CreateAmyProjectRequest(
    val name: String = "",
    val jiraProjectKeys: List<String> = emptyList(),
    val jql: String? = null,
    val boardId: Long = 0,
    val startColumn: String = "",
    val doneColumn: String = ""
)


/**
 * The create-project page and the Projects list. Reached through the catch-all rule for the `/api` paths in the security configuration,
 * which for now admits system admins only; the per-project access service arrives in a later slice.
 */
@RestController
@RequestMapping("/api/amy")
class AmyProjectEndpoint(private val service: AmyProjectService, private val chartDataService: ChartDataService) {


    @GetMapping("/jira-projects")
    fun allowlistedJiraProjects(): List<String> = this.service.allowlistedKeys()


    @GetMapping("/boards")
    fun boards(@RequestParam projectKeys: List<String>): List<JiraBoard> = this.service.boards(projectKeys)


    @GetMapping("/boards/{boardId}/columns")
    fun columns(@PathVariable boardId: Long): BoardColumns = this.service.columns(boardId)


    @PostMapping("/projects/scope-summary")
    fun scopeSummary(@RequestBody request: ScopeSummaryRequest): ScopeSummary {

        return this.service.scopeSummary(request.jiraProjectKeys, request.jql, request.boardId)

    }


    @PostMapping("/projects")
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestBody request: CreateAmyProjectRequest, @AuthenticationPrincipal user: MaiaUserDetails): AmyProjectSummary {

        return this.service.create(
            NewAmyProject(request.name, request.jiraProjectKeys, request.jql, request.boardId, request.startColumn, request.doneColumn),
            user.userId
        )

    }


    @GetMapping("/projects/{projectId}/chart-data")
    fun chartData(@PathVariable projectId: UUID): ChartData = this.chartDataService.chartData(projectId)


    @GetMapping("/projects")
    fun myProjects(@AuthenticationPrincipal user: MaiaUserDetails): List<AmyProjectSummary> {

        val isSystemAdmin = user.authorities.any { it.authority == "AMY_SYSADMIN" }
        return this.service.projectsFor(user.userId, isSystemAdmin)

    }


}


@RestControllerAdvice
class AmyProjectExceptionHandler {


    @ExceptionHandler(AmyProjectRequestException::class)
    fun onBadRequest(e: AmyProjectRequestException): ProblemDetail = problem(HttpStatus.BAD_REQUEST, "Cannot save the project", e.message)


    @ExceptionHandler(AmyProjectConflictException::class)
    fun onConflict(e: AmyProjectConflictException): ProblemDetail = problem(HttpStatus.CONFLICT, "Already exists", e.message)


    @ExceptionHandler(AmyProjectNotFoundException::class)
    fun onNotFound(e: AmyProjectNotFoundException): ProblemDetail = problem(HttpStatus.NOT_FOUND, "Project not found", e.message)


    @ExceptionHandler(NoAccessibleJiraProjectsException::class)
    fun onNoAccessibleProjects(e: NoAccessibleJiraProjectsException): ProblemDetail = problem(HttpStatus.CONFLICT, "No accessible Jira projects", e.message)


    @ExceptionHandler(BoardChangedException::class)
    fun onBoardChanged(e: BoardChangedException): ProblemDetail = problem(HttpStatus.CONFLICT, "Board changed", e.message)


    @ExceptionHandler(JiraCredentialException::class)
    fun onJiraCredentials(e: JiraCredentialException): ProblemDetail = problem(HttpStatus.BAD_GATEWAY, "amy can't sign in to Jira", e.message)


    @ExceptionHandler(JiraRequestException::class)
    fun onJiraFailure(e: JiraRequestException): ProblemDetail = problem(HttpStatus.BAD_GATEWAY, "Jira could not be reached", e.message)


    private fun problem(status: HttpStatus, title: String, detail: String?): ProblemDetail {

        return ProblemDetail.forStatusAndDetail(status, detail ?: title).apply { this.title = title }

    }


}
