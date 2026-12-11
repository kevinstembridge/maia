package org.maiaframework.amy.jira

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.amy.jira.fake.FakeBoard
import org.maiaframework.amy.jira.fake.FakeIssue
import org.maiaframework.amy.jira.fake.FakeJiraSite
import org.maiaframework.amy.jira.fake.FakeJiraSites


/** The fake Jira boards read Triage, Backlog columns, Started columns, Done, and their histories cover every route through them. */
class FakeJiraSitesTest {


    private val site: FakeJiraSite = FakeJiraSites.leadTime()
    private val board: FakeBoard = site.boards.first()

    private fun statusesOf(column: String): Set<String> = board.columns.first { it.name == column }.statusIds.toSet()

    private val backlogStatuses: Set<String> = statusesOf("Feature Backlog") + statusesOf("Tech Backlog")
    private val startedStatuses: Set<String> = listOf("In Progress", "In Review").flatMap { statusesOf(it) }.toSet()
    private val doneStatus: String = board.columns.last().statusIds.single()

    private fun visited(issue: FakeIssue): List<String> = issue.transitions.map { it.toStatusId }

    private fun issue(summaryStart: String): FakeIssue = site.issues.first { it.summary.startsWith(summaryStart) }


    @Test
    fun `the board reads Triage, two parallel Backlog columns, Started columns, a column with no statuses, then Done last`() {

        assertThat(board.columns.map { it.name })
            .containsExactly("Triage", "Feature Backlog", "Tech Backlog", "In Progress", "In Review", "Parking", "Done")

        assertThat(board.columns.first { it.name == "Parking" }.statusIds).isEmpty()
        assertThat(board.columns.last().name).isEqualTo("Done")

    }


    @Test
    fun `every history is in time order, ends in the issue's status and uses only the site's statuses`() {

        val known = site.statuses.map { it.id }.toSet()

        site.issues.forEach { issue ->
            assertThat(issue.transitions.map { it.at }).isSorted()
            assertThat(issue.transitions.last().toStatusId).isEqualTo(issue.statusId)
            assertThat(visited(issue)).allMatch { it in known }
        }

    }


    @Test
    fun `histories cover entering a Backlog column, never entering one, skipping every Started column and reopening after Done`() {

        assertThat(visited(issue("Entered a backlog"))).anyMatch { it in backlogStatuses }
        assertThat(visited(issue("Parallel tech backlog"))).containsAnyElementsOf(statusesOf("Tech Backlog"))
        assertThat(visited(issue("Never in a backlog"))).noneMatch { it in backlogStatuses }
        assertThat(visited(issue("Skipped every started"))).noneMatch { it in startedStatuses }
        assertThat(visited(issue("Skipped every started"))).contains(doneStatus)

        val reopened = visited(issue("Reopened after done"))
        val firstDone = reopened.indexOf(doneStatus)
        assertThat(firstDone).isGreaterThanOrEqualTo(0)
        assertThat(reopened.drop(firstDone + 1)).anyMatch { it in startedStatuses }
        assertThat(reopened.last()).isEqualTo(doneStatus)

    }


}
