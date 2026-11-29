package org.maiaframework.job

import org.maiaframework.webapp.domain.auth.CurrentUserHolder
import java.util.UUID
import org.maiaframework.domain.search.SearchResultPage
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Instant


@RestController
@RequestMapping($$"${maia.job.web.base-url:/api/ops}")
class MaiaJobEndpoint(private val jobService: MaiaJobService) {


    @GetMapping("/jobs/current_state", produces = [MediaType.APPLICATION_JSON_VALUE])
    @PreAuthorize("hasAuthority('MAIA_JOB_READ')")
    fun getCurrentJobsState(): List<JobStateResponseDto> {

        return this.jobService.getAllJobsCurrentState()

    }


    @GetMapping("/job/execution_detail/{jobExecutionId}", produces = [MediaType.APPLICATION_JSON_VALUE])
    @PreAuthorize("hasAuthority('MAIA_JOB_READ')")
    fun getExecutionDetail(
        @PathVariable jobExecutionId: String
    ): JobExecutionDetailResponseDto? {

        return this.jobService.getJobExecutionDetailDto(UUID.fromString(jobExecutionId))

    }


    @GetMapping("/job/execution_history", produces = [MediaType.APPLICATION_JSON_VALUE])
    @PreAuthorize("hasAuthority('MAIA_JOB_READ')")
    fun searchExecutionHistory(
        @RequestParam(required = false) jobName: String?,
        @RequestParam(required = false) status: JobExecutionStatus?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) from: Instant?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) to: Instant?,
        @RequestParam(defaultValue = "0") offset: Int,
        @RequestParam(defaultValue = "20") limit: Int
    ): SearchResultPage<JobExecutionHistoryItemResponseDto> {

        return this.jobService.searchJobExecutionHistory(
                jobName?.let { JobName(it) },
                status,
                from,
                to,
                offset,
                limit.coerceAtLeast(1))

    }


    @GetMapping("/job/execution_stacktrace/{jobExecutionId}", produces = [MediaType.APPLICATION_JSON_VALUE])
    @PreAuthorize("hasAuthority('MAIA_JOB_READ')")
    fun getStacktrace(
        @PathVariable jobExecutionId: String
    ): Map<String, String>? {

        val stacktrace = this.jobService.getJobExecutionStacktrace(UUID.fromString(jobExecutionId))

        return stacktrace?.let {
            mapOf("stacktrace" to stacktrace)
        }

    }


    @PostMapping("/job/run/{jobName}", produces = [MediaType.APPLICATION_JSON_VALUE])
    @PreAuthorize("hasAuthority('MAIA_JOB_WRITE')")
    fun runJob(
        @PathVariable jobName: String
    ): JobExecutionSummaryResponseDto {

        val username = CurrentUserHolder.currentUsernameOrNull ?: "unknown"
        return this.jobService.runJob(JobName(jobName), username)

    }


    @PostMapping("/job/execution_abandon/{jobExecutionId}")
    @PreAuthorize("hasAuthority('MAIA_JOB_WRITE')")
    fun abandonExecution(
        @PathVariable jobExecutionId: String
    ) {

        when (this.jobService.abandonJobExecution(UUID.fromString(jobExecutionId))) {
            AbandonJobExecutionResult.ABANDONED -> return
            AbandonJobExecutionResult.NOT_FOUND ->
                throw ResponseStatusException(HttpStatus.NOT_FOUND, "Job execution not found")
            AbandonJobExecutionResult.NOT_RUNNING ->
                throw ResponseStatusException(HttpStatus.CONFLICT, "Job execution is not in RUNNING status")
            AbandonJobExecutionResult.STILL_RUNNING ->
                throw ResponseStatusException(HttpStatus.CONFLICT, "Job execution is still running in this process")
        }

    }


}
