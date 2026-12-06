package org.maiaframework.amy.project

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID


/** The three Age thresholds of one board column, each the Age in whole days at which that level starts. */
data class AgeThresholdDays(val warningDays: Int, val overdueDays: Int, val criticalDays: Int)


data class ColumnAgeThresholds(val columnName: String, val warningDays: Int, val overdueDays: Int, val criticalDays: Int)


/** What is stored for a project, plus the defaults a column with no stored row takes. */
data class AgeThresholds(val thresholds: List<ColumnAgeThresholds>, val defaults: AgeThresholdDays)


/** The matrix sent to be saved is not valid; the message says which column and why. */
class AgeThresholdRequestException(message: String) : RuntimeException(message)


/**
 * A project's Age thresholds, which are Amy's own data: they never touch Jira or the chart data (ADR-0009). Which
 * columns the chart plots is the chart's business, so stored rows for other columns are returned and ignored by the card.
 */
@Service
class AgeThresholdService(
    private val ageThresholdRepo: AgeThresholdRepo
) {


    fun thresholds(projectId: UUID): AgeThresholds {

        val stored = this.ageThresholdRepo.findAllBy(AgeThresholdEntityFilters().amyProject `eq` projectId)
            .sortedBy { it.columnName }
            .map { ColumnAgeThresholds(it.columnName, it.warningDays, it.overdueDays, it.criticalDays) }

        return AgeThresholds(stored, DEFAULTS)

    }


    /**
     * Replaces all the project's rows with [rows] in one transaction. The matrix is the whole set the dialog showed, so rows
     * for columns it no longer lists are dropped; nothing here needs Jira.
     */
    @Transactional
    fun replace(projectId: UUID, rows: List<ColumnAgeThresholds>): AgeThresholds {

        validate(rows)

        this.ageThresholdRepo.findAllBy(AgeThresholdEntityFilters().amyProject `eq` projectId)
            .forEach { this.ageThresholdRepo.deleteByPrimaryKey(it.id) }

        rows.forEach {
            this.ageThresholdRepo.insert(
                AgeThresholdEntity.newInstance(
                    amyProject = projectId,
                    columnName = it.columnName,
                    criticalDays = it.criticalDays,
                    overdueDays = it.overdueDays,
                    warningDays = it.warningDays
                )
            )
        }

        return thresholds(projectId)

    }


    private fun validate(rows: List<ColumnAgeThresholds>) {

        val seen = mutableSetOf<String>()
        rows.forEach {
            if (it.columnName.isBlank()) throw AgeThresholdRequestException("Every row needs a column name.")
            if (!seen.add(it.columnName)) throw AgeThresholdRequestException("Column '${it.columnName}' appears more than once.")
            if (it.warningDays < 1 || it.overdueDays < 1 || it.criticalDays < 1) {
                throw AgeThresholdRequestException("Column '${it.columnName}': each threshold must be a whole number of at least 1.")
            }
            if (!(it.warningDays < it.overdueDays && it.overdueDays < it.criticalDays)) {
                throw AgeThresholdRequestException("Column '${it.columnName}': Warning must be less than Overdue, and Overdue less than Critical.")
            }
        }

    }


    companion object {

        /** The only place the defaults are defined; they are applied at read time, never stored. */
        val DEFAULTS = AgeThresholdDays(warningDays = 5, overdueDays = 10, criticalDays = 15)

    }


}
