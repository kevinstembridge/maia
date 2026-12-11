package org.maiaframework.amy.slice

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest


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
    fun `sign in, create an Amy project and see its ageing points`() {


        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()

        projectsPage.assertOnPage()

        // Create an Amy project on its board
        projectsPage.clickNewProject()

        projectCreatePage.apply {
            assertOnPage()
            fillName("Slice one project")
            chooseBoard("LA board")
            assertNoRoleChosen()
            chooseTriageColumn("Triage")
            chooseBacklogColumns("Feature Backlog", "Tech Backlog")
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
