package org.maiaframework.amy.dashboard

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest
import org.maiaframework.amy.jira.fake.FakeIssue
import org.maiaframework.amy.jira.fake.FakeJiraSites
import org.maiaframework.amy.jira.fake.FakeTransition
import org.maiaframework.amy.testing.pages.ProjectDashboardPage.CorrectnessWeek
import org.maiaframework.amy.testing.pages.ProjectDashboardPage.FlowEfficiencyWeek
import org.maiaframework.amy.testing.pages.ProjectDashboardPage.ThroughputWeek
import org.maiaframework.amy.jira.fake.ScriptedResponse
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import tools.jackson.databind.json.JsonMapper
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters


/** The project dashboard and its ageing chart, against the fake Jira's edge-case board. */
class DashboardPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var userRepo: UserRepo


    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder


    private val mapper = JsonMapper.builder().build()


    private lateinit var projectId: String


    private fun searches() = fakeJira.requestsTo("/rest/api/3/search/jql").size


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

        projectId = createProject("Edge one")

    }


    @AfterEach
    fun signOutAndReset() {

        fakeJira.clearScripts()
        if (button("User menu").count() > 0) {
            button("User menu").click()
            menuItem("Sign out").click()
            loginPage.assertOnPage()
        }

    }


    @Test
    fun `the dashboard plots the open issues by column with their days in it`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertShowsProject("Edge one")
            assertChartIsShown()

            // Open, on the board, before Done: Done issues, the unmapped one and the board-filtered epic are left out
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            assertThat(columnOf("EDG-1")).isEqualTo("Doing")
            assertThat(columnOf("EDG-3")).isEqualTo("Review")
            assertThat(columnOf("EDG-5")).isEqualTo("Review")

            // Days since the first entry into the current column (EDG-1 first entered Doing on 2 June, though reopened later)
            assertThat(daysOf("EDG-1")).isCloseTo(daysSince("2026-06-02T09:00:00Z"), org.assertj.core.data.Offset.offset(1.0))
            assertThat(daysOf("EDG-3")).isCloseTo(daysSince("2026-06-05T09:00:00Z"), org.assertj.core.data.Offset.offset(1.0))
        }

    }


    @Test
    fun `the dashboard shows Ageing, Correctness, Cycle time, Lead time, Flow efficiency, Throughput, Forecast in that order`() {

        `sign in and open the dashboard`()

        assertThat(projectDashboardPage.cardIdsInOrder())
            .containsExactly("ageing-card", "correctness-card", "cycle-time-card", "lead-time-card", "flow-efficiency-card", "throughput-card", "forecast-card")

    }


    @Test
    fun `the Flow efficiency card asks for waiting columns, and shows no chart, until some are marked`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertFlowEfficiencyAsksForWaitingColumns()
        }

    }


    @Test
    fun `weekly flow efficiency is total active over total active plus waiting time, counting every visit of a bouncing issue`() {

        val project = createProject("Edge flow", waitingColumns = listOf("Review"))
        `sign in and open the dashboard`(projectCount = 2, openProject = project)

        projectDashboardPage.apply {
            assertFlowEfficiencyChartIsShown()
            showAllWeeks()

            // Week of Mon 1 June: only EDG-7 counts: 3 days in Doing, 2 in Review (the waiting column). EDG-2 went straight to Done,
            // so it has no active or waiting time and is left out. Week of Mon 8 June: EDG-8 was in Doing 2 to 6 June and again
            // 8 to 12 June (its 6 to 8 June in Done is neither), so 8 active days over both visits; the Epic EDG-10 adds 8 more.
            // The Bug EDG-9 is not counted by default, and would be left out anyway: Done, back to To Do, Done again, no active time.
            // Weeks with no counted issue have no value: a gap, not 0%
            assertThat(flowEfficiencyWeeks()).containsExactly(
                FlowEfficiencyWeek("2026-06-01", 60, 3.0, 2.0, 1),
                FlowEfficiencyWeek("2026-06-08", 100, 16.0, 0.0, 2)
            )
            // The whole range: 19 active over 21 active plus waiting days, not the mean of the two weeks (80%)
            assertThat(flowEfficiencySummary()).isEqualTo("90%")
        }

    }


    @Test
    fun `a Bug that only bounced between To Do and Done has no flow efficiency to show`() {

        val project = createProject("Edge flow bug", waitingColumns = listOf("Review"))
        `sign in and open the dashboard`(projectCount = 2, openProject = project)

        projectDashboardPage.apply {
            assertFlowEfficiencyChartIsShown()
            showAllWeeks()
            chooseFlowEfficiencyIssueTypes("Bug")

            assertThat(flowEfficiencyWeeks()).isEmpty()
            assertFlowEfficiencyEmptyShown()
        }

    }


    @Test
    fun `the date range and the issue types change the Flow efficiency line`() {

        val project = createProject("Edge flow filters", waitingColumns = listOf("Review"))
        `sign in and open the dashboard`(projectCount = 2, openProject = project)

        projectDashboardPage.apply {
            assertFlowEfficiencyChartIsShown()

            chooseCycleTimeRange("6/8/2026", "6/14/2026")
            assertThat(flowEfficiencyWeeks()).containsExactly(FlowEfficiencyWeek("2026-06-08", 100, 16.0, 0.0, 2))
            assertThat(flowEfficiencySummary()).isEqualTo("100%")

            // Without the Epic only EDG-8 is left in the week of 8 June: its two visits to Doing. 11 active over 13 is 85%
            showAllWeeks()
            chooseFlowEfficiencyIssueTypes("Task")
            assertThat(flowEfficiencyWeeks()).containsExactly(
                FlowEfficiencyWeek("2026-06-01", 60, 3.0, 2.0, 1),
                FlowEfficiencyWeek("2026-06-08", 100, 8.0, 0.0, 1)
            )
            assertThat(flowEfficiencySummary()).isEqualTo("85%")
        }

    }


    @Test
    fun `time in a Backlog column inside the window is neither active nor waiting, and quiet weeks between counted ones are gaps`() {

        val original = fakeJira.site
        fun at(day: String) = Instant.parse("2026-06-${day}T09:00:00Z")
        // To Do 22 to 23, Doing 23 to 25 (2 active), back to To Do 25 to 26 (neither), Doing 26 to 28 (2 active),
        // Review 28 to 30 (2 waiting), Done on Tuesday 30 June: the week of 29 June
        fakeJira.site = original.copy(issues = original.issues + FakeIssue(
            id = "20030", key = "EDG-30", summary = "Sent back to the backlog mid-flight", issueType = "Task", statusId = "20005",
            created = at("22"),
            transitions = listOf(
                FakeTransition(at("22"), null, "20001"), FakeTransition(at("23"), "20001", "20002"),
                FakeTransition(at("25"), "20002", "20001"), FakeTransition(at("26"), "20001", "20002"),
                FakeTransition(at("28"), "20002", "20003"), FakeTransition(at("30"), "20003", "20005")
            )
        ))
        try {
            val project = createProject("Edge flow backlog", waitingColumns = listOf("Review"))
            `sign in and open the dashboard`(projectCount = 2, openProject = project)

            projectDashboardPage.apply {
                assertFlowEfficiencyChartIsShown()
                showAllWeeks()

                // The weeks of 15 and 22 June have no counted issue
                assertThat(flowEfficiencyWeeks().map { it.monday }).containsExactly("2026-06-01", "2026-06-08", "2026-06-29")
                assertThat(flowEfficiencyWeeks().last()).isEqualTo(FlowEfficiencyWeek("2026-06-29", 67, 4.0, 2.0, 1))
            }
        } finally {
            fakeJira.site = original
        }

    }


    @Test
    fun `hovering a Flow efficiency week shows its percentage, active days, waiting days and issues counted`() {

        val project = createProject("Edge flow tooltip", waitingColumns = listOf("Review"))
        `sign in and open the dashboard`(projectCount = 2, openProject = project)

        projectDashboardPage.apply {
            assertFlowEfficiencyChartIsShown()
            showAllWeeks()

            assertThat(hoverFlowEfficiencyWeek("2026-06-01"))
                .contains("Week of Jun 1").contains("60%").contains("3 active days").contains("2 waiting days").contains("1 work item counted")
            assertThat(hoverFlowEfficiencyWeek("2026-06-08"))
                .contains("Week of Jun 8").contains("100%").contains("16 active days").contains("0 waiting days").contains("2 work items counted")
        }

    }


    @Test
    fun `a Flow efficiency week with no counted issue has no marker and so no tooltip`() {

        val original = fakeJira.site
        fun at(day: String) = Instant.parse("2026-06-${day}T09:00:00Z")
        fakeJira.site = original.copy(issues = original.issues + FakeIssue(
            id = "20031", key = "EDG-31", summary = "Finished three weeks later", issueType = "Task", statusId = "20005",
            created = at("22"),
            transitions = listOf(
                FakeTransition(at("22"), null, "20001"), FakeTransition(at("23"), "20001", "20002"),
                FakeTransition(at("28"), "20002", "20003"), FakeTransition(at("30"), "20003", "20005")
            )
        ))
        try {
            val project = createProject("Edge flow gap tooltip", waitingColumns = listOf("Review"))
            `sign in and open the dashboard`(projectCount = 2, openProject = project)

            projectDashboardPage.apply {
                assertFlowEfficiencyChartIsShown()
                showAllWeeks()

                // The weeks of 15 and 22 June are gaps: three markers on the line, for the weeks of 1, 8 and 29 June
                assertThat(flowEfficiencyWeeks().map { it.monday }).containsExactly("2026-06-01", "2026-06-08", "2026-06-29")
                assertThat(flowEfficiencyMarkerCount()).isEqualTo(3)
                assertThat(hoverFlowEfficiencyWeek("2026-06-29")).contains("Week of Jun 29").contains("71%").contains("5 active days").contains("2 waiting days")
            }
        } finally {
            fakeJira.site = original
        }

    }


    @Test
    fun `releases and the project's markers can be marked on the Flow efficiency chart, and the choice is remembered`() {

        val project = createProject("Edge flow releases", waitingColumns = listOf("Review"))
        `sign in and open the dashboard`(projectCount = 2, openProject = project)

        page.navigate(urlHelper.url("/projects/$project/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.apply {
            addMarker("2026-06-09", "Demo")
            saveMarkers()
            assertMarkerRows(1)
        }
        page.navigate(urlHelper.url("/projects/$project"))
        projectDashboardPage.assertOnPage()

        projectDashboardPage.apply {
            assertFlowEfficiencyChartIsShown()
            chooseCycleTimeRange("5/18/2026", "6/14/2026")

            assertMarkedReleases("flow-efficiency")
            chooseReleaseDates("flow-efficiency", true)
            assertMarkedReleases("flow-efficiency", "1.0 2026-06-05", "1.1 2026-06-10")
            chooseReleaseDates("flow-efficiency", false)
            assertMarkedReleases("flow-efficiency")

            assertThat(offeredDateMarkers("flow-efficiency")).containsExactly("Demo")
            chooseDateMarkers("flow-efficiency", "Demo")
            assertMarkedMarkers("flow-efficiency", "Demo 2026-06-09")

            page.reload()
            assertOnPage()
            assertFlowEfficiencyChartIsShown()
            assertThat(tickedDateMarkers("flow-efficiency")).containsExactly("Demo")
            chooseDateMarkers("flow-efficiency")
        }

    }


    @Test
    fun `marking a waiting column in the project settings changes the Flow efficiency chart`() {

        `sign in and open the dashboard`()
        projectDashboardPage.assertFlowEfficiencyAsksForWaitingColumns()

        page.navigate(urlHelper.url("/projects/$projectId/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.chooseWaitingColumns("Review")
        projectSettingsPage.clickSave()
        projectSettingsPage.assertSaved()

        page.navigate(urlHelper.url("/projects/$projectId"))
        projectDashboardPage.assertOnPage()
        projectDashboardPage.apply {
            assertFlowEfficiencyChartIsShown()
            showAllWeeks()
            assertThat(flowEfficiencyWeeks().first()).isEqualTo(FlowEfficiencyWeek("2026-06-01", 60, 3.0, 2.0, 1))
        }

    }


    @Test
    fun `the chosen date range is remembered by the browser`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertThroughputChartIsShown()
            chooseCycleTimeRange("5/18/2026", "6/14/2026")
            page.reload()
            assertOnPage()
            assertThroughputChartIsShown()
            assertThat(cycleTimeRangeFrom()).isEqualTo("5/18/2026")

            chooseCycleTimeQuickRange("4-weeks")
            val from = cycleTimeRangeFrom()
            page.reload()
            assertOnPage()
            assertThat(cycleTimeRangeFrom()).isEqualTo(from)
        }

    }


    @Test
    fun `release dates from Jira can be marked on each chart with a date axis`() {

        `sign in and open the dashboard`()

        // The board has releases 0.9 (20 April), 1.0 (5 June), 1.1 (10 June) and 2.0, which has no date. Only dated releases inside the
        // chart's range are marked
        projectDashboardPage.apply {
            assertThroughputChartIsShown()
            chooseCycleTimeRange("5/18/2026", "6/14/2026")

            // The Cycle time chart's axis runs from the day before the first plotted finish (4 June, EDG-2 straight to Done), so 1.0 is on it
            mapOf(
                "throughput" to listOf("1.0 2026-06-05", "1.1 2026-06-10"),
                "correctness" to listOf("1.0 2026-06-05", "1.1 2026-06-10"),
                "cycle-time" to listOf("1.0 2026-06-05", "1.1 2026-06-10"),
            ).forEach { (card, marked) ->
                assertMarkedReleases(card)

                chooseReleaseDates(card, true)
                assertMarkedReleases(card, *marked.toTypedArray())

                chooseReleaseDates(card, false)
                assertMarkedReleases(card)
            }

            // The choice stays while the range changes: only the releases dated inside the new range are marked
            chooseReleaseDates("throughput", true)
            chooseCycleTimeRange("4/6/2026", "5/3/2026")
            assertMarkedReleases("throughput", "0.9 2026-04-20")
            chooseCycleTimeRange("1/1/2026", "1/31/2026")
            assertMarkedReleases("throughput")
        }

    }


    @Test
    fun `markers defined in the project settings can be chosen from each chart with a date axis`() {

        `sign in and open the dashboard`()

        // The cards offer a marker menu that says there are none until a project admin defines some
        projectDashboardPage.assertThroughputChartIsShown()
        assertThat(projectDashboardPage.offeredDateMarkers("throughput")).isEmpty()

        page.navigate(urlHelper.url("/projects/$projectId/settings"))
        projectSettingsPage.assertOnPage()
        projectSettingsPage.apply {
            addMarker("2026-06-09", "Demo")
            addMarker("2026-06-02", "Planning")
            addMarker("2027-01-01", "Far away")
            addMarker("2026-06-03", "Dropped")
            removeMarker(3)
            saveMarkers()
            assertMarkerRows(3)
        }

        page.navigate(urlHelper.url("/projects/$projectId"))
        projectDashboardPage.assertOnPage()

        projectDashboardPage.apply {
            assertThroughputChartIsShown()
            chooseCycleTimeRange("5/18/2026", "6/14/2026")

            // Earliest first. The Cycle time chart's axis starts on 6 June, so Planning (2 June) falls off its left edge; Far away is
            // outside every chart's range
            listOf("throughput", "correctness", "cycle-time").forEach { card ->
                assertThat(offeredDateMarkers(card)).containsExactly("Planning", "Demo", "Far away")
                assertMarkedMarkers(card)
            }

            mapOf(
                "throughput" to listOf("Planning 2026-06-02", "Demo 2026-06-09"),
                "correctness" to listOf("Planning 2026-06-02", "Demo 2026-06-09"),
                "cycle-time" to listOf("Demo 2026-06-09"),
            ).forEach { (card, marked) ->
                chooseDateMarkers(card, "Planning", "Demo", "Far away")
                assertMarkedMarkers(card, *marked.toTypedArray())

                chooseDateMarkers(card, "Demo")
                assertMarkedMarkers(card, "Demo 2026-06-09")

                chooseDateMarkers(card)
                assertMarkedMarkers(card)
            }

            // The choice is remembered by the browser: it survives a reload
            chooseDateMarkers("throughput", "Demo")
            page.reload()
            assertOnPage()
            assertThroughputChartIsShown()
            // (the reload may leave the date range elsewhere, so look at the menu's ticks, not at the lines)
            assertThat(tickedDateMarkers("throughput")).containsExactly("Demo")
            chooseDateMarkers("throughput")
        }

    }


    @Test
    fun `every chart has a help icon whose dialog explains its purpose and calculation`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            listOf("ageing", "correctness", "throughput", "cycle-time", "lead-time", "flow-efficiency", "forecast").forEach { prefix ->
                assertThat(chartHelpText(prefix)).contains("Purpose").contains("How it is calculated")
            }
        }

    }


    @Test
    fun `the forecast card answers how many issues will be done by a date, and follows its own sample window`() {

        `sign in and open the dashboard`()

        // The fixtures finish 2 issues in each of the weeks of 1 and 8 June 2026; a 4-week range from 18 May holds two zero weeks
        // before them, so every week resampled gives 0 or 2
        val forecastStart = nextMonday()
        val twoWeeksIn = forecastStart.plusDays(13)

        projectDashboardPage.apply {
            assertForecastCardIsShown()
            chooseForecastWindow("5/18/2026", "6/14/2026")

            enterForecastDate(twoWeeksIn.toString())
            val twoWeeks = forecastLevels()
            assertThat(twoWeeks.keys).containsExactlyInAnyOrder(50, 70, 85, 95)
            assertThat(twoWeeks.values).allMatch { it in 0..4 && it % 2 == 0 }
            assertThat(twoWeeks[50]).isGreaterThanOrEqualTo(twoWeeks[70]!!)
            assertThat(twoWeeks[70]).isGreaterThanOrEqualTo(twoWeeks[85]!!)
            assertThat(twoWeeks[85]).isGreaterThanOrEqualTo(twoWeeks[95]!!)
            assertThat(forecastLevelsText()).contains("50%").contains("95%")
            assertThat(forecastStartNote()).startsWith("Forecast starts week of").contains(forecastStart.dayOfMonth.toString())

            // One more week can only be as many or more issues at the median
            enterForecastDate(twoWeeksIn.plusDays(7).toString())
            assertThat(forecastLevels()[50]).isGreaterThanOrEqualTo(twoWeeks[50]!!)
        }

    }


    @Test
    fun `when will N be done runs up to 5 years, cautions beyond 2, and explains in words when nothing finishes`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertForecastCardIsShown()
            // The fixtures finish 2 issues in each of two weeks of a four-week range: about 1 issue a week
            chooseForecastWindow("5/18/2026", "6/14/2026")
            chooseForecastMode("when")

            // About 130 weeks: past 2 years but inside 5, so dates with a caution and the chart stays
            enterForecastIssues("130")
            assertThat(forecastLevelsText()).contains("more than 2 years out").doesNotContain("not reached")
            assertThat(forecastNotice()).contains("rough guide")

            // Far more than 5 years of work: no chart, and a sentence saying so
            enterForecastIssues("100000")
            assertForecastChartHidden()
            assertThat(forecastLevelsText()).contains("not reached within 5 years")
            assertThat(forecastNotice()).contains("100000 work items would take more than 5 years")
        }

    }


    @Test
    fun `the forecast date is a Material date picker whose calendar sets the date and the forecast`() {

        `sign in and open the dashboard`()

        val pickedDate = nextMonday().plusDays(13)

        projectDashboardPage.apply {
            assertForecastCardIsShown()
            chooseForecastWindow("5/18/2026", "6/14/2026")

            pickForecastDateFromCalendar(pickedDate.toString())

            assertThat(forecastDateText()).isEqualTo("${pickedDate.monthValue}/${pickedDate.dayOfMonth}/${pickedDate.year}")
            assertThat(forecastLevels().keys).containsExactlyInAnyOrder(50, 70, 85, 95)
        }

    }


    @Test
    fun `the forecast card uses the last 12 complete weeks until a sample window is chosen, and the chosen window after`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertForecastCardIsShown()
            assertThat(forecastWindowNote()).isEqualTo("Using the last 12 complete weeks")

            chooseForecastWindow("5/18/2026", "6/14/2026")
            assertThat(forecastWindowNote()).isEqualTo("Using the date range 5/18/2026 \u2013 6/14/2026")

            // The window is the card's own: the dashboard's date range neither sets nor changes it
            chooseCycleTimeRange("6/1/2026", "6/9/2026")
            assertThat(forecastWindowNote()).isEqualTo("Using the date range 5/18/2026 \u2013 6/14/2026")

            resetForecastWindow()
            assertForecastWindowNote("Using the last 12 complete weeks")
        }

    }


    @Test
    fun `choosing the dashboard date range leaves the forecast card on its default window`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertForecastCardIsShown()
            chooseCycleTimeRange("5/18/2026", "6/14/2026")
            assertThat(forecastWindowNote()).isEqualTo("Using the last 12 complete weeks")
        }

    }


    @Test
    fun `the forecast card shows an empty state naming what to widen when the history is too thin`() {

        `sign in and open the dashboard`()

        val forecastStart = nextMonday()

        projectDashboardPage.apply {
            assertForecastCardIsShown()
            enterForecastDate(forecastStart.plusDays(13).toString())

            // 1 to 14 June is two weeks
            chooseForecastWindow("6/1/2026", "6/14/2026")
            assertForecastMessageContains("Only 2 weeks of history", "widen the date range")
            assertNoForecastResult()

            // Four weeks of April and May, in which the fixtures finish nothing
            chooseForecastWindow("4/6/2026", "5/3/2026")
            assertForecastMessageContains("No work items were done", "widen the date range", "work item types")
            assertNoForecastResult()

            // Widened to a range holding the fixtures' finishes, the forecast returns
            chooseForecastWindow("5/18/2026", "6/14/2026")
            assertThat(forecastLevels()).hasSize(4)
        }

    }


    @Test
    fun `the forecast card rejects a date before the forecast start with a message and no result`() {

        `sign in and open the dashboard`()

        val forecastStart = nextMonday()

        projectDashboardPage.apply {
            assertForecastCardIsShown()
            chooseForecastWindow("5/18/2026", "6/14/2026")

            enterForecastDate(forecastStart.plusDays(13).toString())
            assertThat(forecastLevels()).hasSize(4)

            // Yesterday has passed
            enterForecastDate(LocalDate.now().minusDays(1).toString())
            assertForecastMessageContains("has passed", "on or after the forecast start")
            assertNoForecastResult()

            // The day before the forecast starts is later than today, unless today is that Sunday: then it has passed too
            enterForecastDate(forecastStart.minusDays(1).toString())
            if (LocalDate.now() < forecastStart.minusDays(1)) {
                assertForecastMessageContains("The forecast starts", "choose a date on or after it")
            } else {
                assertForecastMessageContains("has passed")
            }
            assertNoForecastResult()
        }

    }


    @Test
    fun `the forecast card has its own issue type menu, defaulting to every type but Bug, and the choice changes the forecast`() {

        `sign in and open the dashboard`()

        // The week of 8 June finishes 2 issues that are not Bugs and 1 Bug; the week of 1 June finishes 2, no Bug. The Forecast window
        // needs 4 weeks, so the earlier weeks are zero and each trial resamples them: over 26 weeks the median is near 26 times the
        // mean weekly Throughput, which separates the cases below
        val forecastStart = nextMonday()
        val twentySixWeeksIn = forecastStart.plusDays(26 * 7 - 1).toString()

        projectDashboardPage.apply {
            assertForecastCardIsShown()
            chooseForecastWindow("5/18/2026", "6/14/2026")
            enterForecastDate(twentySixWeeksIn)

            // The default leaves Bug out: 1 a week on average, 26 in 26 weeks
            assertForecastIssueTypesSelected("Epic", "Story", "Task")
            assertForecastMedianBetween(22, 30)

            // Including Bug: 1.25 a week
            chooseForecastIssueTypes("Epic", "Story", "Task", "Bug")
            assertForecastMedianBetween(29, 36)

            // A different date range changes the result: the week of 8 June alone is 0.5 a week without Bug
            chooseForecastWindow("5/11/2026", "6/7/2026")
            assertForecastMedianBetween(10, 16)

            // Only Bug, over the range with the Bug: 0.25 a week
            chooseForecastWindow("5/18/2026", "6/14/2026")
            chooseForecastIssueTypes("Bug")
            assertForecastMedianBetween(4, 9)

            // The Throughput card's choice is its own, and so is the Forecast's
            assertThroughputIssueTypesSelected("Epic", "Story", "Task")
            chooseThroughputIssueTypes("Task")
            assertForecastIssueTypesSelected("Bug")
        }

    }


    @Test
    fun `the forecast card switches to when will N be done and shows week-ending dates`() {

        `sign in and open the dashboard`()

        // Two issues finished in each of the weeks of 1 and 8 June 2026 and none in the two weeks before, so a trial finishes 1 issue
        // a week on average: 5 issues take about 5 weeks, and more issues never come sooner
        val forecastStart = nextMonday()

        projectDashboardPage.apply {
            assertForecastCardIsShown()
            chooseForecastWindow("5/18/2026", "6/14/2026")

            chooseForecastMode("when")
            enterForecastIssues("5")
            assertForecastWhenMedianWeekBetween(forecastStart, 3, 8)
            assertThat(forecastLevelsText()).contains("50%").contains("95%")

            // Forty more issues take far longer
            enterForecastIssues("45")
            assertForecastWhenMedianWeekBetween(forecastStart, 35, 55)

            enterForecastIssues("0")
            assertThat(forecastMessage()).contains("1 or more")

            // Back to "how many by date", which keeps its own input
            chooseForecastMode("howMany")
            enterForecastDate(forecastStart.plusDays(13).toString())
            assertThat(forecastLevels().values).allMatch { it in 0..4 && it % 2 == 0 }
        }

    }


    @Test
    fun `correctness is plotted per week from non-bugs finished and bugs logged, with off-board issues counted`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCorrectnessChartIsShown()
            showAllWeeks()

            // Week of Mon 1 June: non-bugs finished EDG-2 (4 June) and EDG-7 (7 June); bugs logged EDG-3 and EDG-9, whatever their
            // state now. EDG-9 counts as a bug on 1 June, not on its finish dates. Open and unmapped non-bugs count nowhere
            // Week of Mon 8 June: EDG-8 (reopened, finished again 12 June, counted once) and the off-board Epic EDG-10 (11 June)
            assertCorrectnessWeekCount(2)
            assertThat(correctnessWeeks()).containsExactly(
                CorrectnessWeek("2026-06-01", 50, 2, 2),
                CorrectnessWeek("2026-06-08", 100, 2, 0)
            )
            assertThat(correctnessTableHeadings()).containsExactly("Week", "Correctness", "Non-bugs finished", "Bugs logged")
            assertThat(correctnessCardHasIssueTypeFilter()).isFalse()
        }

    }


    @Test
    fun `hovering a correctness point shows the week, the percentage and the counts, matching the table`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCorrectnessChartIsShown()
            showAllWeeks()

            val first = hoverCorrectnessWeek("2026-06-01")
            assertThat(first).contains("Week of Jun 1").contains("50%").contains("2 non-bugs finished").contains("2 bugs logged")

            val second = hoverCorrectnessWeek("2026-06-08")
            assertThat(second).contains("Week of Jun 8").contains("100%").contains("2 non-bugs finished").contains("0 bugs logged")
        }

    }


    @Test
    fun `the correctness tooltip stays open when the pointer moves from the point onto it`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCorrectnessChartIsShown()
            showAllWeeks()

            hoverCorrectnessWeek("2026-06-01")
            assertThat(moveOntoTooltipAndReadIt()).isNotNull().contains("Week of Jun 1")
        }

    }


    @Test
    fun `the tooltip icon opens the week's dialog listing the tickets counted, and Close dismisses it`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCorrectnessChartIsShown()
            showAllWeeks()

            openCorrectnessWeekByIcon("2026-06-01")

            assertThat(weekDialogTitle()).isEqualTo("Week of Jun 1, 2026 · 50%")
            val groups = weekDialogGroups()
            assertThat(groups.map { it.heading }).containsExactly("Non-bugs finished (2)", "Bugs logged (2)")
            assertThat(groups[0].rows.map { it.key }).containsExactly("EDG-2", "EDG-7")
            assertThat(groups[0].rows.map { it.date }).containsExactly("Jun 4, 2026", "Jun 7, 2026")
            assertThat(groups[0].rows[0].summary).isEqualTo("Skips in progress: To Do straight to Done")
            assertThat(groups[0].rows[0].href).endsWith("/browse/EDG-2")
            // Both bugs were logged at the same moment, so the key breaks the tie
            assertThat(groups[1].rows.map { it.key }).containsExactly("EDG-3", "EDG-9")
            assertThat(groups[1].rows.map { it.date }).containsExactly("Jun 1, 2026", "Jun 1, 2026")
            assertThat(weekDialogScrolls()).isTrue()

            closeWeekDialog()
        }

    }


    @Test
    fun `clicking a correctness point opens the same dialog, sorted by date counted then key`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCorrectnessChartIsShown()
            showAllWeeks()

            openCorrectnessWeekByClickingPoint("2026-06-08")

            assertThat(weekDialogTitle()).isEqualTo("Week of Jun 8, 2026 · 100%")
            val groups = weekDialogGroups()
            assertThat(groups.map { it.heading }).containsExactly("Non-bugs finished (2)", "Bugs logged (0)")
            // EDG-10 finished on 11 June and EDG-8 on 12 June, so EDG-10 comes first although its number sorts later
            assertThat(groups[0].rows.map { it.key }).containsExactly("EDG-10", "EDG-8")
            assertThat(groups[1].rows).isEmpty()

            closeWeekDialog()
        }

    }


    @Test
    fun `the week dialog sorts by the calendar day counted, then key, not by the time of day`() {

        val original = fakeJira.site
        // Same day, key order opposite to time order: EDG-13 is logged first, EDG-12 an hour later
        fakeJira.site = original.copy(issues = original.issues + listOf(
            FakeIssue(
                id = "20012", key = "EDG-12", summary = "Bug logged later the same day", issueType = "Bug", statusId = "20001",
                created = Instant.parse("2026-06-23T11:00:00Z"),
                transitions = listOf(FakeTransition(Instant.parse("2026-06-23T11:00:00Z"), null, "20001"))
            ),
            FakeIssue(
                id = "20013", key = "EDG-13", summary = "Bug logged earlier the same day", issueType = "Bug", statusId = "20001",
                created = Instant.parse("2026-06-23T10:00:00Z"),
                transitions = listOf(FakeTransition(Instant.parse("2026-06-23T10:00:00Z"), null, "20001"))
            )
        ))
        try {
            val sameDayProject = createProject("Same day")
            `sign in and open the dashboard`(openProject = sameDayProject, projectCount = 2)

            projectDashboardPage.apply {
                assertCorrectnessChartIsShown()
                showAllWeeks()

                openCorrectnessWeekByClickingPoint("2026-06-22")

                val bugs = weekDialogGroups().first { it.heading.startsWith("Bugs logged") }
                assertThat(bugs.rows.map { it.key }).containsExactly("EDG-12", "EDG-13")
                closeWeekDialog()
            }
        } finally {
            fakeJira.site = original
        }

    }


    @Test
    fun `a week with nothing counted is a gap, and a bug type in any letter case is a bug`() {

        val original = fakeJira.site
        fakeJira.site = original.copy(issues = original.issues + FakeIssue(
            id = "20011", key = "EDG-11", summary = "Shouty bug logged two weeks later", issueType = "BUG", statusId = "20001",
            created = Instant.parse("2026-06-22T09:00:00Z"),
            transitions = listOf(FakeTransition(Instant.parse("2026-06-22T09:00:00Z"), null, "20001"))
        ))
        try {
            val gapProject = createProject("Edge gap")
            `sign in and open the dashboard`(openProject = gapProject, projectCount = 2)

            projectDashboardPage.apply {
                assertCorrectnessChartIsShown()
                showAllWeeks()

                // Nothing counted in the week of 15 June: no row, so the line breaks rather than dropping to 0% or rising to 100%
                assertCorrectnessWeekCount(3)
                assertThat(correctnessWeeks().map { it.monday }).containsExactly("2026-06-01", "2026-06-08", "2026-06-22")
                assertThat(correctnessWeeks().last()).isEqualTo(CorrectnessWeek("2026-06-22", 0, 0, 1))
            }
        } finally {
            fakeJira.site = original
        }

    }


    @Test
    fun `the date range limits the correctness weeks, counting only what the range covers in an edge week`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCorrectnessChartIsShown()

            // 5 to 7 June: of the week of 1 June only EDG-7 (7 June) is covered. EDG-2 (4 June) and the two bugs, logged on
            // 1 June, are before the range; the week of 8 June is after it
            chooseCycleTimeRange("6/5/2026", "6/7/2026")
            assertCorrectnessWeekCount(1)
            assertThat(correctnessWeeks()).containsExactly(CorrectnessWeek("2026-06-01", 100, 1, 0))

            // Both ends inclusive in whole days: EDG-2 finished on the 4th, the last day; EDG-7 (7 June) is outside
            chooseCycleTimeRange("6/1/2026", "6/4/2026")
            assertThat(correctnessWeeks()).containsExactly(CorrectnessWeek("2026-06-01", 33, 1, 2))

            // The week of 8 June alone
            chooseCycleTimeRange("6/8/2026", "6/30/2026")
            assertThat(correctnessWeeks()).containsExactly(CorrectnessWeek("2026-06-08", 100, 2, 0))

            // The Cycle time chart follows the same range
            chooseCycleTimeRange("6/1/2026", "6/9/2026")
            assertCycleTimeKeys("EDG-2", "EDG-7", "EDG-9")
            assertThat(correctnessWeeks()).containsExactly(CorrectnessWeek("2026-06-01", 50, 2, 2))
        }

    }


    @Test
    fun `a quick option limits the correctness weeks, and a range holding nothing says so`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCorrectnessChartIsShown()

            // The fixtures are from June 2026, long before the last four weeks
            chooseCycleTimeQuickRange("4-weeks")
            assertCorrectnessWeekCount(0)
            assertCorrectnessEmptyMessage("No work items finished or bugs logged in this range.")

            chooseCycleTimeQuickRange("52-weeks")
            assertCorrectnessWeekCount(2)
            assertNoCorrectnessEmptyMessage()

            // Custom dates that hold nothing
            chooseCycleTimeRange("1/1/2026", "1/31/2026")
            assertCorrectnessEmptyMessage("No work items finished or bugs logged in this range.")
        }

    }


    @Test
    fun `throughput counts non-bugs per week by their latest finish, with zero weeks as real rows and the current week flagged`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertThroughputChartIsShown()
            showAllWeeks()

            assertThat(throughputTableHeadings()).containsExactly("Week", "Throughput", "In progress", "By work item type")
            val weeks = throughputWeeks().associateBy { it.monday }

            // Week of Mon 1 June: EDG-2 (4 June) and EDG-7 (7 June). EDG-1 was reopened, so it counts nowhere, and EDG-3 and
            // EDG-5 never finished. Week of Mon 8 June: EDG-8 (reopened, finished again 12 June, counted once) and the off-board
            // Epic EDG-10 (11 June). The Bug EDG-9 finished on 9 June but bugs are not counted
            assertThat(weeks["2026-06-01"]).isEqualTo(ThroughputWeek("2026-06-01", 2, false))
            assertThat(weeks["2026-06-08"]).isEqualTo(ThroughputWeek("2026-06-08", 2, false))
            // A quiet week is a row of zero, not a gap
            assertThat(weeks["2026-06-15"]).isEqualTo(ThroughputWeek("2026-06-15", 0, false))

            // Each column is stacked by issue type: two Tasks, then a Task and the Epic, and nothing in the quiet week
            val types = throughputWeekTypes()
            assertThat(types["2026-06-01"]).isEqualTo("Task 2")
            assertThat(types["2026-06-08"]).isEqualTo("Epic 1, Task 1")
            assertThat(types["2026-06-15"]).isEmpty()

            // Only the week containing today is in progress, and it is the last one
            val all = throughputWeeks()
            val thisMonday = java.time.LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)).toString()
            assertThat(all.last().monday).isEqualTo(thisMonday)
            assertThat(all.filter { it.inProgress }.map { it.monday }).containsExactly(thisMonday)
            assertThat(all.sumOf { it.count }).isEqualTo(4)
        }

    }


    @Test
    fun `throughput counts every type but Bug in any letter case`() {

        val original = fakeJira.site
        fun finished(n: Int, type: String, day: String) = FakeIssue(
            id = "2002$n", key = "EDG-2$n", summary = "$type finished", issueType = type, statusId = "20005",
            created = Instant.parse("2026-06-01T09:00:00Z"),
            transitions = listOf(
                FakeTransition(Instant.parse("2026-06-01T09:00:00Z"), null, "20001"),
                FakeTransition(Instant.parse("${day}T12:00:00Z"), "20001", "20005")
            )
        )
        fakeJira.site = original.copy(issues = original.issues + listOf(
            finished(1, "Story", "2026-06-23"), finished(2, "Task", "2026-06-24"),
            finished(3, "Epic", "2026-06-25"), finished(4, "BUG", "2026-06-24")
        ))
        try {
            val project = createProject("Edge several")
            `sign in and open the dashboard`(openProject = project, projectCount = 2)

            projectDashboardPage.apply {
                assertThroughputChartIsShown()
                showAllWeeks()
                assertThat(throughputWeeks().first { it.monday == "2026-06-22" }.count).isEqualTo(3)
            }
        } finally {
            fakeJira.site = original
        }

    }


    @Test
    fun `throughput starts without Bug, shows a badge only off the default and a summary, and the choice changes the counts without touching other cards`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertThroughputChartIsShown()
            showAllWeeks()

            // The default is every type but Bug. The summary flags a selection short of all types, but the Options badge only a
            // selection that differs from the default
            assertThroughputIssueTypesSelected("Epic", "Story", "Task")
            assertThat(throughputFilterSummary()).isEqualTo("Showing 3 of 4 work item types · Reset")
            assertThat(throughputOptionsHasBadge()).isFalse()
            assertThat(throughputWeeks().first { it.monday == "2026-06-08" }.count).isEqualTo(2)

            // Choosing all types brings the Bug in, and the flags go
            chooseThroughputIssueTypes("Epic", "Story", "Task", "Bug")
            assertThat(throughputWeeks().first { it.monday == "2026-06-08" }.count).isEqualTo(3)
            assertThat(throughputWeekTypes()["2026-06-08"]).isEqualTo("Bug 1, Epic 1, Task 1")
            assertThat(throughputFilterSummary()).isNull()
            assertThat(throughputOptionsHasBadge()).isFalse()

            // Only Bug: the week of 8 June holds just the Bug EDG-9
            chooseThroughputIssueTypes("Bug")
            assertThat(throughputWeeks().first { it.monday == "2026-06-01" }.count).isEqualTo(0)
            assertThat(throughputWeeks().first { it.monday == "2026-06-08" }.count).isEqualTo(1)
            assertThat(throughputFilterSummary()).isEqualTo("Showing 1 of 4 work item types · Reset")
            assertThat(throughputOptionsHasBadge()).isTrue()

            // The other cards were not touched
            assertCycleTimeIssueTypesSelected("Bug", "Epic", "Task")

            // Reset restores the default, with Bug off, not all types
            resetThroughputIssueTypes()
            assertThroughputIssueTypesSelected("Epic", "Story", "Task")
            assertThat(throughputFilterSummary()).isEqualTo("Showing 3 of 4 work item types · Reset")
            assertThat(throughputOptionsHasBadge()).isFalse()
        }

    }


    @Test
    fun `the throughput types survive a refresh and reset when another project is opened`() {

        createProject("Edge two")

        `sign in and open the dashboard`(projectCount = 2)

        projectDashboardPage.apply {
            assertThroughputChartIsShown()
            showAllWeeks()

            chooseThroughputIssueTypes("Task")
            assertThroughputIssueTypesSelected("Task")

            clickRefresh()
            assertThroughputChartIsShown()
            assertThroughputIssueTypesSelected("Task")

            switchToProject("Edge two")
            assertShowsProject("Edge two")
            assertThroughputIssueTypesSelected("Epic", "Story", "Task")
        }

    }


    @Test
    fun `the date range limits the throughput weeks and the dates counted`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertThroughputChartIsShown()

            // 1 to 9 June touches two weeks; only the first holds a completion in the range
            chooseCycleTimeRange("6/1/2026", "6/9/2026")
            assertThat(throughputWeeks()).containsExactly(ThroughputWeek("2026-06-01", 2, false), ThroughputWeek("2026-06-08", 0, false))

            // 3 to 5 June catches EDG-2 only
            chooseCycleTimeRange("6/3/2026", "6/5/2026")
            assertThat(throughputWeeks()).containsExactly(ThroughputWeek("2026-06-01", 1, false))

            chooseCycleTimeRange("6/8/2026", "6/14/2026")
            assertThat(throughputWeeks()).containsExactly(ThroughputWeek("2026-06-08", 2, false))
        }

    }


    @Test
    fun `hovering a throughput column shows the week and the count, and the tooltip stays open under the pointer`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertThroughputChartIsShown()
            showAllWeeks()

            assertThat(hoverThroughputWeek("2026-06-01")).contains("Week of Jun 1").contains("2 work items completed")
            assertThat(moveOntoTooltipAndReadIt()).isNotNull().contains("Week of Jun 1")
        }

    }


    @Test
    fun `the tooltip of the current week says week in progress`() {

        val original = fakeJira.site
        fakeJira.site = original.copy(issues = original.issues + FakeIssue(
            id = "20031", key = "EDG-31", summary = "Finished just now", issueType = "Story", statusId = "20005",
            created = Instant.parse("2026-06-01T09:00:00Z"),
            transitions = listOf(
                FakeTransition(Instant.parse("2026-06-01T09:00:00Z"), null, "20001"),
                FakeTransition(Instant.now().minusSeconds(60), "20001", "20005")
            )
        ))
        try {
            val project = createProject("Edge current")
            `sign in and open the dashboard`(openProject = project, projectCount = 2)

            projectDashboardPage.apply {
                assertThroughputChartIsShown()
                showAllWeeks()
                val thisMonday = java.time.LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)).toString()
                assertThat(hoverThroughputWeek(thisMonday)).containsIgnoringCase("week in progress").contains("1 work item completed")
            }
        } finally {
            fakeJira.site = original
        }

    }


    @Test
    fun `the throughput tooltip icon opens the week's dialog, with key, summary and Jira link, sorted by day then key`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertThroughputChartIsShown()
            showAllWeeks()

            openThroughputWeekByIcon("2026-06-01")

            assertThat(weekDialogTitle()).isEqualTo("Week of Jun 1, 2026 · 2 work items completed")
            val rows = weekDialogGroups().single().rows
            assertThat(rows.map { it.key }).containsExactly("EDG-2", "EDG-7")
            assertThat(rows.map { it.date }).containsExactly("Jun 4, 2026", "Jun 7, 2026")
            assertThat(rows[0].summary).isEqualTo("Skips in progress: To Do straight to Done")
            assertThat(rows[0].href).endsWith("/browse/EDG-2")

            closeWeekDialog()
        }

    }


    @Test
    fun `clicking a throughput column opens the dialog, listing only the selected types`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertThroughputChartIsShown()
            showAllWeeks()

            // EDG-10 finished on 11 June and EDG-8 on 12 June; the Bug EDG-9 (9 June) is off by default
            openThroughputWeekByClickingColumn("2026-06-08")
            assertThat(weekDialogTitle()).isEqualTo("Week of Jun 8, 2026 · 2 work items completed")
            assertThat(weekDialogGroups().single().rows.map { it.key }).containsExactly("EDG-10", "EDG-8")
            closeWeekDialog()

            chooseThroughputIssueTypes("Epic", "Story", "Task", "Bug")
            openThroughputWeekByClickingColumn("2026-06-08")
            assertThat(weekDialogTitle()).isEqualTo("Week of Jun 8, 2026 · 3 work items completed")
            assertThat(weekDialogGroups().single().rows.map { it.key }).containsExactly("EDG-9", "EDG-10", "EDG-8")
            closeWeekDialog()
        }

    }


    @Test
    fun `a throughput week of zero opens no dialog`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertThroughputChartIsShown()
            showAllWeeks()

            assertThat(throughputWeeks().first { it.monday == "2026-06-15" }.count).isEqualTo(0)
            clickThroughputWeek("2026-06-15")
            assertNoWeekDialog()
        }

    }


    @Test
    fun `a range with no completions says so`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertThroughputChartIsShown()

            // The fixtures are from June 2026, long before the last four weeks
            chooseCycleTimeQuickRange("4-weeks")
            assertThroughputEmptyMessage("No work items completed in this date range")

            chooseCycleTimeQuickRange("52-weeks")
            assertNoThroughputEmptyMessage()

            chooseCycleTimeRange("1/1/2026", "1/31/2026")
            assertThroughputEmptyMessage("No work items completed in this date range")
        }

    }


    @Test
    fun `the header and the range dialog say Date range`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertThat(dateRangeHeaderTitle()).isEqualTo("Date range")
            assertThat(dateRangeDialogTitle()).isEqualTo("Date range")
        }

    }


    @Test
    fun `the correctness card survives a refresh and works in another project`() {

        createProject("Edge two")

        `sign in and open the dashboard`(projectCount = 2)

        projectDashboardPage.apply {
            assertCorrectnessChartIsShown()
            showAllWeeks()
            assertCorrectnessWeekCount(2)

            clickRefresh()
            assertCorrectnessWeekCount(2)

            switchToProject("Edge two")
            assertShowsProject("Edge two")
            assertCorrectnessChartIsShown()
            showAllWeeks()
            assertCorrectnessWeekCount(2)
        }

    }


    @Test
    fun `hovering a point shows the issue, its summary and days, and clicking opens it in Jira`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertChartIsShown()

            val tooltip = tooltipFor("EDG-1")
            assertThat(tooltip).contains("EDG-1").contains("Reopened").containsPattern("\\d+ days? in column")

            val tab = clickPointAndGetNewTab("EDG-1")
            assertThat(tab.url()).endsWith("/browse/EDG-1")
        }

    }


    @Test
    fun `reopening a project reuses the loaded data, and the issue type filter works in the browser and resets per project`() {

        createProject("Edge two")
        val before = searches()

        `sign in and open the dashboard`(projectCount = 2)

        projectDashboardPage.apply {
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            assertThat(searches() - before).isEqualTo(1)

            // The filter changes the points without a Jira call
            chooseIssueTypes("Bug")
            assertPlottedKeys("EDG-3")
            assertThat(searches() - before).isEqualTo(1)

            // Another project fetches once; its filter starts with every type
            switchToProject("Edge two")
            assertShowsProject("Edge two")
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            assertThat(searches() - before).isEqualTo(2)

            // Back to the first project: no new Jira call
            switchToProject("Edge one")
            assertShowsProject("Edge one")
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            assertThat(searches() - before).isEqualTo(2)
        }

    }


    @Test
    fun `refresh pulls again, and a failed refresh keeps the old data under a banner`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            // Counted only once the first pull has been made, or its search could land after the snapshot
            val before = searches()

            clickRefresh()
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            org.awaitility.Awaitility.await().until { searches() - before == 1 }

            // Jira rejects amy's credentials during the next refresh: the old chart stays, with the clear message
            fakeJira.script("/rest/agile/1.0/board/2/configuration", ScriptedResponse(401, body = "{}"))
            clickRefresh()
            assertRefreshBanner("can't sign in to Jira")
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")

            // The next refresh works and the banner goes
            clickRefresh()
            assertNoRefreshBanner()
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
        }

    }


    @Test
    fun `a failed first load shows the error and a retry that works`() {

        fakeJira.script("/rest/agile/1.0/board/2/configuration", ScriptedResponse(401, body = "{}"))

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertLoadErrorShown("can't sign in to Jira")
            clickRetry()
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
        }

    }


    @Test
    fun `the cycle time chart plots every finished issue from its first entry into a Started column or Done`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCycleTimeChartIsShown()
            showAllFinished()

            // Finished: plain (EDG-7), reopened and finished again (EDG-8), a finished Epic the board filter hides (EDG-10), and
            // the two that went straight to Done (EDG-2, EDG-9), whose clock starts when they first enter Done. Open issues are not plotted
            assertCycleTimeKeys("EDG-2", "EDG-7", "EDG-8", "EDG-9", "EDG-10")

            // First entry into a Started column (or Done) to the latest entry into Done
            assertThat(cycleDaysOf("EDG-7")).isEqualTo(5.0)
            assertThat(cycleDaysOf("EDG-8")).isEqualTo(10.0)
            assertThat(cycleDaysOf("EDG-10")).isEqualTo(8.0)
            assertThat(cycleDaysOf("EDG-2")).isEqualTo(0.0)
            assertThat(cycleDaysOf("EDG-9")).isEqualTo(6.0)
            assertThat(finishedAtOf("EDG-8")).isEqualTo("2026-06-12T09:00:00.000Z")

            // Five points are enough for percentile lines; P85 and P95 fall on the same point (10 days), so they share a line
            assertThat(percentileLinesDrawn()).isEqualTo(3)
        }

    }


    @Test
    fun `with five or more finished issues the cycle time chart draws labelled percentile lines`() {

        fakeJira.site = FakeJiraSites.la()
        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val created = send(
            "POST", "/api/amy/projects", session,
            """{"name":"LA flow","jiraFilterId":"10003","boardId":1,"triageColumn":"Triage","backlogColumns":["Feature Backlog","Tech Backlog"],"doneColumn":"Done"}"""
        )
        assertThat(created.response.status).isEqualTo(201)
        val laProject = mapper.readTree(created.response.contentAsString).path("id").asString()

        try {
            `sign in and open the dashboard`(projectCount = 2, openProject = laProject)

            projectDashboardPage.apply {
                assertCycleTimeChartIsShown()
                showAllFinished()
                assertThat(cycleTimeKeys()).hasSize(16)

                // Nearest rank over the 16 plotted cycle times, sorted: P50 is the 8th, P70 the 12th, P85 the 14th, P95 the 16th
                assertThat(percentileValues())
                    .containsExactlyInAnyOrderEntriesOf(mapOf(50 to 19.4, 70 to 24.2, 85 to 29.5, 95 to 32.0))

                assertThat(percentileLinesDrawn()).isEqualTo(4)

                // The lines follow the filters: Bugs alone are four finished issues, too few for lines
                chooseCycleTimeIssueTypes("Bug")
                assertCycleTimeKeys("LA-45", "LA-49", "LA-61", "LA-65")
                assertNoPercentiles()
                assertPercentilesNoteShown(4)
                chooseCycleTimeIssueTypes("Bug", "Epic", "Story", "Task", "Tech Debt")

                // The latest and the earliest finishers are both on the axis (the table lists points the chart could clip)
                assertThat(tooltipFor("LA-77", "cycle-time-chart")).contains("LA-77")
                assertThat(tooltipFor("LA-4", "cycle-time-chart")).contains("LA-4")
            }
        } finally {
            fakeJira.site = FakeJiraSites.edgeCases()
        }

    }


    @Test
    fun `hovering a cycle time point shows the issue, summary, days and finishing date, and clicking opens it in Jira`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCycleTimeChartIsShown()
            showAllFinished()
            // Three points draw no percentile lines, whose labels would sit over EDG-8's marker and take the click
            chooseCycleTimeIssueTypes("Task")

            val tooltip = tooltipFor("EDG-8", "cycle-time-chart")
            assertThat(tooltip).contains("EDG-8").contains("reopened and finished again").contains("Days")
                .contains("10").contains("Finished")

            val tab = clickPointAndGetNewTab("EDG-8", "cycle-time-chart")
            assertThat(tab.url()).endsWith("/browse/EDG-8")
        }

    }


    @Test
    fun `a project with no finished issues shows an empty cycle time chart and an explanation`() {

        val onlyOpen = createProject("Only open", jql = "issuetype = Story")

        `sign in and open the dashboard`(projectCount = 2, openProject = onlyOpen)

        projectDashboardPage.apply {
            assertCycleTimeEmptyStateShown()
            assertCycleTimeKeys()
        }

    }


    @Test
    fun `refreshing updates both charts from one fetch`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            showAllFinished()
            assertCycleTimeKeys("EDG-2", "EDG-7", "EDG-8", "EDG-9", "EDG-10")
            // The first load makes more than one Jira search, so count from once the charts are up and it has settled
            Thread.sleep(1000)
            val before = searches()

            clickRefresh()
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            assertCycleTimeKeys("EDG-2", "EDG-7", "EDG-8", "EDG-9", "EDG-10")

            // The refresh's search arrives asynchronously: wait for it, then check nothing more follows
            val deadline = System.currentTimeMillis() + 5000
            while (searches() == before && System.currentTimeMillis() < deadline) Thread.sleep(50)
            Thread.sleep(1000)
            assertThat(searches() - before).isEqualTo(1)
        }

    }


    @Test
    fun `the cycle time card filters by issue type and by completion date in the browser, without a Jira call`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCycleTimeChartIsShown()
        }
        // Counted only once the first pull has been made, or its search could land after the snapshot
        val before = searches()

        projectDashboardPage.apply {
            showAllFinished()
            assertCycleTimeKeys("EDG-2", "EDG-7", "EDG-8", "EDG-9", "EDG-10")

            // Only the types among the finished issues are offered, all selected to begin with
            assertCycleTimeIssueTypesSelected("Bug", "Epic", "Task")

            chooseCycleTimeIssueTypes("Task")
            assertCycleTimeKeys("EDG-2", "EDG-7", "EDG-8")

            // The ageing card has its own filter, which this did not touch
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")

            // EDG-2 finished on 4 June and EDG-7 on 7 June; the others on the 11th and 12th (the Bug EDG-9 is not chosen)
            chooseCycleTimeIssueTypes("Task", "Epic")
            chooseCycleTimeRange("6/1/2026", "6/9/2026")
            assertCycleTimeKeys("EDG-2", "EDG-7")

            // Whole days: a range ending on the day an issue finished still holds it
            chooseCycleTimeRange("6/1/2026", "6/13/2026")
            assertCycleTimeKeys("EDG-2", "EDG-7", "EDG-8", "EDG-10")

            // A range holding no finished issue is an empty chart with an explanation, not a fault
            chooseCycleTimeRange("1/1/2026", "1/31/2026")
            assertCycleTimeEmptyStateShown()
        }

        assertThat(searches()).isEqualTo(before)

    }


    @Test
    fun `an incomplete range cannot be applied, and cancelling leaves the chart as it was`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCycleTimeChartIsShown()

            chooseCycleTimeRange("6/1/2026", "6/9/2026")
            assertCycleTimeKeys("EDG-2", "EDG-7", "EDG-9")

            // Only one end left: Apply is off, and cancelling changes nothing
            clearCycleTimeRangeEndInDialog("to")
            assertDateRangeApplyDisabled()
            cancelDateRangeDialog()
            assertCycleTimeKeys("EDG-2", "EDG-7", "EDG-9")
            assertThat(cycleTimeRangeFrom()).isEqualTo("6/1/2026")
            assertThat(cycleTimeRangeTo()).isEqualTo("6/9/2026")
        }

    }


    @Test
    fun `the date range dialog offers the quick weeks options and custom dates, not Last 90 days`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            assertCycleTimeChartIsShown()
            assertThat(dateRangeOptionKeys()).containsExactly("4-weeks", "12-weeks", "26-weeks", "52-weeks", "custom")
        }

    }


    @Test
    fun `the cycle time filters survive a refresh and reset when another project is opened`() {

        createProject("Edge two")

        `sign in and open the dashboard`(projectCount = 2)

        projectDashboardPage.apply {
            assertCycleTimeChartIsShown()
            val defaultFrom = cycleTimeRangeFrom()

            showAllFinished()
            chooseCycleTimeIssueTypes("Task")
            assertCycleTimeKeys("EDG-2", "EDG-7", "EDG-8")

            clickRefresh()
            assertCycleTimeKeys("EDG-2", "EDG-7", "EDG-8")
            assertCycleTimeIssueTypesSelected("Task")
            assertThat(cycleTimeRangeFrom()).isEqualTo("1/1/2020")

            switchToProject("Edge two")
            assertShowsProject("Edge two")
            assertCycleTimeIssueTypesSelected("Bug", "Epic", "Task")
            assertThat(cycleTimeRangeFrom()).isEqualTo(defaultFrom)
        }

    }


    @Test
    fun `the cycle time chart starts on the last 90 days, and the range can be widened`() {

        fakeJira.site = FakeJiraSites.large(400, now = Instant.now())
        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        val created = send(
            "POST", "/api/amy/projects", session,
            """{"name":"Recent flow","jiraFilterId":"10003","boardId":1,"triageColumn":"Triage","backlogColumns":["Feature Backlog","Tech Backlog"],"doneColumn":"Done"}"""
        )
        assertThat(created.response.status).isEqualTo(201)
        val recent = mapper.readTree(created.response.contentAsString).path("id").asString()

        try {
            `sign in and open the dashboard`(projectCount = 2, openProject = recent)

            projectDashboardPage.apply {
                assertCycleTimeChartIsShown()

                // By default only what finished in the last 90 days (a day's slack for the browser's time zone)
                val cutoff = Instant.now().minus(Duration.ofDays(91))
                val byDefault = finishedAtByKey()
                assertThat(byDefault).isNotEmpty()
                assertThat(byDefault.values).allSatisfy { assertThat(Instant.parse(it)).isAfter(cutoff) }

                // Wider: the older finishers come in
                chooseCycleTimeRange("1/1/2020", "12/31/2035")
                val widened = finishedAtByKey()
                assertThat(widened.size).isGreaterThan(byDefault.size)
                assertThat(widened.keys).containsAll(byDefault.keys)
            }
        } finally {
            fakeJira.site = FakeJiraSites.edgeCases()
        }

    }


    @Test
    fun `a card takes half the dashboard width on a large viewport and the full width on a small one`() {

        `sign in and open the dashboard`()
        projectDashboardPage.assertChartIsShown()

        val card = page.locator("[data-testid=ageing-card]")
        val cards = page.locator(".cards")

        page.setViewportSize(1600, 900)
        page.waitForTimeout(300.0)
        val largeCard = card.boundingBox().width
        val largeRow = cards.boundingBox().width
        assertThat(largeCard).isBetween(largeRow * 0.4, largeRow * 0.55)

        page.setViewportSize(900, 900)
        page.waitForTimeout(300.0)
        assertThat(card.boundingBox().width).isGreaterThan(cards.boundingBox().width * 0.95)

    }


    @Test
    fun `a user without access sees the no access page and no data`() {

        if (userRepo.findOneOrNullByEmailAddress(EmailAddress("dash-viewer@amy.test")) == null) {
            userRepo.insert(
                UserEntity.newInstance(
                    authorities = listOf(Authority("AMY_PROJECT_VIEW")),
                    emailAddress = EmailAddress("dash-viewer@amy.test"),
                    encryptedPassword = passwordEncoder.encode("a-viewer-password-123"),
                    name = "Dashboard viewer",
                    state = UserState.ACTIVE
                )
            )
        }

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        loginPage.submitForm("dash-viewer@amy.test", "a-viewer-password-123")
        page.waitForURL("**/projects")

        page.navigate(urlHelper.url("/projects/$projectId"))
        projectDashboardPage.assertNoAccess()

    }


    private fun `sign in and open the dashboard`(projectCount: Int = 1, openProject: String = projectId) {

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()

        // Signing in lands on Projects, which goes straight to a lone project; with several, open this one
        if (projectCount == 1) {
            page.waitForURL("**/projects/$openProject")
        } else {
            page.waitForURL("**/projects")
            page.navigate(urlHelper.url("/projects/$openProject"))
        }
        projectDashboardPage.assertOnPage()

    }


    private fun createProject(name: String, jql: String? = null, waitingColumns: List<String> = emptyList()): String {

        val session = signedIn(ADMIN_EMAIL, ADMIN_PASSWORD)
        // A project's scope is its Jira filter: these projects cover the edge-case site's EDG Jira project
        val filterId = if (jql != null) "30002" else "30001"
        val result = send(
            "POST", "/api/amy/projects", session,
            """{"name":"$name","jiraFilterId":"$filterId","boardId":2,"triageColumn":"Triage","backlogColumns":["To Do"],"doneColumn":"Done","waitingColumns":${waitingColumns.joinToString(",", "[", "]") { "\"$it\"" }}}"""
        )
        assertThat(result.response.status).isEqualTo(201)

        return mapper.readTree(result.response.contentAsString).path("id").asString()

    }


    /** The fixtures' dates are fixed, so the tests choose a range that holds them rather than rely on today's date. */
    private fun showAllWeeks() {

        // The fixtures are from June 2026; the 52-week quick option holds them until June 2027
        projectDashboardPage.chooseCycleTimeQuickRange("52-weeks")

    }


    private fun showAllFinished() {

        projectDashboardPage.chooseCycleTimeRange("1/1/2020", "12/31/2035")

    }


    /** The Forecast start: the Monday after today. */
    private fun nextMonday(): LocalDate = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY))


    private fun daysSince(timestamp: String): Double {

        return Duration.between(Instant.parse(timestamp), Instant.now()).toMillis() / 86_400_000.0

    }


}
