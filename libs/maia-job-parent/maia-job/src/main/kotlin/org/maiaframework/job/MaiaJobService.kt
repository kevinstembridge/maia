package org.maiaframework.job

import org.maiaframework.domain.UUIDFactory
import org.maiaframework.common.util.NamedThreadFactory
import org.maiaframework.metrics.JobMetrics
import java.util.UUID
import org.maiaframework.domain.search.SearchResultPage
import org.slf4j.LoggerFactory
import org.springframework.util.LinkedMultiValueMap
import org.springframework.util.MultiValueMap
import java.time.Instant
import java.util.concurrent.Executors

private const val MAX_RECENT_FAILURES_PER_JOB = 10


class MaiaJobService(
    private val maiaJobRegistry: MaiaJobRegistry,
    private val jobExecutionRepo: JobExecutionRepo
) {


    private val logger = LoggerFactory.getLogger(MaiaJobService::class.java)


    private val executor = Executors.newCachedThreadPool(NamedThreadFactory("maia-job"))


    private val runningJobs: MultiValueMap<JobName, RunningJob> = LinkedMultiValueMap()


    fun getAllJobsCurrentState(): List<JobStateResponseDto> {

        val allJobDescriptions = this.maiaJobRegistry.getAllJobDescriptions()
        val jobNames = allJobDescriptions.map { it.jobName }
        val recentFailuresByJobName = this.jobExecutionRepo.recentFailedExecutions(jobNames)
                .groupBy { it.jobName }

        return allJobDescriptions.map { jobDescription ->

            val runningJobStateDtos = getRunningJobsState(jobDescription.jobName)
            // Relies on recentFailedExecutions() returning rows pre-sorted desc by endTimestamp (groupBy preserves per-key order)
            val recentFailureDtos = (recentFailuresByJobName[jobDescription.jobName] ?: emptyList())
                    .take(MAX_RECENT_FAILURES_PER_JOB)
                    .map { toJobExecutionSummaryDto(it) }

            JobStateResponseDto(
                    jobDescription.description,
                    jobDescription.jobName,
                    recentFailureDtos,
                    runningJobStateDtos)

        }

    }


    private fun getRunningJobsState(jobName: JobName): List<RunningJobStateResponseDto> {

        val runningJobs: List<RunningJob> = this.runningJobs[jobName] ?: emptyList()

        return runningJobs.map {
            RunningJobStateResponseDto(
                    it.id,
                    it.invokedBy,
                    it.jobName,
                    it.jobMetrics.metricsReport(),
                    it.startTimestamp
            )
        }

    }


    fun runJob(jobName: JobName, username: String): JobExecutionSummaryResponseDto {

        val jobInstanceId = UUIDFactory.newId()
        val startTimestamp = Instant.now()
        runJobAsync(jobName, jobInstanceId, username, startTimestamp)
        return JobExecutionSummaryResponseDto(
                null,
                null,
                jobInstanceId,
                jobName,
                startTimestamp,
        )

    }


    private fun runJobAsync(
            jobName: JobName,
            jobInstanceId: UUID,
            username: String,
            startTimestamp: Instant
    ) {

        this.executor.execute {

            logger.info("BEGIN: runJob('$jobName') with instanceId $jobInstanceId, invoked by $username")

            val jobMetrics = JobMetrics(jobName.value)

            try {

                initRunningJob(jobName, username, jobMetrics, jobInstanceId, startTimestamp)

                jobMetrics.timeInstanceOfJob {

                    val job = this.maiaJobRegistry.getJob(jobName)
                    job.executeJob(jobMetrics)

                }

                logger.info("Job completed ($jobName:$jobInstanceId)")

                this.jobExecutionRepo.jobCompleted(jobInstanceId, jobMetrics)

            } catch (e: Exception) {

                logger.error("Job $jobName with instanceId $jobInstanceId failed.", e)
                jobExecutionRepo.jobFailed(jobInstanceId, jobName, username, startTimestamp, jobMetrics, e)

            } finally {

                val jobs = this.runningJobs[jobName]
                jobs?.removeIf { it.id == jobInstanceId }

                logger.info("job metrics for job $jobName with instanceId $jobInstanceId:\n${jobMetrics.getMetricsReportAsJson()}")

            }

        }

    }


    private fun initRunningJob(
        jobName: JobName,
        username: String,
        jobMetrics: JobMetrics,
        jobExecutionId: UUID,
        startTimestamp: Instant
    ) {

        val runningJob = RunningJob(jobExecutionId, jobName, startTimestamp, username, jobMetrics)
        this.runningJobs[jobName] = runningJob
        this.jobExecutionRepo.newJobExecution(jobExecutionId, jobName, username)

    }


    private fun toJobExecutionSummaryDto(entity: JobExecutionEntity): JobExecutionSummaryResponseDto {

        return JobExecutionSummaryResponseDto(
                entity.endTimestamp,
                entity.errorMessage,
                entity.id,
                entity.jobName,
                entity.startTimestamp)

    }


    fun getJobExecutionDetailDto(jobExecutionId: UUID): JobExecutionDetailResponseDto? {

        return getJobExecutionEntity(jobExecutionId)?.let {
            JobExecutionDetailResponseDto(
                    it.endTimestamp,
                    it.errorMessage,
                    it.id,
                    it.jobName,
                    it.stackTrace,
                    it.startTimestamp)
        }

    }


    fun searchJobExecutionHistory(
        jobName: JobName?,
        status: JobExecutionStatus?,
        from: Instant?,
        to: Instant?,
        offset: Int,
        limit: Int
    ): SearchResultPage<JobExecutionHistoryItemResponseDto> {

        val page = this.jobExecutionRepo.searchExecutionHistory(jobName, status, from, to, offset, limit)

        return SearchResultPage(
                page.results.map { toJobExecutionHistoryItemDto(it) },
                page.totalResultCount,
                page.offset,
                page.limit)

    }


    private fun toJobExecutionHistoryItemDto(entity: JobExecutionEntity): JobExecutionHistoryItemResponseDto {

        return JobExecutionHistoryItemResponseDto(
                entity.endTimestamp,
                entity.errorMessage,
                entity.invokedBy,
                entity.id,
                entity.jobName,
                entity.metrics,
                entity.startTimestamp,
                entity.status)

    }


    fun abandonJobExecution(jobExecutionId: UUID): AbandonJobExecutionResult {

        val entity = getJobExecutionEntity(jobExecutionId) ?: return AbandonJobExecutionResult.NOT_FOUND

        if (entity.status != JobExecutionStatus.RUNNING) {
            return AbandonJobExecutionResult.NOT_RUNNING
        }

        val stillRunningInThisJvm = this.runningJobs[entity.jobName]?.any { it.id == jobExecutionId } ?: false

        if (stillRunningInThisJvm) {
            return AbandonJobExecutionResult.STILL_RUNNING
        }

        this.jobExecutionRepo.jobAbandoned(jobExecutionId)
        logger.info("Job execution $jobExecutionId (${entity.jobName}) marked ABANDONED")
        return AbandonJobExecutionResult.ABANDONED

    }


    fun getJobExecutionStacktrace(jobExecutionId: UUID): String? {

        return getJobExecutionEntity(jobExecutionId)?.stackTrace

    }


    fun getJobExecutionEntity(jobExecutionId: UUID): JobExecutionEntity? {

        return this.jobExecutionRepo.findJobExecutionDetail(jobExecutionId)

    }


}


enum class AbandonJobExecutionResult {

    ABANDONED,
    NOT_FOUND,
    NOT_RUNNING,
    STILL_RUNNING

}
