package org.maiaframework.amy.project

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID


/** A user-defined date with a label, for a project's charts to mark. */
data class ProjectMarker(val id: UUID, val date: LocalDate, val label: String)


/** What is stored for a project, earliest first. */
data class ProjectMarkers(val markers: List<ProjectMarker>)


/** One row to save, as it arrived: untyped so that a missing or unreadable date is refused with a clear message. */
data class ProjectMarkerRowInput(val date: String?, val label: String?)


/** The markers sent to be saved are not valid; the message says which one and why. */
class ProjectMarkerRequestException(message: String) : RuntimeException(message)


/** A project's date markers: Amy's own data, which never touches Jira or the chart data (ADR-0009). */
@Service
class ProjectMarkerService(
    private val projectMarkerRepo: ProjectMarkerRepo
) {


    fun markers(projectId: UUID): ProjectMarkers {

        val stored = this.projectMarkerRepo.findAllBy(ProjectMarkerEntityFilters().amyProject `eq` projectId)
            .sortedWith(compareBy({ it.markerDate }, { it.label }))
            .map { ProjectMarker(it.id, it.markerDate, it.label) }

        return ProjectMarkers(stored)

    }


    /**
     * Replaces all the project's markers with [rows] in one transaction.
     *
     * @throws ProjectMarkerRequestException when a row is not valid; nothing is changed then
     */
    @Transactional
    fun replace(projectId: UUID, rows: List<ProjectMarkerRowInput>): ProjectMarkers {

        if (rows.size > MAX_MARKERS) throw ProjectMarkerRequestException("A project can have at most $MAX_MARKERS markers.")

        val valid = rows.mapIndexed { index, row -> validated(index + 1, row) }

        deleteAllFor(projectId)

        valid.forEach { (date, label) ->
            this.projectMarkerRepo.insert(ProjectMarkerEntity.newInstance(amyProject = projectId, label = label, markerDate = date))
        }

        return markers(projectId)

    }


    /** Deletes every stored marker of the project. */
    @Transactional
    fun deleteAllFor(projectId: UUID) {

        this.projectMarkerRepo.findAllBy(ProjectMarkerEntityFilters().amyProject `eq` projectId)
            .forEach { this.projectMarkerRepo.deleteByPrimaryKey(it.id) }

    }


    private fun validated(position: Int, row: ProjectMarkerRowInput): Pair<LocalDate, String> {

        val label = row.label?.trim().orEmpty()
        if (label.isEmpty()) throw ProjectMarkerRequestException("Marker $position needs a label.")
        if (label.length > MAX_LABEL_LENGTH) throw ProjectMarkerRequestException("Marker $position: the label must be at most $MAX_LABEL_LENGTH characters.")

        val text = row.date?.trim().orEmpty()
        if (text.isEmpty()) throw ProjectMarkerRequestException("Marker '$label' needs a date.")
        val date = try {
            LocalDate.parse(text)
        } catch (e: DateTimeParseException) {
            throw ProjectMarkerRequestException("Marker '$label': '$text' is not a date (expected yyyy-MM-dd).")
        }

        return date to label

    }


    companion object {

        const val MAX_MARKERS = 100

        const val MAX_LABEL_LENGTH = 100

    }


}
