package org.maiaframework.job

import org.maiaframework.metrics.JobMetrics
import java.util.UUID
import java.time.Instant

data class RunningJob(
    val id: UUID,
    val jobName: JobName,
    val startTimestamp: Instant,
    val invokedBy: String,
    val jobMetrics: JobMetrics
)
