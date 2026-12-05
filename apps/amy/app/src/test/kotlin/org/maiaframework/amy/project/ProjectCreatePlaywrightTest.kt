package org.maiaframework.amy.project

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest
import org.maiaframework.amy.jira.fake.FakeFilter
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.maiaframework.amy.jira.fake.ScriptedResponse


/** A user creates an Amy project against the fake Jira. */
class ProjectCreatePlaywrightTest : AbstractPlaywrightTest() {


    @AfterEach
    fun signOut() {

        fakeJira.site = FakeJiraSites.la()
        fakeJira.clearScripts()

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


    @Test
    fun `a currentUser filter shows a warning but can still be saved`() {

        fakeJira.site = FakeJiraSites.la().let {
            it.copy(filters = it.filters + FakeFilter("10050", "My LA issues", "Grace Hopper", "project = LA AND assignee = currentUser()"))
        }
        `sign in as the system admin`()
        projectsPage.clickNewProject()

        projectCreatePage.apply {
            assertOnPage()
            fillName("Mine project")
            searchJiraFilters("My LA")
            chooseJiraFilter("My LA issues")
            assertCurrentUserWarningShown(true)

            chooseBoard("LA board")
            chooseDoneColumn("Done")
            clickSave()
        }

        projectDashboardPage.apply {
            assertOnPage()
            assertShowsProject("Mine project")
        }

    }


    @Test
    fun `a Jira outage while listing filters says Jira could not be reached, not that there are none`() {

        `sign in as the system admin`()
        fakeJira.script("/rest/api/3/filter/search", ScriptedResponse(500, body = "{}"))
        projectsPage.clickNewProject()

        projectCreatePage.apply {
            assertOnPage()
            assertJiraFiltersError("Jira could not be reached")
        }

    }


    @Test
    fun `an unusable filter is refused on save with Jira's message`() {

        `sign in as the system admin`()
        projectsPage.clickNewProject()

        projectCreatePage.apply {
            assertOnPage()
            fillName("Unbounded project")
            searchJiraFilters("bugs")
            chooseJiraFilter("LA bugs")
            assertCurrentUserWarningShown(false)
            assertIssuesInScope(19)
            chooseBoard("LA board")
            chooseDoneColumn("Done")

            fakeJira.script(
                "/rest/api/3/search/jql",
                ScriptedResponse(400, body = """{"errorMessages":["Unbounded JQL queries are not allowed here."]}""")
            )
            clickSave()
            assertCreateErrorContains("Unbounded JQL queries are not allowed here.")
        }

    }


}
