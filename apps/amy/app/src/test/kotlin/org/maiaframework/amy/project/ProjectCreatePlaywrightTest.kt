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
    fun `the admin creates a project from a board`() {


        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()

        projectsPage.assertOnPage()
        projectsPage.assertShowsNoProjects()
        projectsPage.clickNewProject()

        projectCreatePage.apply {
            assertOnPage()

            // The sections unlock in order
            assertSectionDisabled("boardId")
            fillName("Journey project")
            assertSectionDisabled("startColumn")
            chooseBoard("LA board")

            // Start defaults to In Progress, and the summary counts the issues in scope
            assertStartColumnIs("In Progress")
            assertIssuesInScope(64)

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


    @Test
    fun `the admin creates a project scoped by a Jira filter`() {

        `sign in as the system admin`()
        projectsPage.clickNewProject()

        projectCreatePage.apply {
            assertOnPage()
            assertNoJqlTextBox()
            fillName("Filtered project")
            searchJiraFilters("bugs")
            chooseJiraFilter("LA bugs")

            // The filter alone scopes 19 issues; choosing the board adds how many of them it returns
            assertIssuesInScope(19)
            chooseBoard("LA board")
            assertIssuesInScope(19)
            assertIssuesOnBoardAtMost(19)

            chooseDoneColumn("Done")
            clickSave()
        }

        projectDashboardPage.apply {
            assertOnPage()
            assertShowsProject("Filtered project")
        }

    }


    @Test
    fun `the admin browses and searches the Jira filters on the create page`() {

        `sign in as the system admin`()
        projectsPage.clickNewProject()

        projectCreatePage.apply {
            assertOnPage()
            fillName("Filter browsing")
            searchJiraFilters("")
            searchJiraFilters("stor")
            assertJiraFilterOptions("LA stories")
            chooseJiraFilter("LA stories")
            assertJiraFilterJql("project = LA AND issuetype = Story")
        }

    }


}
