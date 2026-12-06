package org.maiaframework.amy.dashboard

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.maiaframework.amy.project.AgeThresholdEntity
import org.maiaframework.amy.project.AgeThresholdRepo
import org.springframework.beans.factory.annotation.Autowired
import tools.jackson.databind.json.JsonMapper
import java.util.UUID


/** The Ageing card's Age Thresholds dialog, against the fake Jira's edge-case board (plotted columns To Do, Doing and Review). */
class AgeThresholdsPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var ageThresholdRepo: AgeThresholdRepo


    private val mapper = JsonMapper.builder().build()


    private lateinit var projectId: String


    @BeforeAll
    fun useTheEdgeSite() {

        fakeJira.site = FakeJiraSites.edgeCases()

    }


    @AfterAll
    fun restoreTheLaSite() {

        fakeJira.site = FakeJiraSites.la()

    }


    @BeforeEach
    fun createAProject() {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val result = send(
            "POST", "/api/amy/projects", session,
            """{"name":"Thresholds one","jiraFilterId":"30001","boardId":2,"startColumn":"Doing","doneColumn":"Done"}"""
        )
        assertThat(result.response.status).isEqualTo(201)
        projectId = mapper.readTree(result.response.contentAsString).path("id").asString()

    }


    @AfterEach
    fun signOut() {

        // A dialog left open by a test would block the menu
        page.keyboard().press("Escape")
        if (button("User menu").count() > 0) {
            button("User menu").click()
            menuItem("Sign out").click()
            loginPage.assertOnPage()
        }

    }


    @Test
    fun `the dialog lists the plotted columns with the defaults 5, 10 and 15`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            openAgeThresholds()

            assertThat(ageThresholdHeadings()).containsExactly("Column", "Warning", "Overdue", "Critical")
            // The Done column and later ones are not plotted, so not listed
            assertThat(ageThresholdColumns()).containsExactly("To Do", "Doing", "Review")
            assertThat(ageThresholdValues("To Do")).containsExactly("5", "10", "15")
            assertThat(ageThresholdValues("Review")).containsExactly("5", "10", "15")
        }

    }


    @Test
    fun `a stored row wins over the defaults and a row for a column that is not plotted is ignored`() {

        store("Doing", 2, 4, 6)
        store("Done", 1, 2, 3)
        store("Renamed Away", 7, 8, 9)

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            openAgeThresholds()

            assertThat(ageThresholdColumns()).containsExactly("To Do", "Doing", "Review")
            assertThat(ageThresholdValues("Doing")).containsExactly("2", "4", "6")
            assertThat(ageThresholdValues("To Do")).containsExactly("5", "10", "15")
        }

    }


    @Test
    fun `the dialog is read-only and Close dismisses it`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            openAgeThresholds()
            assertThat(ageThresholdColumns()).isNotEmpty()

            assertThat(page.locator("[data-testid='age-thresholds-dialog'] input").count()).isZero()
            assertThat(page.getByTestId("age-thresholds-dialog").getByRole(com.microsoft.playwright.options.AriaRole.BUTTON).allInnerTexts().map { it.trim() })
                .containsExactly("Close")

            closeAgeThresholds()
        }

    }


    private fun store(column: String, warning: Int, overdue: Int, critical: Int) {

        this.ageThresholdRepo.insert(
            AgeThresholdEntity.newInstance(
                amyProject = UUID.fromString(projectId),
                columnName = column,
                criticalDays = critical,
                overdueDays = overdue,
                warningDays = warning
            )
        )

    }


    private fun `sign in and open the dashboard`() {

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()
        page.waitForURL("**/projects/$projectId")
        projectDashboardPage.assertOnPage()

    }


}
