package org.maiaframework.amy.slice

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest
import org.maiaframework.amy.testing.pages.AllowlistBlotterPage
import org.maiaframework.amy.testing.pages.AllowlistCreatePage
import org.maiaframework.amy.testing.pages.AllowlistViewPage


/**
 * The whole first slice end to end, through the browser, against the fake Jira's LA-shaped site: the seeded system
 * admin signs in, approves a Jira project, creates an Amy project on its board, and sees the ageing chart's points.
 */
class SliceOneJourneyPlaywrightTest : AbstractPlaywrightTest() {


    @AfterEach
    fun signOut() {

        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()

    }


    @Test
    fun `sign in, allowlist a Jira project, create an Amy project and see its ageing points`() {

        `allowlist only`()

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()

        projectsPage.assertOnPage()
        projectsPage.assertNewProjectIsDisabledBecauseTheAllowlistIsEmpty()

        // Approve the Jira project
        val allowlistPage = AllowlistBlotterPage(page, urlHelper)
        button("Main menu").click()
        menuItem("Jira projects").click()
        allowlistPage.assertOnPage()
        allowlistPage.clickAddButton()
        AllowlistCreatePage(page, urlHelper).apply {
            assertOnPage()
            fillKey("LA")
            clickSubmitButton()
        }
        AllowlistViewPage(page, urlHelper).assertOnPage()

        // Create an Amy project on its board
        button("Main menu").click()
        menuItem("Projects").click()
        projectsPage.assertOnPage()
        projectsPage.clickNewProject()

        projectCreatePage.apply {
            assertOnPage()
            fillName("Slice one project")
            chooseJiraProject("LA")
            chooseBoard("LA board")
            assertStartColumnIs("In Progress")
            chooseDoneColumn("Done")
            clickSave()
        }

        // The dashboard shows the ageing chart with points
        projectDashboardPage.apply {
            assertOnPage()
            assertShowsProject("Slice one project")
            assertChartIsShown()
            assertThat(plottedKeys()).isNotEmpty().allMatch { it.startsWith("LA-") }
        }

    }


}
