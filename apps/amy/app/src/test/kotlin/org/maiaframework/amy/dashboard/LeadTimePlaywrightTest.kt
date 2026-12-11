package org.maiaframework.amy.dashboard

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.maiaframework.amy.jira.fake.FakeVersion
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import tools.jackson.databind.json.JsonMapper


/**
 * The Lead Time card, on the fake Jira's `LT` board. Its finished issues, as (Lead time days, Cycle time days):
 * LT-1 (9, 5), LT-2 (6, 3), LT-3 (3, 3: never in a Backlog column), LT-4 (6, 0: skipped every Started column), LT-5 (11, 9: reopened).
 */
class LeadTimePlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var jdbc: JdbcTemplate


    private val mapper = JsonMapper.builder().build()


    @BeforeAll
    fun useTheLeadTimeSite() {

        val site = FakeJiraSites.leadTime()
        fakeJira.site = site.copy(boards = site.boards.map { it.copy(versions = listOf(FakeVersion("1.0", "2026-06-10", released = true))) })

    }


    @AfterAll
    fun restoreTheLaSite() {

        fakeJira.site = FakeJiraSites.la()

    }


    @AfterEach
    fun signOut() {

        if (button("User menu").count() > 0) {
            button("User menu").click()
            menuItem("Sign out").click()
            loginPage.assertOnPage()
        }

    }


    @Test
    fun `the Lead Time card sits beside Cycle Time on the second row`() {

        openDashboard(createProject("LT order"))

        assertThat(projectDashboardPage.cardIdsInOrder())
            .containsExactly("ageing-card", "correctness-card", "cycle-time-card", "lead-time-card", "flow-efficiency-card", "throughput-card", "forecast-card")

    }


    @Test
    fun `lead time and cycle time differ on the same issues`() {

        openDashboard(createProject("LT values"))

        projectDashboardPage.apply {
            assertLeadTimeChartIsShown()
            chooseCycleTimeRange("5/18/2026", "6/14/2026")

            assertLeadTimeKeys("LT-1", "LT-2", "LT-3", "LT-4", "LT-5")
            assertCycleTimeKeys("LT-1", "LT-2", "LT-3", "LT-4", "LT-5")

            assertThat(listOf("LT-1", "LT-2", "LT-3", "LT-4", "LT-5").map { leadDaysOf(it) }).containsExactly(9.0, 6.0, 3.0, 6.0, 11.0)
            assertThat(listOf("LT-1", "LT-2", "LT-3", "LT-4", "LT-5").map { cycleDaysOf(it) }).containsExactly(5.0, 3.0, 3.0, 0.0, 9.0)

            // Five points draw percentile lines, from each card's own values (nearest rank: P50 is the third of five)
            assertThat(percentileValues("lead-time")[50]).isEqualTo(6.0)
            assertThat(percentileValues("cycle-time")[50]).isEqualTo(3.0)
        }

    }


    @Test
    fun `the Lead Time card filters by issue type and date range without touching Cycle Time, and offers its help`() {

        openDashboard(createProject("LT filters"))

        projectDashboardPage.apply {
            assertLeadTimeChartIsShown()
            chooseCycleTimeRange("5/18/2026", "6/14/2026")

            chooseLeadTimeIssueTypes("Story")
            assertLeadTimeKeys("LT-1", "LT-5")
            assertLeadTimeIssueTypesSelected("Story")
            assertCycleTimeKeys("LT-1", "LT-2", "LT-3", "LT-4", "LT-5")

            chooseLeadTimeIssueTypes("Story", "Bug", "Task")
            // The date range is the dashboard's: both cards follow it
            chooseCycleTimeRange("6/1/2026", "6/10/2026")
            assertLeadTimeKeys("LT-2", "LT-3")
            assertCycleTimeKeys("LT-2", "LT-3")

            chooseCycleTimeRange("1/1/2026", "1/31/2026")
            assertLeadTimeEmptyStateShown()

            assertThat(chartHelpText("lead-time")).contains("Purpose").contains("How it is calculated").contains("Lead time")
                .contains("Backlog column").contains("Cycle Time").contains("Release dates and date markers")
        }

    }


    @Test
    fun `releases and date markers can be shown on the Lead Time chart and are remembered under its own key`() {

        val project = createProject("LT overlays")
        openDashboard(project)

        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.apply {
            addMarker("2026-06-10", "Demo")
            saveMarkers()
            assertMarkerRows(1)
        }
        page.navigate(urlHelper.url("/projects/$project"))
        projectDashboardPage.assertOnPage()

        projectDashboardPage.apply {
            assertLeadTimeChartIsShown()
            chooseCycleTimeRange("5/18/2026", "6/14/2026")

            assertMarkedReleases("lead-time")
            chooseReleaseDates("lead-time", true)
            assertMarkedReleases("lead-time", "1.0 2026-06-10")
            assertMarkedReleases("cycle-time")

            assertMarkedMarkers("lead-time")
            chooseDateMarkers("lead-time", "Demo")
            assertMarkedMarkers("lead-time", "Demo 2026-06-10")
            assertMarkedMarkers("cycle-time")

            page.reload()
            assertOnPage()
            assertLeadTimeChartIsShown()
            assertThat(tickedDateMarkers("lead-time")).containsExactly("Demo")
            assertThat(tickedDateMarkers("cycle-time")).isEmpty()
            chooseDateMarkers("lead-time")
        }

    }


    @Test
    fun `hovering a Lead Time point shows the issue, summary and days, and clicking opens it in Jira`() {

        openDashboard(createProject("LT point"))

        projectDashboardPage.apply {
            assertLeadTimeChartIsShown()
            chooseCycleTimeRange("5/18/2026", "6/14/2026")
            // Two points draw no percentile lines, whose labels could sit over a marker and take the click
            chooseLeadTimeIssueTypes("Task")

            val tooltip = tooltipFor("LT-4", "lead-time-chart")
            assertThat(tooltip).contains("LT-4").contains("Skipped every started column").contains("Days").contains("6").contains("Finished")

            val tab = clickPointAndGetNewTab("LT-4", "lead-time-chart")
            assertThat(tab.url()).endsWith("/browse/LT-4")
        }

    }


    @Test
    fun `a Backlog column the board lost replaces only the Lead Time chart with the board changed message`() {

        val project = createProject("LT lost backlog")
        jdbc.update("update amy.amy_project set backlog_columns = '{Feature Backlog,Gone From Jira}' where id = ?::uuid", project)

        openDashboard(project)

        projectDashboardPage.apply {
            assertLeadTimeBoardChangedShown("re-pick the Triage, Backlog and Done columns")
            assertCycleTimeChartIsShown()
            chooseCycleTimeRange("5/18/2026", "6/14/2026")
            assertCycleTimeKeys("LT-1", "LT-2", "LT-3", "LT-4", "LT-5")
            assertChartIsShown()
            assertThroughputChartIsShown()
            assertThat(cardIdsInOrder()).contains("lead-time-card")
        }

    }


    private fun openDashboard(project: String) {

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()
        button("User menu").waitFor()
        page.navigate(urlHelper.url("/projects/$project"))
        projectDashboardPage.assertOnPage()

    }


    private fun createProject(name: String): String {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val result = send(
            "POST", "/api/amy/projects", session,
            """{"name":"$name","jiraFilterId":"40001","boardId":3,"triageColumn":"Triage","backlogColumns":["Feature Backlog","Tech Backlog"],"doneColumn":"Done"}"""
        )
        assertThat(result.response.status).isEqualTo(201)

        return mapper.readTree(result.response.contentAsString).path("id").asString()

    }


}
