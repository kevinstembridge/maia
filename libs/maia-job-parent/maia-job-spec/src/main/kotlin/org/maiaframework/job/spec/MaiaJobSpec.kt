@file:Suppress("MemberVisibilityCanBePrivate")

package org.maiaframework.job.spec


import org.maiaframework.domain.persist.SchemaName
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.lang.FieldTypes

@Suppress("unused")
class MaiaJobSpec: AbstractSpec(appKey = AppKey("jobs"), defaultSchemaName = SchemaName("jobs")) {


    val readAuthority = authority("MAIA_JOB_READ")


    val writeAuthority = authority("MAIA_JOB_WRITE")


    val jobNameStringType = stringType("org.maiaframework.job.JobName") {
        provided()
    }

    val jobExecutionStatusEnumDef = enumDef("org.maiaframework.job.JobExecutionStatus") {
        provided()
        withTypescript()
        // listed explicitly: the provided enum lives in maia-job-domain, which cannot be on this spec's classpath
        value("RUNNING")
        value("SUCCESS")
        value("FAILED")
        value("ABANDONED")
    }

    val jobExecutionEntityDef = entity("org.maiaframework.job", "JobExecution", recordVersionHistory = false, withEntityValidator = WithEntityValidator.TRUE) {
        daoHasSpringAnnotation = false
        field("jobName", jobNameStringType) {
            lengthConstraint(max = 100)
        }
        field("invokedBy", FieldTypes.string) {
            lengthConstraint(max = 100)
        }
        field("startTimestamp", FieldTypes.instant)
        field("endTimestamp", FieldTypes.instant) {
            nullable()
            modifiableBySystem()
        }
        field("status", jobExecutionStatusEnumDef) {
            modifiableBySystem()
            lengthConstraint(max = 50)
        }
        field("metrics", FieldTypes.mapOfStringToAny()) {
            modifiableBySystem()
        }
        field("errorMessage", FieldTypes.string) {
            nullable()
            modifiableBySystem()
            lengthConstraint(max = 1000)
        }
        field("stackTrace", FieldTypes.string) {
            nullable()
            modifiableBySystem()
            lengthConstraint(max = 10_000)
        }
        field_lastModifiedTimestamp()
        index {
            indexName("jobName_idx")
            withFieldAscending("jobName")
        }
    }


    val runningJobStateDtoDef = simpleResponseDto("org.maiaframework.job", "RunningJobState") {
        field("id", FieldTypes.uuid)
        field("jobName", jobNameStringType)
        field("invokedBy", FieldTypes.string)
        field("startTimestamp", FieldTypes.instant)
        field("metrics", FieldTypes.mapOfStringToAny())
    }


    val jobExecutionSummaryDtoDef = simpleResponseDto("org.maiaframework.job", "JobExecutionSummary") {
        field("jobExecutionId", FieldTypes.uuid)
        field("jobName", jobNameStringType)
        field("startTimestamp", FieldTypes.instant)
        field("endTimestamp", FieldTypes.instant) {
            nullable()
        }
        field("errorMessage", FieldTypes.string) {
            nullable()
        }
    }


    val jobExecutionHistoryItemDtoDef = simpleResponseDto("org.maiaframework.job", "JobExecutionHistoryItem") {
        field("jobExecutionId", FieldTypes.uuid)
        field("jobName", jobNameStringType)
        field("invokedBy", FieldTypes.string)
        field("startTimestamp", FieldTypes.instant)
        field("endTimestamp", FieldTypes.instant) {
            nullable()
        }
        field("status", jobExecutionStatusEnumDef)
        field("errorMessage", FieldTypes.string) {
            nullable()
        }
        field("metrics", FieldTypes.mapOfStringToAny())
    }


    val jobStateDtoDef = simpleResponseDto("org.maiaframework.job", "JobState") {
        field("jobName", jobNameStringType)
        field("description", FieldTypes.string) {
            nullable()
        }
        field("runningJobs", fieldListOf(runningJobStateDtoDef))
        field("recentlyFailedExecutions", fieldListOf(jobExecutionSummaryDtoDef))
    }


    val jobExecutionDetailDtoDef = simpleResponseDto("org.maiaframework.job", "JobExecutionDetail") {
        field("jobExecutionId", FieldTypes.uuid)
        field("jobName", jobNameStringType)
        field("startTimestamp", FieldTypes.instant)
        field("endTimestamp", FieldTypes.instant) {
            nullable()
        }
        field("errorMessage", FieldTypes.string) {
            nullable()
        }
        field("stackTrace", FieldTypes.string) {
            nullable()
        }
    }


}
