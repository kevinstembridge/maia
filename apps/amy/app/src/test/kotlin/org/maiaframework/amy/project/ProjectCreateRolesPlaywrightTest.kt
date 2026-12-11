package org.maiaframework.amy.project

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest
import org.maiaframework.amy.jira.fake.FakeJiraSites


/**
 * The create-project form's Triage, Backlog and Done columns (ADR-0015), against the fake Jira's LA board, which
 * reads Triage, Feature Backlog, Tech Backlog, In Progress, Ready for Release, Cleanup, Done.
 */
class ProjectCreateRolesPlaywrightTest : AbstractPlaywrightTest() {


    @AfterEach
    fun signOut() {

        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()

    }


    private fun openCreateForm() {

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()
        projectsPage.assertOnPage()
        projectsPage.clickNewProject()
        projectCreatePage.apply {
            assertOnPage()
            fillName("Roles project")
            chooseBoard("LA board")
        }

    }


    @Test
    fun `nothing is pre-selected and Save stays disabled until Triage, Backlog and Done are chosen`() {

        openCreateForm()

        projectCreatePage.apply {
            assertNoRoleChosen()
            assertSaveEnabled(false)

            chooseTriageColumn("Triage")
            assertSaveEnabled(false)

            chooseBacklogColumns("Feature Backlog")
            assertSaveEnabled(false)

            chooseDoneColumn("Done")
            assertNoRolesViolation()
            assertSaveEnabled(true)
        }

    }


    @Test
    fun `a column taken by one role is not offered to another`() {

        openCreateForm()

        projectCreatePage.apply {
            assertOffered("triageColumn", "Triage", "Feature Backlog", "Tech Backlog", "In Progress", "Ready for Release", "Cleanup", "Done")

            chooseTriageColumn("Triage")
            chooseBacklogColumns("Feature Backlog")
            chooseDoneColumn("Done")

            assertOffered("triageColumn", "Triage", "Tech Backlog", "In Progress", "Ready for Release", "Cleanup")
            assertOffered("backlogColumns", "Feature Backlog", "Tech Backlog", "In Progress", "Ready for Release", "Cleanup")
            assertOffered("doneColumn", "Tech Backlog", "In Progress", "Ready for Release", "Cleanup", "Done")
        }

    }


    @Test
    fun `each rule violation shows its message and keeps Save disabled`() {

        openCreateForm()

        projectCreatePage.apply {
            // Triage is not the first column
            chooseTriageColumn("Feature Backlog")
            chooseBacklogColumns("Tech Backlog")
            chooseDoneColumn("Done")
            assertRolesViolation("The Triage column must be the first column of the board that has statuses.")
            assertSaveEnabled(false)
        }

        // Start again with the right Triage and a Backlog column that follows a Started column
        projectCreatePage.apply {
            chooseTriageColumn("Triage")
            assertRolesViolation("The Backlog columns must follow the Triage column with no Started column between them.")
            assertSaveEnabled(false)
        }

    }


    @Test
    fun `columns after Done are refused with Done means Done`() {

        openCreateForm()

        projectCreatePage.apply {
            chooseTriageColumn("Triage")
            chooseBacklogColumns("Feature Backlog", "Tech Backlog")
            chooseDoneColumn("Cleanup")
            assertRolesViolation("Done means Done: work needed after it should be raised as a new work item")
            assertSaveEnabled(false)

            chooseDoneColumn("Done")
            assertNoRolesViolation()
            assertSaveEnabled(true)
        }

    }


    @Test
    fun `a board with no Started column is refused`() {

        openCreateForm()

        projectCreatePage.apply {
            chooseTriageColumn("Triage")
            chooseBacklogColumns("Feature Backlog", "Tech Backlog", "In Progress", "Ready for Release", "Cleanup")
            chooseDoneColumn("Done")
            assertRolesViolation("The board needs at least one Started column between the Backlog columns and the Done column.")
            assertSaveEnabled(false)
        }

    }


    @Test
    fun `a project created with roles opens its dashboard`() {

        openCreateForm()

        projectCreatePage.apply {
            chooseTriageColumn("Triage")
            chooseBacklogColumns("Feature Backlog", "Tech Backlog")
            chooseDoneColumn("Done")
            clickSave()
        }

        projectDashboardPage.apply {
            assertOnPage()
            assertShowsProject("Roles project")
            assertChartIsShown()
        }

    }


}
