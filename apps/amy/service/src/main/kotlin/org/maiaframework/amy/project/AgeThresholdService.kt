package org.maiaframework.amy.project

import com.fasterxml.jackson.annotation.JsonUnwrapped
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigInteger
import java.util.UUID


/** The three Age thresholds of one board column, each the Age in whole days at which that level starts. */
data class AgeThresholdDays(val warningDays: Int, val overdueDays: Int, val criticalDays: Int)


/** One column's thresholds; the days are unwrapped so the JSON stays flat: columnName, warningDays, overdueDays, criticalDays. */
data class ColumnAgeThresholds(val columnName: String, @get:JsonUnwrapped val days: AgeThresholdDays)


/**
 * One row of a matrix to save, as it arrived. The days are untyped so that 1.5, text and null are refused with a clear
 * message rather than coerced; [AgeThresholdService.replace] validates them.
 */
data class AgeThresholdRowInput(val columnName: String?, val warningDays: Any?, val overdueDays: Any?, val criticalDays: Any?)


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
            .map { ColumnAgeThresholds(it.columnName, AgeThresholdDays(it.warningDays, it.overdueDays, it.criticalDays)) }

        return AgeThresholds(stored, DEFAULTS)

    }


    /**
     * Replaces all the project's rows with [rows] in one transaction. The matrix is the whole set the dialog showed, so rows
     * for columns it no longer lists are dropped; nothing here needs Jira.
     *
     * @throws AgeThresholdRequestException when a row is not valid; nothing is changed then
     */
    @Transactional
    fun replace(projectId: UUID, rows: List<AgeThresholdRowInput>): AgeThresholds {

        val valid = validated(rows)

        deleteAllFor(projectId)

        valid.forEach {
            this.ageThresholdRepo.insert(
                AgeThresholdEntity.newInstance(
                    amyProject = projectId,
                    columnName = it.columnName,
                    criticalDays = it.days.criticalDays,
                    overdueDays = it.days.overdueDays,
                    warningDays = it.days.warningDays
                )
            )
        }

        return thresholds(projectId)

    }


    /** Deletes every stored row of the project. */
    @Transactional
    fun deleteAllFor(projectId: UUID) {

        this.ageThresholdRepo.findAllBy(AgeThresholdEntityFilters().amyProject `eq` projectId)
            .forEach { this.ageThresholdRepo.deleteByPrimaryKey(it.id) }

    }


    private fun validated(rows: List<AgeThresholdRowInput>): List<ColumnAgeThresholds> {

        val seen = mutableSetOf<String>()
        return rows.map { row ->
            val column = row.columnName?.trim().orEmpty()
            if (column.isEmpty()) throw AgeThresholdRequestException("Every row needs a column name.")
            if (!seen.add(column)) throw AgeThresholdRequestException("Column '$column' appears more than once.")
            val days = AgeThresholdDays(
                wholeDays(column, "Warning", row.warningDays),
                wholeDays(column, "Overdue", row.overdueDays),
                wholeDays(column, "Critical", row.criticalDays)
            )
            if (!(days.warningDays < days.overdueDays && days.overdueDays < days.criticalDays)) {
                throw AgeThresholdRequestException("Column '$column': Warning must be less than Overdue, and Overdue less than Critical.")
            }
            ColumnAgeThresholds(column, days)
        }

    }


    private fun wholeDays(column: String, level: String, value: Any?): Int {

        val notWhole = AgeThresholdRequestException("Column '$column': $level must be a whole number from 1 to $MAX_DAYS.")
        return when (value) {
            null -> throw AgeThresholdRequestException("Column '$column': $level must not be blank.")
            is Int, is Long, is BigInteger -> {
                val whole = if (value is BigInteger) value else BigInteger.valueOf((value as Number).toLong())
                if (whole < BigInteger.ONE || whole > BigInteger.valueOf(MAX_DAYS.toLong())) throw notWhole
                whole.toInt()
            }
            else -> throw notWhole
        }

    }


    companion object {

        /** The only place the defaults are defined; they are applied at read time, never stored. */
        /** The largest threshold, in days, that the dialog and the server accept (about ten years). */
        const val MAX_DAYS = 3650

        val DEFAULTS = AgeThresholdDays(warningDays = 5, overdueDays = 10, criticalDays = 15)

    }


}
