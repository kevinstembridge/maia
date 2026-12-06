package org.maiaframework.amy.project

import org.springframework.stereotype.Service
import java.util.UUID


/** The three Age thresholds of one board column, each the Age in whole days at which that level starts. */
data class AgeThresholdDays(val warningDays: Int, val overdueDays: Int, val criticalDays: Int)


data class ColumnAgeThresholds(val columnName: String, val warningDays: Int, val overdueDays: Int, val criticalDays: Int)


/** What is stored for a project, plus the defaults a column with no stored row takes. */
data class AgeThresholds(val thresholds: List<ColumnAgeThresholds>, val defaults: AgeThresholdDays)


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


    companion object {

        /** The only place the defaults are defined; they are applied at read time, never stored. */
        val DEFAULTS = AgeThresholdDays(warningDays = 5, overdueDays = 10, criticalDays = 15)

    }


}
