package org.maiaframework.amy.testing.pages

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Mouse
import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import org.maiaframework.webtesting.AbstractPage
import org.maiaframework.webtesting.PageExtensions.inputForField
import org.maiaframework.webtesting.UrlHelper
import java.time.LocalDate


/** Waits for a select's closing panel to be removed, or the next click lands on a moving overlay. */
private fun Page.assertSelectPanelClosed() {

    assertThat(locator(".mat-mdc-select-panel")).hasCount(0)

}


class ProjectCreatePage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/projects/new",
    "project_create"
) {


    fun fillName(name: String) {

        this.page.inputForField("name").fill(name)

    }


    fun chooseBoard(name: String) {

        pick("boardId", name)

    }


    fun chooseDoneColumn(name: String) {

        pick("doneColumn", name)

    }


    fun chooseTriageColumn(name: String) {

        pick("triageColumn", name)

    }


    /** Opens the Backlog select (it takes several choices), ticks each named column and closes it. */
    fun chooseBacklogColumns(vararg names: String) {

        this.page.locator("mat-select#backlogColumns").click()
        names.forEach { this.page.getByRole(AriaRole.OPTION, Page.GetByRoleOptions().setName(it).setExact(true)).click() }
        this.page.keyboard().press("Escape")
        this.page.assertSelectPanelClosed()

    }


    fun assertNoRoleChosen() {

        listOf("triageColumn", "backlogColumns", "doneColumn").forEach {
            assertThat(this.page.locator("mat-select#$it .mat-mdc-select-value-text")).hasCount(0)
        }

    }


    /** The select's panel offers exactly the columns named, in board order. */
    fun assertOffered(field: String, vararg names: String) {

        this.page.locator("mat-select#$field").click()
        val options = this.page.getByRole(AriaRole.OPTION)
        assertThat(options).hasText(names)
        this.page.keyboard().press("Escape")
        this.page.assertSelectPanelClosed()

    }


    fun assertRolesViolation(text: String) {

        assertThat(this.page.getByTestId("roles-violation")).hasText(text)

    }


    fun assertNoRolesViolation() {

        assertThat(this.page.getByTestId("roles-violation")).hasCount(0)

    }


    fun assertSaveEnabled(enabled: Boolean) {

        val save = this.page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Save").setExact(true))
        if (enabled) assertThat(save).isEnabled() else assertThat(save).isDisabled()

    }


    fun searchJiraFilters(text: String) {

        this.page.locator("input#jiraFilter").fill(text)

    }


    fun assertJiraFiltersError(text: String) {

        assertThat(this.page.getByTestId("jira-filters-error")).containsText(text)

    }


    fun assertJiraFilterOptions(vararg texts: String) {

        val options = this.page.getByTestId("jira-filter-option")
        assertThat(options).hasCount(texts.size)
        texts.forEachIndexed { index, text -> assertThat(options.nth(index)).containsText(text) }

    }


    fun chooseJiraFilter(name: String) {

        this.page.getByTestId("jira-filter-option").filter(com.microsoft.playwright.Locator.FilterOptions().setHasText(name)).click()

    }


    fun assertJiraFilterJql(jql: String) {

        assertThat(this.page.getByTestId("jira-filter-jql")).hasText(jql)

    }


    fun assertIssuesInScope(count: Int) {

        assertThat(this.page.getByTestId("issues-in-scope")).hasText(count.toString())

    }


    fun assertCurrentUserWarningShown(shown: Boolean) {

        assertThat(this.page.getByTestId("current-user-warning")).hasCount(if (shown) 1 else 0)

    }


    fun assertCreateErrorContains(text: String) {

        assertThat(this.page.getByTestId("create-error")).containsText(text)

    }


    fun assertNoJqlTextBox() {

        assertThat(this.page.locator("textarea#jql")).hasCount(0)

    }


    fun assertIssuesOnBoardAtMost(max: Int) {

        val shown = this.page.getByTestId("issues-on-board")
        shown.waitFor()
        org.assertj.core.api.Assertions.assertThat(shown.innerText().trim().toInt()).isBetween(1, max)

    }


    fun assertSectionDisabled(field: String) {

        assertThat(this.page.locator("mat-select#$field")).hasAttribute("aria-disabled", "true")

    }


    fun clickSave() {

        this.page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Save").setExact(true)).click()

    }


    private fun pick(field: String, optionText: String) {

        this.page.locator("mat-select#$field").click()
        this.page.getByRole(AriaRole.OPTION, Page.GetByRoleOptions().setName(optionText).setExact(true)).click()
        this.page.assertSelectPanelClosed()

    }


}


