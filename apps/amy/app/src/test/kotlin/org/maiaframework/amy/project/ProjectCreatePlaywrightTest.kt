package org.maiaframework.amy.project

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest


/** A user creates an Amy project against the fake Jira. */
class ProjectCreatePlaywrightTest : AbstractPlaywrightTest() {


    @AfterEach
    fun signOut() {

        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()

    }


    @Test
    fun `with nothing on the allowlist New project is disabled and says why`() {

        `allowlist only`()

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()

        projectsPage.assertOnPage()
        projectsPage.assertNewProjectIsDisabledBecauseTheAllowlistIsEmpty()

        projectsPage.clickApproveAJiraProjectLink()
        org.maiaframework.amy.testing.pages.AllowlistBlotterPage(page, urlHelper).assertOnPage()

    }


    @Test
    fun `the admin creates a project from an allowlisted Jira project and its board`() {

        `allowlist only`("LA")

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()

        projectsPage.assertOnPage()
        projectsPage.assertShowsNoProjects()
        projectsPage.clickNewProject()

        projectCreatePage.apply {
            assertOnPage()

            // The sections unlock in order
            assertSectionDisabled("jiraProjectKeys")
            fillName("Journey project")
            chooseJiraProject("LA")
            assertSectionDisabled("startColumn")
            chooseBoard("LA board")

            // Start defaults to In Progress, and the summary counts the issues in scope
            assertStartColumnIs("In Progress")
            assertIssuesInScope(77)

            chooseDoneColumn("Done")
            clickSave()
        }

        projectDashboardPage.apply {
            assertOnPage()
            assertShowsProject("Journey project")
        }

        // With exactly one project, the Projects page goes straight to it
        projectsPage.tryToNavigateToMe()
        projectDashboardPage.assertOnPage()
        projectDashboardPage.assertShowsProject("Journey project")

    }


}