class ProjectDashboardPage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/projects",
    "project_dashboard"
) {


    private val popups = java.util.concurrent.CopyOnWriteArrayList<Page>()


    init {
        page.onPopup { popups.add(it) }
    }


    fun assertShowsProject(name: String) {

        // The project's name is shown by the Project selector in the site header, not by a title on the dashboard
        assertThat(this.page.getByTestId("project-selector-label")).hasText(name)

    }


    fun assertNoChartIsShown() {

        assertThat(this.page.getByTestId("ageing-chart")).hasCount(0)

    }


    fun assertChartIsShown() {

        assertThat(this.page.locator("[data-testid='ageing-chart'] canvas").first()).isVisible()

    }


    private fun rows() = this.page.locator("[data-testid='ageing-points'] tbody tr")


    /** The plotted issue keys, in the order the card lists them. */
    fun plottedKeys(): List<String> {

        this.page.getByTestId("ageing-card").waitFor()
        return rows().all().map { it.getAttribute("data-key") }

    }


    fun assertPlottedKeys(vararg keys: String) {

        assertThat(rows()).hasCount(keys.size)
        org.assertj.core.api.Assertions.assertThat(plottedKeys()).containsExactlyInAnyOrder(*keys)

    }


    fun columnOf(key: String): String = rowFor(key).getAttribute("data-column")


    fun daysOf(key: String): Double = rowFor(key).getAttribute("data-days").toDouble()


    /** The level (healthy, Warning, Overdue or Critical) the Ageing chart gives the issue's marker, as the hidden table says it. */
    fun levelOf(key: String): String = rowFor(key).getAttribute("data-level")


    /** Waits until the issue's row has the level, so a recolour that follows a save is not read before it lands. */
    fun assertLevelOf(key: String, level: String) {

        assertThat(rowFor(key)).hasAttribute("data-level", level)

    }


    /** The text of the level cell of the issue's row. */
    fun levelCellOf(key: String): String = rowFor(key).locator("td").nth(3).textContent().trim()


    /** The column headings of the hidden table. */
    fun ageingTableHeadings(): List<String> =
        this.page.locator("[data-testid='ageing-points'] thead th").allTextContents().map { it.trim() }


    private fun rowFor(key: String) = this.page.locator("[data-testid='ageing-points'] tbody tr[data-key='$key']")


    // ---- the correctness card ------------------------------------------------------------------------------------


    /** The dashboard's cards in the order they are shown, by test id (for example "ageing-card"). */
    fun cardIdsInOrder(): List<String> {

        this.page.getByTestId("ageing-card").waitFor()
        this.page.getByTestId("cycle-time-card").waitFor()
        return this.page.locator("[data-testid$='-card']").all().map { it.getAttribute("data-testid") }

    }


    fun assertCorrectnessChartIsShown() {

        assertThat(this.page.locator("[data-testid='correctness-chart'] canvas").first()).isVisible()

    }


    /** One plotted week of the Correctness chart as its hidden table holds it. */
    data class CorrectnessWeek(val monday: String, val percent: Int, val nonBugsFinished: Int, val bugsLogged: Int)


    private fun correctnessRows() = this.page.locator("[data-testid='correctness-weeks'] tbody tr")


    fun correctnessWeeks(): List<CorrectnessWeek> {

        this.page.getByTestId("correctness-card").waitFor()
        return correctnessRows().all().map {
            CorrectnessWeek(
                it.getAttribute("data-week"), it.getAttribute("data-percent").toInt(),
                it.getAttribute("data-non-bugs").toInt(), it.getAttribute("data-bugs").toInt()
            )
        }

    }


    fun assertCorrectnessWeekCount(count: Int) {

        assertThat(correctnessRows()).hasCount(count)

    }


    fun correctnessTableHeadings(): List<String> =
        this.page.locator("[data-testid='correctness-weeks'] thead th").allTextContents().map { it.trim() }


    fun assertCorrectnessEmptyMessage(text: String) {

        assertThat(this.page.getByTestId("correctness-empty")).hasText(text)

    }


    fun assertNoCorrectnessEmptyMessage() {

        assertThat(this.page.getByTestId("correctness-empty")).hasCount(0)

    }


    fun correctnessCardHasIssueTypeFilter(): Boolean = this.page.getByTestId("correctness-card").locator("app-issue-type-menu").count() > 0


    /** Opens the help dialog of the chart card whose test id prefix is [prefix] (for example "throughput"), returns its text and closes it. */
    fun chartHelpText(prefix: String): String {

        this.page.getByTestId("$prefix-help").click()
        val dialog = this.page.getByTestId("chart-help-dialog")
        dialog.waitFor()
        // The dialog element is attached before its content is rendered; read the text only once the purpose and the calculation are in
        assertThat(this.page.getByTestId("chart-help-purpose")).not().isEmpty()
        assertThat(this.page.getByTestId("chart-help-calculation").locator("li").first()).not().isEmpty()
        val text = dialog.innerText()
        this.page.getByTestId("chart-help-close").click()
        dialog.waitFor(
            com.microsoft.playwright.Locator.WaitForOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.DETACHED)
        )
        return text

    }


    /** Ticks "Release dates" in the options menu of the card whose test id prefix is [card] (for example "throughput"), or clears it. */
    fun chooseReleaseDates(card: String, shown: Boolean) {

        this.page.getByTestId("$card-options").click()
        val item = this.page.getByTestId("$card-releases")
        if ((item.getAttribute("aria-checked") == "true") != shown) {
            item.click()
        }
        this.page.keyboard().press("Escape")
        waitForMenusClosed()

    }


    /** Opens the card's Date markers submenu and leaves exactly the markers labelled [labels] ticked. */
    fun chooseDateMarkers(card: String, vararg labels: String) {

        this.page.getByTestId("$card-options").click()
        this.page.getByTestId("$card-date-markers").click()
        val items = this.page.getByTestId("$card-marker")
        items.first().waitFor()
        items.all().forEach { item ->
            val wanted = item.getAttribute("data-marker") in labels
            if ((item.getAttribute("aria-checked") == "true") != wanted) item.click()
        }
        this.page.keyboard().press("Escape")
        this.page.keyboard().press("Escape")
        waitForMenusClosed()

    }


    /** The labels of the markers ticked in the card's Date markers submenu. */
    fun tickedDateMarkers(card: String): List<String?> {

        this.page.getByTestId("$card-options").click()
        this.page.getByTestId("$card-date-markers").click()
        val items = this.page.getByTestId("$card-marker")
        items.first().waitFor()
        val labels = items.all().filter { it.getAttribute("aria-checked") == "true" }.map { it.getAttribute("data-marker") }
        this.page.keyboard().press("Escape")
        this.page.keyboard().press("Escape")
        waitForMenusClosed()
        return labels

    }


    /** The labels of the markers the card's Date markers submenu offers, ticked or not. */
    fun offeredDateMarkers(card: String): List<String> {

        this.page.getByTestId("$card-options").click()
        this.page.getByTestId("$card-date-markers").click()
        val labels = this.page.getByTestId("$card-marker").all().map { it.getAttribute("data-marker") }
        this.page.keyboard().press("Escape")
        this.page.keyboard().press("Escape")
        waitForMenusClosed()
        return labels

    }


    /** Waits for the defined markers shown on the card's chart to be exactly [expected], as "label yyyy-MM-dd" in date order. */
    fun assertMarkedMarkers(card: String, vararg expected: String) {

        val items = this.page.getByTestId("$card-marked-markers").locator("li")
        if (expected.isEmpty()) assertThat(items).hasCount(0) else assertThat(items).hasText(expected)

    }


    /** Waits for the releases marked on the card's chart to be exactly [expected], as "name yyyy-MM-dd" in date order. */
    fun assertMarkedReleases(card: String, vararg expected: String) {

        val items = this.page.getByTestId("$card-marked-releases").locator("li")
        if (expected.isEmpty()) assertThat(items).hasCount(0) else assertThat(items).hasText(expected)

    }


    // ---- the forecast card ---------------------------------------------------------------------------------------


    fun assertForecastCardIsShown() {

        assertThat(this.page.getByTestId("forecast-card")).isVisible()

    }


    /** Types [isoDate] (yyyy-MM-dd) into the "How many by date" date field, as the browser's en-US locale reads it, for example "12/14/2026". */
    fun enterForecastDate(isoDate: String) {

        val date = java.time.LocalDate.parse(isoDate)
        val input = this.page.getByTestId("forecast-date")
        input.fill("${date.monthValue}/${date.dayOfMonth}/${date.year}")
        // The date is committed when the field loses focus
        input.press("Tab")

    }


    /** Opens the Forecast's calendar from its toggle, shows the month of the date chosen so far, and picks [isoDate]. */
    fun pickForecastDateFromCalendar(isoDate: String) {

        val date = java.time.LocalDate.parse(isoDate)

        this.page.getByTestId("forecast-date-toggle").locator("button").click()
        assertThat(this.page.locator("mat-calendar")).isVisible()
        // The day cells appear a moment after the calendar does
        this.page.locator("mat-calendar button.mat-calendar-body-cell").first().waitFor()

        // Move to the month of the date, then pick its day; the cells are named like "Dec 14, 2026"
        val cell = this.page.getByLabel("${date.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.US)} ${date.dayOfMonth}, ${date.year}")
        var months = 0
        while (cell.count() == 0 && months++ < 24) {
            this.page.locator("mat-calendar button.mat-calendar-next-button").click()
        }
        check(cell.count() > 0) {
            "No calendar cell named for $date; the calendar shows: " +
                this.page.locator("mat-calendar button.mat-calendar-body-cell").all().take(3).map { it.getAttribute("aria-label") }
        }
        cell.click()

    }


    /** The text of the Forecast's date field, as the browser shows it. */
    fun forecastDateText(): String = this.page.getByTestId("forecast-date").inputValue()


    /** Waits for the Forecast's chart and its Confidence level values, then returns the values' elements. */
    private fun forecastLevelItems(): List<Locator> {

        assertThat(this.page.locator("[data-testid='forecast-chart'] canvas").first()).isVisible()
        this.page.locator("[data-testid='forecast-levels'] [data-level]").first().waitFor()
        return this.page.locator("[data-testid='forecast-levels'] [data-level]").all()

    }


    /** The element of the Forecast's 50 percent level, once it is shown. */
    private fun forecastMedian(): Locator {

        val median = this.page.locator("[data-testid='forecast-levels'] [data-level='50']")
        median.waitFor()
        return median

    }


    /** Waits for the Forecast's chart, then returns its values by Confidence level, read from the text beside it. */
    fun forecastLevels(): Map<Int, Int> =
        forecastLevelItems().associate { it.getAttribute("data-level").toInt() to it.getAttribute("data-value").toInt() }


    /** The visible text of the Forecast's Confidence level values, for example "50% 4 issues". */
    fun forecastLevelsText(): String = this.page.getByTestId("forecast-levels").innerText()


    /** Switches the Forecast card to "When will N be done" (`when`) or "How many by date" (`howMany`). */
    fun chooseForecastMode(mode: String) {

        this.page.getByTestId("forecast-mode-$mode").click()

    }


    fun chooseForecastIssueTypes(vararg types: String) = chooseTypesIn("forecast", *types)


    /** Opens the Forecast options menu's Issue types submenu and asserts that exactly the given types are checked. */
    fun assertForecastIssueTypesSelected(vararg types: String) = assertTypesSelectedIn("forecast", *types)


    /** Types [issues] into the "When will N be done" input. */
    fun enterForecastIssues(issues: String) {

        this.page.getByTestId("forecast-issues").fill(issues)

    }


    /** The sentence the Forecast shows with its levels when the result needs explaining, or null when there is none. */
    fun forecastNotice(): String? {

        val notice = this.page.getByTestId("forecast-notice")
        return if (notice.count() == 0) null else notice.innerText().trim()

    }


    /** Waits for the Forecast's Confidence levels, then asserts that its chart is not shown. */
    fun assertForecastChartHidden() {

        this.page.locator("[data-testid='forecast-levels'] [data-level]").first().waitFor()
        assertThat(this.page.getByTestId("forecast-chart")).isHidden()

    }


    fun forecastMessage(): String = this.page.getByTestId("forecast-message").innerText().trim()


    /** Asserts, retrying until the chart has caught up, that the Forecast's 50 percent level lies between [low] and [high] issues. */
    fun assertForecastMedianBetween(low: Int, high: Int) {

        val median = forecastMedian()
        eventually { median.getAttribute("data-value").toInt() in low..high }

    }


    /** Asserts, retrying, that the 50 percent level of "When will N be done" falls in week [lowWeek] to [highWeek] counted from [forecastStart]. */
    fun assertForecastWhenMedianWeekBetween(forecastStart: LocalDate, lowWeek: Int, highWeek: Int) {

        val earliest = forecastStart.plusDays(7L * lowWeek - 1)
        val latest = forecastStart.plusDays(7L * highWeek - 1)
        val median = forecastMedian()
        eventually {
            val weekEnding = median.getAttribute("data-week-ending")
            !weekEnding.isNullOrEmpty() && LocalDate.parse(weekEnding) in earliest..latest
        }

    }


    private fun eventually(condition: () -> Boolean) {

        val deadline = System.currentTimeMillis() + 10_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Condition not met within 10 seconds" }
            this.page.waitForTimeout(100.0)
        }

    }


    /** Asserts the Forecast card shows a message containing every one of [fragments]. */
    fun assertForecastMessageContains(vararg fragments: String) {

        val message = this.page.getByTestId("forecast-message")
        fragments.forEach { assertThat(message).containsText(it) }

    }


    /** Asserts the Forecast card shows no Confidence levels. */
    fun assertNoForecastResult() {

        assertThat(this.page.getByTestId("forecast-levels")).hasCount(0)

    }


    fun forecastStartNote(): String = this.page.getByTestId("forecast-start-note").innerText().trim()


    /** The Forecast card's statement of the window it forecasts from. */
    /** Waits for the Forecast card's window note to read [text]. */
    fun assertForecastWindowNote(text: String) {

        assertThat(this.page.getByTestId("forecast-window-note")).hasText(text)

    }


    fun forecastWindowNote(): String = this.page.getByTestId("forecast-window-note").innerText().trim()


    // ---- the flow efficiency card --------------------------------------------------------------------------------


    fun assertFlowEfficiencyChartIsShown() {

        assertThat(this.page.locator("[data-testid='flow-efficiency-chart'] canvas").first()).isVisible()

    }


    /** The Flow efficiency card's prompt to mark waiting columns in the project settings, shown instead of a chart. */
    fun assertFlowEfficiencyAsksForWaitingColumns() {

        assertThat(this.page.getByTestId("flow-efficiency-no-waiting")).containsText("waiting columns")
        assertThat(this.page.getByTestId("flow-efficiency-no-waiting").getByRole(AriaRole.LINK)).hasAttribute("href", java.util.regex.Pattern.compile(".*/settings$"))
        assertThat(this.page.getByTestId("flow-efficiency-chart")).hasCount(0)

    }


    /** One plotted week of the Flow efficiency chart as its hidden table holds it. */
    data class FlowEfficiencyWeek(val monday: String, val percent: Int, val activeDays: Double, val waitingDays: Double, val issues: Int)


    /** The weeks with a value, as the hidden table holds them; a week with no counted issue has no row, which is a gap in the line. */
    fun flowEfficiencyWeeks(): List<FlowEfficiencyWeek> {

        this.page.getByTestId("flow-efficiency-card").waitFor()
        return this.page.locator("[data-testid='flow-efficiency-weeks'] tbody tr").all().map {
            FlowEfficiencyWeek(
                it.getAttribute("data-week"), it.getAttribute("data-percent").toInt(),
                it.getAttribute("data-active-days").toDouble(), it.getAttribute("data-waiting-days").toDouble(), it.getAttribute("data-issues").toInt()
            )
        }

    }


    /** The whole-range figure, for example "90%". */
    fun flowEfficiencySummary(): String = this.page.getByTestId("flow-efficiency-summary").innerText().trim()


    fun assertFlowEfficiencyEmptyShown() {

        assertThat(this.page.getByTestId("flow-efficiency-empty")).isVisible()
        assertThat(this.page.getByTestId("flow-efficiency-summary")).hasCount(0)

    }


    fun chooseFlowEfficiencyIssueTypes(vararg types: String) = chooseTypesIn("flow-efficiency", *types)


    // ---- the throughput card -------------------------------------------------------------------------------------


    fun assertThroughputChartIsShown() {

        assertThat(this.page.locator("[data-testid='throughput-chart'] canvas").first()).isVisible()

    }


    /** One plotted week of the Throughput chart as its hidden table holds it. */
    data class ThroughputWeek(val monday: String, val count: Int, val inProgress: Boolean)


    private fun throughputRows() = this.page.locator("[data-testid='throughput-weeks'] tbody tr")


    fun throughputWeeks(): List<ThroughputWeek> {

        this.page.getByTestId("throughput-card").waitFor()
        return throughputRows().all().map {
            ThroughputWeek(it.getAttribute("data-week"), it.getAttribute("data-count").toInt(), it.getAttribute("data-in-progress").toBoolean())
        }

    }


    /** Each plotted week's issues by type as the hidden table holds them, keyed by the week's Monday: for example "Epic 1, Task 1", empty for a zero week. */
    fun throughputWeekTypes(): Map<String, String> {

        this.page.getByTestId("throughput-card").waitFor()
        return throughputRows().all().associate { it.getAttribute("data-week") to it.getAttribute("data-by-type") }

    }


    fun assertThroughputWeekCount(count: Int) {

        assertThat(throughputRows()).hasCount(count)

    }


    fun throughputTableHeadings(): List<String> =
        this.page.locator("[data-testid='throughput-weeks'] thead th").allTextContents().map { it.trim() }


    fun assertThroughputEmptyMessage(text: String) {

        assertThat(this.page.getByTestId("throughput-empty")).hasText(text)

    }


    fun assertNoThroughputEmptyMessage() {

        assertThat(this.page.getByTestId("throughput-empty")).hasCount(0)

    }


    /** One ticket row of the week dialog: the key, where its link goes, the summary and the date counted as shown. */
    data class WeekDialogRow(val key: String, val href: String, val summary: String, val date: String)


    /** One group of the week dialog: its heading, e.g. "Bugs logged (2)", and its rows top to bottom. */
    data class WeekDialogGroup(val heading: String, val rows: List<WeekDialogRow>)


    private fun weekDialog() = this.page.getByTestId("week-dialog")


    /** Hovers the week's marker, then clicks the icon in its tooltip; the week's dialog opens. */
    fun openCorrectnessWeekByIcon(monday: String) {

        hoverCorrectnessWeek(monday)
        val icon = this.page.locator(".ag-charts-tooltip:popover-open [data-testid='correctness-week-details']").first()
        val box = icon.boundingBox()
        this.page.mouse().move(box.x + box.width / 2, box.y + box.height / 2, Mouse.MoveOptions().setSteps(10))
        this.page.waitForTimeout(300.0)
        this.page.mouse().click(box.x + box.width / 2, box.y + box.height / 2)
        assertThat(weekDialog()).isVisible()

    }


    /** Clicks the week's marker; the week's dialog opens. */
    fun openCorrectnessWeekByClickingPoint(monday: String) {

        val index = correctnessWeeks().indexOfFirst { it.monday == monday }
        val centres = settledMarkerCentres("correctness-chart", solidOnly = true).sortedBy { it.first }
        val (x, y) = centres[index]
        this.page.mouse().move(x, y, Mouse.MoveOptions().setSteps(5))
        this.page.waitForTimeout(300.0)
        this.page.mouse().click(x, y)
        assertThat(weekDialog()).isVisible()

    }


    fun weekDialogTitle(): String = this.page.getByTestId("week-dialog-title").innerText().trim()


    fun weekDialogGroups(): List<WeekDialogGroup> =
        this.page.getByTestId("week-dialog-group").all().map { group ->
            WeekDialogGroup(
                group.getByTestId("week-dialog-group-heading").innerText().trim(),
                group.getByTestId("week-dialog-row").all().map { row ->
                    val link = row.getByTestId("week-dialog-link")
                    org.assertj.core.api.Assertions.assertThat(link.getAttribute("target")).isEqualTo("_blank")
                    org.assertj.core.api.Assertions.assertThat(link.getAttribute("rel")).isEqualTo("noopener noreferrer")
                    WeekDialogRow(
                        link.innerText().trim(),
                        link.getAttribute("href"),
                        row.getByTestId("week-dialog-summary").innerText().trim(),
                        row.getByTestId("week-dialog-date").innerText().trim()
                    )
                }
            )
        }


    /** Hovers the Throughput column of the week starting [monday], then clicks the icon in its tooltip; the week's dialog opens. */
    fun openThroughputWeekByIcon(monday: String) {

        hoverThroughputWeek(monday)
        val icon = this.page.locator(".ag-charts-tooltip:popover-open [data-testid='throughput-week-details']").first()
        val box = icon.boundingBox()
        this.page.mouse().move(box.x + box.width / 2, box.y + box.height / 2, Mouse.MoveOptions().setSteps(10))
        this.page.waitForTimeout(300.0)
        this.page.mouse().click(box.x + box.width / 2, box.y + box.height / 2)
        assertThat(weekDialog()).isVisible()

    }


    /** Clicks the Throughput column of the week starting [monday] (or where it would be, for a week of zero); no dialog is awaited. */
    fun clickThroughputWeek(monday: String) {

        val (x, y) = throughputColumnPoint(monday)
        this.page.mouse().move(x, y, Mouse.MoveOptions().setSteps(5))
        this.page.waitForTimeout(300.0)
        this.page.mouse().click(x, y)

    }


    /** Clicks the week's Throughput column; the week's dialog opens. */
    fun openThroughputWeekByClickingColumn(monday: String) {

        clickThroughputWeek(monday)
        assertThat(weekDialog()).isVisible()

    }


    /** Moves onto the week's Throughput column and returns its tooltip's text, or null when none opens. */
    fun hoverThroughputWeek(monday: String): String? {

        val before = tooltipText()
        val (x, y) = throughputColumnPoint(monday)
        var waits = 0
        do {
            this.page.mouse().move(x, y, Mouse.MoveOptions().setSteps(5))
            this.page.waitForTimeout(300.0)
        } while (tooltipText().let { it == null || it == before } && waits++ < 10)
        return tooltipText()

    }


    /** A page point inside the week's Throughput column; for a week of zero, where its column would be. */
    private fun throughputColumnPoint(monday: String): Pair<Double, Double> {

        val weeks = throughputWeeks()
        val index = weeks.indexOfFirst { it.monday == monday }
        org.assertj.core.api.Assertions.assertThat(index).`as`("week $monday in the Throughput table").isGreaterThanOrEqualTo(0)

        val bars = settledColumnCentres("throughput-chart")
        val filled = weeks.indices.filter { weeks[it].count > 0 }
        org.assertj.core.api.Assertions.assertThat(bars).`as`("Throughput columns found").hasSameSizeAs(filled)

        val at = filled.indexOf(index)
        if (at >= 0) return bars[at]

        // A zero week has nothing drawn: place it by the spacing of the columns that are
        org.assertj.core.api.Assertions.assertThat(bars.size).`as`("columns to measure spacing from").isGreaterThanOrEqualTo(2)
        val pitch = (bars[1].first - bars[0].first) / (filled[1] - filled[0])
        return (bars[0].first + (index - filled[0]) * pitch) to bars[0].second

    }


    /** The page point at the middle of each Throughput column, left to right, once the library has finished animating them in. */
    private fun settledColumnCentres(chart: String): List<Pair<Double, Double>> {

        this.page.mouse().move(0.0, 0.0)
        this.page.waitForTimeout(300.0)

        var centres = columnCentres(chart)
        var attempts = 0
        while (attempts++ < 20) {
            this.page.waitForTimeout(200.0)
            val again = columnCentres(chart)
            val settled = again.isNotEmpty() && again == centres
            centres = again
            if (settled) break
        }
        return centres

    }


    /**
     * Finds the columns by colour: every column stands on the axis, so the lowest coloured row is the baseline, and the
     * coloured runs a little above it are the columns. Columns can be closer than markers are, so they are not clustered.
     */
    private fun columnCentres(chart: String): List<Pair<Double, Double>> {

        val canvas = this.page.locator("[data-testid='$chart'] canvas").first()
        canvas.scrollIntoViewIfNeeded()
        val box = canvas.boundingBox()

        val flat = canvas.evaluate(
            """
            c => {
              const ctx = c.getContext('2d');
              const scale = c.width / c.getBoundingClientRect().width;
              const data = ctx.getImageData(0, 0, c.width, c.height).data;
              const coloured = (x, y) => {
                const i = (y * c.width + x) * 4;
                return Math.max(data[i], data[i + 1], data[i + 2]) - Math.min(data[i], data[i + 1], data[i + 2]) > 40 && data[i + 3] > 200;
              };
              let baseline = -1;
              for (let y = c.height - 1; y >= 0 && baseline < 0; y--) {
                for (let x = 0; x < c.width; x++) if (coloured(x, y)) { baseline = y; break; }
              }
              if (baseline < 0) return [];
              const row = baseline - Math.ceil(2 * scale);
              const out = [];
              let start = -1;
              for (let x = 0; x <= c.width; x++) {
                const on = x < c.width && coloured(x, row);
                if (on && start < 0) start = x;
                if (!on && start >= 0) {
                  const mid = Math.floor((start + x - 1) / 2);
                  let top = row;
                  while (top > 0 && coloured(mid, top - 1)) top--;
                  out.push(mid / scale, ((top + baseline) / 2) / scale);
                  start = -1;
                }
              }
              return out;
            }
            """.trimIndent()
        ) as List<*>

        return flat.chunked(2).map { (x, y) -> (box.x + (x as Number).toDouble()) to (box.y + (y as Number).toDouble()) }

    }


    fun assertNoWeekDialog() {

        assertThat(weekDialog()).hasCount(0)

    }


    /** The dialog's list area scrolls when its content is taller than the room. */
    fun weekDialogScrolls(): Boolean =
        weekDialog().locator("mat-dialog-content").evaluate(
            "e => ['auto', 'scroll'].includes(getComputedStyle(e).overflowY)"
        ) as Boolean


    fun closeWeekDialog() {

        this.page.getByTestId("week-dialog-close").click()
        assertThat(weekDialog()).hasCount(0)

    }


    // ---- the cycle time card -------------------------------------------------------------------------------------


    // The Cycle Time and Lead Time cards are the same shared chart, so each helper takes the card's test id prefix; the
    // Cycle Time names below use "cycle-time" and the Lead Time names use "lead-time".


    fun assertCycleTimeChartIsShown() = assertElapsedChartIsShown("cycle-time")


    fun assertLeadTimeChartIsShown() = assertElapsedChartIsShown("lead-time")


    fun assertElapsedChartIsShown(card: String) {

        assertThat(this.page.locator("[data-testid='$card-chart'] canvas").first()).isVisible()

    }


    private fun elapsedRows(card: String) = this.page.locator("[data-testid='$card-points'] tbody tr")


    fun cycleTimeKeys(): List<String> = elapsedKeys("cycle-time")


    fun leadTimeKeys(): List<String> = elapsedKeys("lead-time")


    fun elapsedKeys(card: String): List<String> {

        this.page.getByTestId("$card-card").waitFor()
        return elapsedRows(card).all().map { it.getAttribute("data-key") }

    }


    fun assertCycleTimeKeys(vararg keys: String) = assertElapsedKeys("cycle-time", *keys)


    fun assertLeadTimeKeys(vararg keys: String) = assertElapsedKeys("lead-time", *keys)


    fun assertElapsedKeys(card: String, vararg keys: String) {

        assertThat(elapsedRows(card)).hasCount(keys.size)
        org.assertj.core.api.Assertions.assertThat(elapsedKeys(card)).containsExactlyInAnyOrder(*keys)

    }


    fun cycleDaysOf(key: String): Double = elapsedDaysOf("cycle-time", key)


    fun leadDaysOf(key: String): Double = elapsedDaysOf("lead-time", key)


    fun elapsedDaysOf(card: String, key: String): Double = elapsedRowFor(card, key).getAttribute("data-days").toDouble()


    /** The instant the issue finished, as the Cycle Time card holds it (ISO, UTC). */
    fun finishedAtOf(key: String): String = elapsedRowFor("cycle-time", key).getAttribute("data-done")


    private fun elapsedRowFor(card: String, key: String) = this.page.locator("[data-testid='$card-points'] tbody tr[data-key='$key']")


    /** The percentile values the Cycle Time card shows (P50, P70, ... in days), by percentile. */
    fun percentileValues(): Map<Int, Double> = percentileValues("cycle-time")


    /** The percentile values the card shows (P50, P70, ... in days), by percentile. */
    fun percentileValues(card: String): Map<Int, Double> {

        this.page.getByTestId("$card-card").waitFor()
        return this.page.locator("[data-testid='$card-card'] [data-testid='percentiles'] li").all()
            .associate { it.getAttribute("data-percentile").toInt() to it.getAttribute("data-days").toDouble() }

    }


    fun assertNoPercentiles(card: String = "cycle-time") {

        assertThat(this.page.locator("[data-testid='$card-card'] [data-testid='percentiles']")).hasCount(0)

    }


    fun assertPercentilesNoteShown(points: Int, card: String = "cycle-time") {

        assertThat(this.page.locator("[data-testid='$card-card'] [data-testid='percentiles-note']")).containsText("there are $points")

    }


    /** How many percentile lines are drawn on the Cycle Time card's canvas: runs of rows holding a long stretch of the line's colour. */
    fun percentileLinesDrawn(): Int = percentileLinesDrawn("cycle-time")


    fun percentileLinesDrawn(card: String): Int {

        val canvas = this.page.locator("[data-testid='$card-chart'] canvas").first()
        canvas.scrollIntoViewIfNeeded()

        return (canvas.evaluate(
            """
            (c) => {
              const data = c.getContext('2d').getImageData(0, 0, c.width, c.height).data;
              const long = [];
              for (let y = 0; y < c.height; y++) {
                let n = 0;
                for (let x = 0; x < c.width; x++) {
                  const i = (y * c.width + x) * 4;
                  // the amber of the lines, allowing for anti-aliasing; the markers are blue and the text grey
                  if (data[i] > 140 && data[i] - data[i + 2] > 100 && data[i + 1] > 50 && data[i + 1] < 150 && data[i + 3] > 100) n++;
                }
                long.push(n > c.width / 5);
              }
              let runs = 0;
              for (let y = 0; y < long.length; y++) if (long[y] && !(y > 0 && long[y - 1])) runs++;
              return runs;
            }
            """.trimIndent()
        ) as Number).toInt()

    }


    fun assertCycleTimeEmptyStateShown() = assertElapsedEmptyStateShown("cycle-time")


    fun assertLeadTimeEmptyStateShown() = assertElapsedEmptyStateShown("lead-time")


    fun assertElapsedEmptyStateShown(card: String) {

        assertThat(this.page.getByTestId("$card-empty")).isVisible()

    }


    /** Waits for the Lead Time card to say the board changed, in place of its chart. */
    fun assertLeadTimeBoardChangedShown(text: String) {

        assertThat(this.page.getByTestId("lead-time-board-changed")).containsText(text)
        assertThat(this.page.getByTestId("lead-time-chart")).hasCount(0)

    }




    /** Opens the Ageing card's Options menu and chooses its Age Thresholds item, which opens the dialog. */
    fun openAgeThresholds() {

        this.page.getByTestId("ageing-options").scrollIntoViewIfNeeded()
        this.page.getByTestId("ageing-options").click()
        this.page.getByTestId("ageing-age-thresholds").click()
        assertThat(this.page.getByTestId("age-thresholds-dialog")).isVisible()

    }


    /** The dialog's columns, top to bottom, once its matrix is loaded. */
    fun ageThresholdColumns(): List<String> {

        this.page.getByTestId("age-thresholds-matrix").waitFor()
        return this.page.locator("[data-testid='age-thresholds-matrix'] tbody tr").all().map { it.getAttribute("data-column") }

    }


    fun ageThresholdHeadings(): List<String> {

        this.page.getByTestId("age-thresholds-matrix").waitFor()
        return this.page.locator("[data-testid='age-thresholds-matrix'] thead th").all().map { it.innerText().trim() }.filter { it.isNotEmpty() }

    }


    /** The Warning, Overdue and Critical days shown for [column]. */
    fun ageThresholdValues(column: String): List<String> =
        this.page.locator("[data-testid='age-thresholds-matrix'] tbody tr[data-column='$column'] [data-level] input").all()
            .map { it.inputValue().trim() }


    /** Whether every cell input of the matrix is disabled, and there is at least one. */
    fun allAgeThresholdInputsDisabled(): Boolean {

        this.page.getByTestId("age-thresholds-matrix").waitFor()
        val inputs = this.page.locator("[data-testid='age-thresholds-matrix'] input").all()
        return inputs.isNotEmpty() && inputs.all { it.isDisabled }

    }


    private fun ageThresholdInput(column: String, level: String) =
        this.page.locator("[data-testid='age-thresholds-matrix'] tbody tr[data-column='$column'] [data-level='$level'] input")


    /** Types [value] (possibly blank or invalid) into one cell of the editable matrix. */
    fun typeAgeThreshold(column: String, level: String, value: String) {

        ageThresholdInput(column, level).fill(value)

    }


    /** Waits until the editable cells of [column] hold the Warning, Overdue and Critical [expected], in that order. */
    fun assertAgeThresholdInputs(column: String, vararg expected: String) {

        listOf("warning", "overdue", "critical").forEachIndexed { i, level -> assertThat(ageThresholdInput(column, level)).hasValue(expected[i]) }

    }


    /** Waits until exactly [count] inline errors are shown in the dialog. */
    fun assertAgeThresholdErrorCount(count: Int) {

        assertThat(this.page.getByTestId("age-threshold-error")).hasCount(count)

    }


    /** Waits until the dialog's Save button is enabled or disabled as given. */
    fun assertSaveAgeThresholds(enabled: Boolean) {

        if (enabled) assertThat(this.page.getByTestId("age-thresholds-save")).isEnabled() else assertThat(this.page.getByTestId("age-thresholds-save")).isDisabled()

    }


    fun ageThresholdButtons(): List<String> {

        // The dialog's actions are drawn with the matrix, so wait for that first
        this.page.getByTestId("age-thresholds-matrix").waitFor()
        return this.page.getByTestId("age-thresholds-dialog").locator("button").all().map { it.innerText().trim() }

    }


    fun saveAgeThresholds() {

        this.page.getByTestId("age-thresholds-save").click()
        assertThat(this.page.getByTestId("age-thresholds-dialog")).isHidden()

    }


    fun cancelAgeThresholds() {

        this.page.getByTestId("age-thresholds-cancel").click()
        assertThat(this.page.getByTestId("age-thresholds-dialog")).isHidden()

    }


    fun resetAgeThresholdsToDefaults() {

        this.page.getByTestId("age-thresholds-reset").click()

    }


    fun closeAgeThresholds() {

        this.page.getByTestId("age-thresholds-close").click()
        assertThat(this.page.getByTestId("age-thresholds-dialog")).isHidden()

    }


    /** Opens the Ageing card's Options menu, then its Issue types submenu, and leaves only the wanted types checked. */
    fun chooseIssueTypes(vararg types: String) = chooseTypesIn("ageing", *types)


    fun chooseCycleTimeIssueTypes(vararg types: String) = chooseTypesIn("cycle-time", *types)


    fun chooseLeadTimeIssueTypes(vararg types: String) = chooseTypesIn("lead-time", *types)


    fun chooseThroughputIssueTypes(vararg types: String) = chooseTypesIn("throughput", *types)


    /** Opens the Throughput options menu's Issue types submenu and asserts that exactly the given types are checked. */
    fun assertThroughputIssueTypesSelected(vararg types: String) = assertTypesSelectedIn("throughput", *types)


    /** The Throughput card's "Showing N of M issue types" line, or null when it is not shown. */
    fun throughputFilterSummary(): String? {

        this.page.getByTestId("throughput-card").waitFor()
        val summary = this.page.getByTestId("throughput-filter-summary")
        return if (summary.count() == 0) null else summary.innerText().trim()

    }


    /** True when the Throughput options button carries a badge. */
    fun throughputOptionsHasBadge(): Boolean =
        this.page.locator("[data-testid='throughput-options'].mat-badge:not(.mat-badge-hidden)").count() > 0


    fun resetThroughputIssueTypes() {

        this.page.getByTestId("throughput-filter-reset").click()

    }


    /** Waits until no menu backdrop is left over the page, or the next click on a card's Options button is intercepted. */
    private fun waitForMenusClosed() {

        val backdrop = this.page.locator(".cdk-overlay-backdrop-showing")
        var attempts = 0
        while (backdrop.count() > 0 && attempts++ < 5) {
            this.page.keyboard().press("Escape")
            this.page.waitForTimeout(300.0)
        }
        assertThat(backdrop).hasCount(0)

    }


    /** The checkable items of the issue types submenu: the Options menu stays open beneath it, with its Release dates item. */
    private fun typeMenuItems() = this.page.locator("[role=menuitemcheckbox]:not([data-testid\$='-releases']):not([data-testid\$='-marker'])")


    private fun chooseTypesIn(card: String, vararg types: String) {

        this.page.getByTestId("$card-options").scrollIntoViewIfNeeded()
        this.page.getByTestId("$card-options").click()
        this.page.getByTestId("$card-issue-types").click()
        val items = typeMenuItems()
        items.first().waitFor()
        items.all().forEach { item ->
            val wanted = types.any { item.innerText().trim().endsWith(it) }
            val checked = item.getAttribute("aria-checked") == "true"
            if (wanted != checked) item.click()
        }
        this.page.keyboard().press("Escape")
        this.page.keyboard().press("Escape")
        items.first().waitFor(
            com.microsoft.playwright.Locator.WaitForOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.DETACHED)
        )
        waitForMenusClosed()

    }


    /** Opens the Options menu's Issue types submenu and asserts that exactly the given types are checked. */
    fun assertCycleTimeIssueTypesSelected(vararg types: String) = assertTypesSelectedIn("cycle-time", *types)


    fun assertLeadTimeIssueTypesSelected(vararg types: String) = assertTypesSelectedIn("lead-time", *types)


    private fun assertTypesSelectedIn(card: String, vararg types: String) {

        this.page.getByTestId("$card-options").click()
        this.page.getByTestId("$card-issue-types").click()
        val items = typeMenuItems()
        items.first().waitFor()
        val checked = items.all()
            .filter { it.getAttribute("aria-checked") == "true" }
            .map { it.innerText().trim().substringAfterLast('\n').trim() }
        this.page.keyboard().press("Escape")
        this.page.keyboard().press("Escape")
        items.first().waitFor(
            com.microsoft.playwright.Locator.WaitForOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.DETACHED)
        )
        waitForMenusClosed()
        org.assertj.core.api.Assertions.assertThat(checked.toSet()).isEqualTo(types.toSet())

    }


    private fun openDateRangeDialog(openerTestId: String = "edit-range") {

        this.page.getByTestId(openerTestId).click()
        this.page.getByTestId("date-range-dialog").waitFor()

    }


    /** Clicks the radio's label: the radio's host element is as wide as the dialog, and its centre is empty space. */
    private fun choosePreset(key: String) {

        this.page.getByTestId("date-range-preset-$key").locator("label").click()

    }


    private fun closeDateRangeDialog() {

        this.page.getByTestId("date-range-dialog").waitFor(
            com.microsoft.playwright.Locator.WaitForOptions().setState(com.microsoft.playwright.options.WaitForSelectorState.DETACHED)
        )

    }


    /** Opens the range dialog, types the dates as the browser's en-US locale reads them, for example "6/1/2026", and applies. */
    fun chooseCycleTimeRange(from: String, to: String) {

        chooseCustomRange("edit-range", from, to)

    }


    /** Does the same for the Forecast card's own sample window, which is independent of the dashboard's date range. */
    fun chooseForecastWindow(from: String, to: String) {

        chooseCustomRange("forecast-edit-window", from, to)

    }


    /** Returns the Forecast card's sample window to its default, the last 12 complete weeks. */
    fun resetForecastWindow() {

        this.page.getByTestId("forecast-reset-window").click()

    }


    private fun chooseCustomRange(openerTestId: String, from: String, to: String) {

        openDateRangeDialog(openerTestId)
        choosePreset("custom")
        typeDate("Date range from", from)
        typeDate("Date range to", to)
        this.page.getByTestId("date-range-apply").click()
        closeDateRangeDialog()

    }


    /** Opens the dialog and empties one end of the range, so only the other is chosen; the dialog stays open. */
    fun clearCycleTimeRangeEndInDialog(end: String) {

        openDateRangeDialog()
        choosePreset("custom")
        typeDate("Date range $end", "")

    }


    /** Opens the range dialog, returns the keys of the options it offers (for example "4-weeks", then "custom"), and cancels. */
    fun dateRangeOptionKeys(): List<String> {

        openDateRangeDialog()
        val keys = this.page.locator("[data-testid^='date-range-preset-']").all()
            .map { it.getAttribute("data-testid").removePrefix("date-range-preset-") }
        cancelDateRangeDialog()
        return keys

    }


    /** Waits for the date range dialog's Apply button to be off, as it is while the range is incomplete. */
    fun assertDateRangeApplyDisabled() {

        assertThat(this.page.getByTestId("date-range-apply")).isDisabled()

    }


    fun cancelDateRangeDialog() {

        this.page.getByTestId("date-range-cancel").click()
        closeDateRangeDialog()

    }


    private fun typeDate(label: String, text: String) {

        val input = this.page.getByLabel(label)
        input.fill(text)
        // The date is committed when the field loses focus
        input.press("Tab")

    }


    /** Opens the range dialog, chooses the quick option with [key] (for example "4-weeks" or "12-weeks") and applies. */
    fun chooseCycleTimeQuickRange(key: String) {

        openDateRangeDialog()
        choosePreset(key)
        this.page.getByTestId("date-range-apply").click()
        closeDateRangeDialog()

    }


    /** The 90 day quick option is the default range. */


    /** The wording that introduces the range in the dashboard header. */
    fun dateRangeHeaderTitle(): String = this.page.getByTestId("date-range-title").innerText().trim()


    /** Opens the range dialog, reads its title and cancels. */
    fun dateRangeDialogTitle(): String {

        openDateRangeDialog()
        val title = this.page.getByTestId("date-range-dialog").locator("h2").innerText().trim()
        cancelDateRangeDialog()
        return title

    }


    fun cycleTimeRangeFrom(): String = this.page.getByTestId("range-from").innerText().trim()


    fun cycleTimeRangeTo(): String = this.page.getByTestId("range-to").innerText().trim()


    /** When each plotted issue finished, as the card holds it (ISO, UTC), by issue key. */
    fun finishedAtByKey(): Map<String, String> {

        this.page.getByTestId("cycle-time-card").waitFor()
        return elapsedRows("cycle-time").all().associate { it.getAttribute("data-key") to it.getAttribute("data-done") }

    }


    fun switchToProject(name: String) {

        // Projects are switched with the Project selector in the site header
        this.page.getByTestId("project-selector").click()
        this.page.getByTestId("project-selector-item").getByText(name, Locator.GetByTextOptions().setExact(true)).click()

    }


    fun clickRefresh() {

        this.page.getByTestId("refresh").click()

    }


    fun assertRefreshBanner(text: String) {

        assertThat(this.page.getByTestId("refresh-error")).containsText(text)

    }


    fun assertNoRefreshBanner() {

        assertThat(this.page.getByTestId("refresh-error")).hasCount(0)

    }


    fun assertLoadErrorShown(text: String) {

        assertThat(this.page.getByTestId("load-error")).containsText(text)

    }


    fun clickRetry() {

        this.page.getByTestId("retry").click()

    }


    fun assertNoAccess() {

        assertThat(this.page.getByTestId("no-access")).isVisible()
        assertThat(this.page.getByTestId("ageing-card")).hasCount(0)

    }


    // ---- the canvas ----------------------------------------------------------------------------------------------


    private fun tooltipText(): String? {

        return this.page.evaluate(
            // Every chart on the page has its own tooltip element, and a closed one keeps its last text; the one in use is the open one
            "() => [...document.querySelectorAll('.ag-charts-tooltip:popover-open .ag-charts-tooltip-content')].map(e => e.textContent ?? '').find(t => t.trim() !== '') ?? null"
        ) as String?

    }


    /**
     * The page pixel at the centre of each marker. The chart is a canvas with nothing to query, so this finds the
     * markers by their colour and groups the pixels into markers. The
     * match is by hue, not an exact colour: a lone marker's anti-aliased outline never reaches the exact outline
     * colour at some subpixel positions, which moves with the data's ages as the days pass.
     */
    private fun markerCentres(chart: String, solidOnly: Boolean = false): List<Pair<Double, Double>> {

        val canvas = this.page.locator("[data-testid='$chart'] canvas").first()
        // The mouse can only hover what is on screen, and a lower card may start below the fold
        canvas.scrollIntoViewIfNeeded()
        val box = canvas.boundingBox()

        val flat = canvas.evaluate(
            """
            (c, solidOnly) => {
              const ctx = c.getContext('2d');
              const scale = c.width / c.getBoundingClientRect().width;
              const data = ctx.getImageData(0, 0, c.width, c.height).data;
              const coloured = (x, y) => {
                const i = (y * c.width + x) * 4;
                return Math.max(data[i], data[i + 1], data[i + 2]) - Math.min(data[i], data[i + 1], data[i + 2]) > 60 && data[i + 3] > 200;
              };
              // A line is a few pixels thick and a marker a lot more: with solidOnly a pixel counts only if the square round it is all coloured
              const r = Math.ceil(2 * scale);
              const solid = (x, y) => {
                if (x < r || y < r || x >= c.width - r || y >= c.height - r) return false;
                for (let dy = -r; dy <= r; dy++) for (let dx = -r; dx <= r; dx++) if (!coloured(x + dx, y + dy)) return false;
                return true;
              };
              const clusters = [];
              for (let y = 0; y < c.height; y++) {
                for (let x = 0; x < c.width; x++) {
                  if (solidOnly ? solid(x, y) : coloured(x, y)) {
                    const near = 8 * scale;
                    const hit = clusters.find(k => x >= k.x0 - near && x <= k.x1 + near && y >= k.y0 - near && y <= k.y1 + near);
                    if (hit) { hit.x0 = Math.min(hit.x0, x); hit.x1 = Math.max(hit.x1, x); hit.y0 = Math.min(hit.y0, y); hit.y1 = Math.max(hit.y1, y); }
                    else clusters.push({x0: x, x1: x, y0: y, y1: y});
                  }
                }
              }
              return clusters.flatMap(k => [((k.x0 + k.x1) / 2) / scale, ((k.y0 + k.y1) / 2) / scale]);
            }
            """.trimIndent(),
            solidOnly
        ) as List<*>

        return flat.chunked(2).map { (x, y) -> (box.x + (x as Number).toDouble()) to (box.y + (y as Number).toDouble()) }

    }


    /** Where each marker is, once the library has finished animating them in. */
    private fun settledMarkerCentres(chart: String, solidOnly: Boolean = false): List<Pair<Double, Double>> {

        // A hovered marker dims the others, so find them with the mouse away from the chart
        this.page.mouse().move(0.0, 0.0)
        this.page.waitForTimeout(300.0)

        // The library animates markers in, so wait until the number found has stopped changing
        var centres = markerCentres(chart, solidOnly)
        var attempts = 0
        while (attempts++ < 20) {
            this.page.waitForTimeout(200.0)
            val again = markerCentres(chart, solidOnly)
            val settled = again.isNotEmpty() && again.size == centres.size
            centres = again
            if (settled) break
        }
        org.assertj.core.api.Assertions.assertThat(centres).`as`("markers found on the canvas").isNotEmpty()
        return centres

    }


    /** Moves onto the marker whose tooltip is for [key]; returns where it is. */
    fun hoverPoint(key: String, chart: String = "ageing-chart"): Pair<Double, Double> {

        val centres = settledMarkerCentres(chart)

        val seen = mutableListOf<String>()

        centres.forEach { (x, y) ->
            this.page.mouse().move(x, y)
            this.page.waitForTimeout(150.0)
            val text = tooltipText()
            seen.add("($x, $y) -> $text")
            if (text?.contains(key) == true) return x to y
        }

        error("No marker for $key found on the chart. Hovered: $seen")

    }


    /**
     * Moves onto the Correctness marker of the week starting [monday] (yyyy-MM-dd) and returns its tooltip's text. The
     * markers are in week order along the canvas, and the card's hidden table lists the same weeks in the same order.
     */
    fun hoverCorrectnessWeek(monday: String): String {

        val index = correctnessWeeks().indexOfFirst { it.monday == monday }
        org.assertj.core.api.Assertions.assertThat(index).`as`("week $monday in the Correctness table").isGreaterThanOrEqualTo(0)

        val centres = settledMarkerCentres("correctness-chart", solidOnly = true).sortedBy { it.first }
        org.assertj.core.api.Assertions.assertThat(centres).`as`("Correctness markers found").hasSameSizeAs(correctnessWeeks())

        // An interactive tooltip lingers after the pointer leaves, so what is read must be told apart from the last one's
        val before = tooltipText()

        val (x, y) = centres[index]
        var waits = 0
        do {
            this.page.mouse().move(x, y, Mouse.MoveOptions().setSteps(5))
            this.page.waitForTimeout(300.0)
        } while (tooltipText().let { it == null || it == before } && waits++ < 10)
        return tooltipText() ?: error("Hovering the $monday marker at ($x, $y) showed no tooltip; markers found: $centres")

    }


    /**
     * Moves onto the Flow efficiency marker of the week starting [monday] (yyyy-MM-dd) and returns its tooltip's text. Weeks
     * with no counted issue have no marker, so the markers on the canvas are those of the hidden table's weeks, in order.
     */
    fun hoverFlowEfficiencyWeek(monday: String): String {

        val weeks = flowEfficiencyWeeks()
        val index = weeks.indexOfFirst { it.monday == monday }
        org.assertj.core.api.Assertions.assertThat(index).`as`("week $monday in the Flow efficiency table").isGreaterThanOrEqualTo(0)

        val centres = settledMarkerCentres("flow-efficiency-chart", solidOnly = true).sortedBy { it.first }
        org.assertj.core.api.Assertions.assertThat(centres).`as`("Flow efficiency markers found").hasSameSizeAs(weeks)

        val before = tooltipText()

        val (x, y) = centres[index]
        var waits = 0
        do {
            this.page.mouse().move(x, y, Mouse.MoveOptions().setSteps(5))
            this.page.waitForTimeout(300.0)
        } while (tooltipText().let { it == null || it == before } && waits++ < 10)
        return tooltipText() ?: error("Hovering the $monday marker at ($x, $y) showed no tooltip; markers found: $centres")

    }


    /** The number of markers drawn on the Flow efficiency line: one per week with a value, none for a gap week. */
    fun flowEfficiencyMarkerCount(): Int = settledMarkerCentres("flow-efficiency-chart", solidOnly = true).size


    /** Moves the pointer from where it is (on a marker) onto the open tooltip; returns the text shown there afterwards. */
    fun moveOntoTooltipAndReadIt(): String? {

        val box = this.page.locator(".ag-charts-tooltip:popover-open .ag-charts-tooltip-content").all()
            .first { it.textContent().isNotBlank() }.boundingBox()
        this.page.mouse().move(box.x + box.width / 2, box.y + box.height / 2, Mouse.MoveOptions().setSteps(10))
        this.page.waitForTimeout(500.0)
        return tooltipText()

    }


    fun tooltipFor(key: String, chart: String = "ageing-chart"): String {

        hoverPoint(key, chart)
        return tooltipText()!!

    }


    fun clickPointAndGetNewTab(key: String, chart: String = "ageing-chart"): Page {

        val (x, y) = hoverPoint(key, chart)
        this.page.mouse().click(x, y)
        this.page.waitForTimeout(300.0)

        return popups.lastOrNull() ?: error("Clicking $key's marker opened no tab")

    }


}


class ProjectSettingsPage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/projects",
    "project_settings"
) {


    /** Adds a row to the Date markers section, fills it in (the date as yyyy-MM-dd), and leaves it unsaved. */
    fun addMarker(date: String, label: String) {

        val rows = this.page.getByTestId("marker-row")
        val before = rows.count()
        this.page.getByTestId("add-marker").click()
        // The new row is rendered after the click: fill the last row only once it is there
        assertThat(rows).hasCount(before + 1)
        val row = rows.last()
        row.getByTestId("marker-date").fill(date)
        row.getByTestId("marker-label").fill(label)

    }


    fun saveMarkers() {

        this.page.getByTestId("save-markers").click()
        assertThat(this.page.getByTestId("markers-saved")).isVisible()

    }


    fun assertMarkerRows(count: Int) {

        assertThat(this.page.getByTestId("marker-row")).hasCount(count)

    }


    fun removeMarker(index: Int) {

        this.page.getByTestId("remove-marker").nth(index).click()

    }


    private fun group(name: String) = this.page.locator("[data-testid='access-group'][data-group-name='$name']")


    fun createGroup(name: String, administer: Boolean = false) {

        this.page.getByLabel("New group name").fill(name)
        if (administer) this.page.getByLabel("New group authority").selectOption("ADMIN")
        this.page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Create group")).click()
        assertThat(group(name)).isVisible()

    }


    fun searchAndAddUser(groupName: String, query: String, userName: String) {

        group(groupName).getByLabel("Search users for $groupName").fill(query)
        group(groupName).getByRole(AriaRole.BUTTON, com.microsoft.playwright.Locator.GetByRoleOptions().setName("Add $userName")).click()

    }


    fun assertMember(groupName: String, userName: String) {

        assertThat(group(groupName).getByTestId("access-member").filter(com.microsoft.playwright.Locator.FilterOptions().setHasText(userName))).isVisible()

    }


    fun assertNoMember(groupName: String, userName: String) {

        assertThat(group(groupName).getByTestId("access-member").filter(com.microsoft.playwright.Locator.FilterOptions().setHasText(userName))).hasCount(0)

    }


    fun removeMember(groupName: String, userName: String) {

        group(groupName).getByRole(AriaRole.BUTTON, com.microsoft.playwright.Locator.GetByRoleOptions().setName("Remove $userName")).click()

    }


    fun setGroupAuthority(groupName: String, label: String) {

        group(groupName).getByLabel("Authority of $groupName").selectOption(com.microsoft.playwright.options.SelectOption().setLabel(label))

    }


    fun assertGroupIsManagedBySystemAdmin(groupName: String) {

        assertThat(group(groupName).getByTestId("managed-by-system-admin")).containsText("managed by a system admin")

    }


    fun assertGroupIsEditable(groupName: String) {

        assertThat(group(groupName).getByLabel("Authority of $groupName")).isVisible()

    }


    fun assertAccessError(text: String) {

        assertThat(this.page.getByTestId("access-error")).containsText(text)

    }


    fun assertNameIs(name: String) {

        assertThat(this.page.locator("input#name")).hasValue(name)

    }


    fun fillName(name: String) {

        this.page.locator("input#name").fill(name)

    }


    fun chooseJiraFilter(search: String, name: String) {

        this.page.locator("input#jiraFilter").fill(search)
        this.page.getByTestId("jira-filter-option").filter(com.microsoft.playwright.Locator.FilterOptions().setHasText(name)).click()

    }


    fun clearJiraFilter() {

        this.page.getByTestId("clear-jira-filter").click()

    }


    fun assertJiraFilterIs(name: String) {

        assertThat(this.page.locator("input#jiraFilter")).hasValue(name)

    }


    fun assertJiraFilterJql(jql: String) {

        assertThat(this.page.getByTestId("jira-filter-jql")).hasText(jql)

    }


    fun assertNoJiraFilter() {

        assertThat(this.page.locator("input#jiraFilter")).hasValue("")
        assertThat(this.page.getByTestId("clear-jira-filter")).hasCount(0)

    }


    fun assertNoJqlTextBox() {

        assertThat(this.page.locator("textarea#jql")).hasCount(0)

    }


    fun assertIssuesInScope(count: Int) {

        assertThat(this.page.getByTestId("issues-in-scope")).hasText(count.toString())

    }


    fun assertBoardIs(name: String) {

        assertThat(this.page.locator("mat-select#boardId")).containsText(name)

    }


    fun assertTriageColumnIs(name: String) {

        assertThat(this.page.locator("mat-select#triageColumn")).containsText(name)

    }


    fun assertBacklogColumnsAre(vararg names: String) {

        names.forEach { assertThat(this.page.locator("mat-select#backlogColumns")).containsText(it) }

    }


    fun assertDoneColumnIs(name: String) {

        assertThat(this.page.locator("mat-select#doneColumn")).containsText(name)

    }


    /** The Waiting columns select shows exactly the columns named (none when called with no names). */
    fun assertWaitingColumnsAre(vararg names: String) {

        val select = this.page.locator("mat-select#waitingColumns")
        if (names.isEmpty()) {
            assertThat(select.locator(".mat-mdc-select-value-text")).hasCount(0)
        } else {
            assertThat(select).hasText(names.joinToString(", "))
        }

    }


    /** Opens the Waiting columns select, toggles each named column (ticking or unticking it) and closes it. */
    fun chooseWaitingColumns(vararg names: String) {

        toggleOptions("waitingColumns", names)

    }


    /**
     * Opens the multi-select [field], toggles each named option and closes it. A mat-select panel animates open and
     * shut, and clicking an option while it is still moving fails as "not stable" or "detached", so wait for the panel
     * to open, for each click to flip the option's tick before the next, and for the panel to be gone at the end.
     */
    private fun toggleOptions(field: String, names: Array<out String>) {

        this.page.locator("mat-select#$field").click()
        val panel = this.page.locator(".mat-mdc-select-panel")
        panel.waitFor()
        names.forEach {
            val option = panel.getByRole(AriaRole.OPTION, Locator.GetByRoleOptions().setName(it).setExact(true))
            val wasTicked = option.getAttribute("aria-selected") == "true"
            option.click()
            assertThat(option).hasAttribute("aria-selected", if (wasTicked) "false" else "true")
        }
        this.page.keyboard().press("Escape")
        this.page.assertSelectPanelClosed()

    }


    fun chooseTriageColumn(name: String) {

        this.page.locator("mat-select#triageColumn").click()
        this.page.getByRole(AriaRole.OPTION, Page.GetByRoleOptions().setName(name).setExact(true)).click()
        this.page.assertSelectPanelClosed()

    }


    fun assertTriageColumnFlaggedAsMissing(name: String) {

        assertThat(this.page.getByTestId("columns-missing")).containsText(name)
        assertThat(this.page.locator("mat-form-field[data-missing='true'] mat-select#triageColumn")).isVisible()

    }


    fun chooseDoneColumn(name: String) {

        this.page.locator("mat-select#doneColumn").click()
        this.page.getByRole(AriaRole.OPTION, Page.GetByRoleOptions().setName(name).setExact(true)).click()
        this.page.assertSelectPanelClosed()

    }


    /** Opens the Backlog select, toggles each named column (ticking or unticking it) and closes it. */
    fun chooseBacklogColumns(vararg names: String) {

        toggleOptions("backlogColumns", names)

    }


    /** The select's panel offers exactly the columns named, in board order. */
    fun assertOffered(field: String, vararg names: String) {

        this.page.locator("mat-select#$field").click()
        // Scoped to the open select panel: the page's other selects (access levels) have options too
        assertThat(this.page.locator(".mat-mdc-select-panel [role='option']")).hasText(names)
        this.page.keyboard().press("Escape")
        this.page.assertSelectPanelClosed()

    }


    fun assertRolesViolation(text: String) {

        assertThat(this.page.getByTestId("roles-violation")).hasText(text)

    }


    fun assertNoRolesViolation() {

        assertThat(this.page.getByTestId("roles-violation")).hasCount(0)

    }


    fun assertSaveEnabled(enabled: Boolean) {

        val save = this.page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Save").setExact(true))
        if (enabled) assertThat(save).isEnabled() else assertThat(save).isDisabled()

    }


    /** The notice that names the marked columns the board no longer has. */
    fun assertColumnsMissingNotice(vararg texts: String) {

        texts.forEach { assertThat(this.page.getByTestId("columns-missing")).containsText(it) }

    }


    fun clickSave() {

        this.page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Save").setExact(true)).click()

    }


    fun assertSaved() {

        assertThat(this.page.getByTestId("saved")).isVisible()

    }


    fun assertError(text: String) {

        assertThat(this.page.getByTestId("settings-error")).containsText(text)

    }


    fun clickBackToDashboard() {

        this.page.getByTestId("back-to-dashboard").click()

    }


    fun clickDeleteProject() {

        this.page.getByTestId("delete-project").click()

    }


    fun assertAsksToConfirmDelete() {

        assertThat(this.page.getByTestId("delete-confirmation")).isVisible()

    }


    fun cancelDelete() {

        this.page.getByTestId("delete-confirmation").getByRole(AriaRole.BUTTON, com.microsoft.playwright.Locator.GetByRoleOptions().setName("Cancel")).click()

    }


    fun confirmDelete() {

        this.page.getByTestId("confirm-delete").click()

    }


    fun assertNoAccess() {

        assertThat(this.page.getByTestId("no-access")).isVisible()

    }


}
