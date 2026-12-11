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
import org.maiaframework.amy.project.AgeThresholdEntityFilters
import org.maiaframework.amy.project.AgeThresholdRepo
import org.maiaframework.amy.project.GroupProjectLinkEntity
import org.maiaframework.amy.project.GroupProjectLinkRepo
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserGroupEntity
import org.maiaframework.amy.user.UserGroupMembershipEntity
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.maiaframework.amy.user.UserGroupRepo
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.beans.factory.annotation.Autowired
import tools.jackson.databind.json.JsonMapper
import java.util.UUID


/** The Ageing card's Age Thresholds dialog, against the fake Jira's edge-case board (plotted columns Triage, To Do, Doing and Review). */
class AgeThresholdsPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var ageThresholdRepo: AgeThresholdRepo


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var userGroupRepo: UserGroupRepo

    @Autowired
    private lateinit var membershipRepo: UserGroupMembershipRepo

    @Autowired
    private lateinit var linkRepo: GroupProjectLinkRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder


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
            """{"name":"Thresholds one","jiraFilterId":"30001","boardId":2,"triageColumn":"Triage","backlogColumns":["To Do"],"doneColumn":"Done"}"""
        )
        assertThat(result.response.status).isEqualTo(201)
        projectId = mapper.readTree(result.response.contentAsString).path("id").asString()

    }


    @AfterEach
    fun signOut() {

        // A dialog left open by a test would block the menu
        page.keyboard().press("Escape")
        // Signing out through the menu is racy after a failed or interrupted test; dropping the session is certain
        page.context().clearCookies()

    }


    @Test
    fun `the dialog lists the plotted columns with the defaults 5, 10 and 15`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            openAgeThresholds()

            assertThat(ageThresholdHeadings()).containsExactly("Column", "Warning", "Overdue", "Critical")
            // The Done column and later ones are not plotted, so not listed
            assertThat(ageThresholdColumns()).containsExactly("Triage", "To Do", "Doing", "Review")
            assertAgeThresholdInputs("To Do", "5", "10", "15")
            assertAgeThresholdInputs("Review", "5", "10", "15")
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

            assertThat(ageThresholdColumns()).containsExactly("Triage", "To Do", "Doing", "Review")
            assertAgeThresholdInputs("Doing", "2", "4", "6")
            assertAgeThresholdInputs("To Do", "5", "10", "15")
        }

    }


    @Test
    fun `a project viewer sees read-only cells and only Close`() {

        val viewerEmail = "viewer-${UUID.randomUUID().toString().take(8)}@amy.test"
        createViewer(viewerEmail)
        store("Doing", 2, 4, 6)

        signInAs(viewerEmail)

        projectDashboardPage.apply {
            openAgeThresholds()
            assertThat(ageThresholdColumns()).containsExactly("Triage", "To Do", "Doing", "Review")
            assertThat(ageThresholdValues("Doing")).containsExactly("2", "4", "6")
            assertThat(allAgeThresholdInputsDisabled()).isTrue()
            assertThat(ageThresholdButtons()).containsExactly("Close")
            closeAgeThresholds()
        }

    }


    @Test
    fun `an admin edits and saves, and the saved values show when the dialog is reopened`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            openAgeThresholds()
            assertThat(ageThresholdButtons()).containsExactly("Reset to defaults", "Cancel", "Save")
            assertSaveAgeThresholds(true)
            typeAgeThreshold("Doing", "warning", "2")
            typeAgeThreshold("Doing", "overdue", "4")
            typeAgeThreshold("Doing", "critical", "6")
            saveAgeThresholds()

            openAgeThresholds()
            assertAgeThresholdInputs("Doing", "2", "4", "6")
            assertAgeThresholdInputs("To Do", "5", "10", "15")
            cancelAgeThresholds()
        }

        assertThat(ageThresholdRepo.findAllBy(AgeThresholdEntityFilters().amyProject `eq` UUID.fromString(projectId)).map { it.columnName })
            .containsExactlyInAnyOrder("Triage", "To Do", "Doing", "Review")

    }


    @Test
    fun `invalid cells show an inline error and Save stays disabled until the matrix is valid`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            openAgeThresholds()

            typeAgeThreshold("Doing", "warning", "")
            assertAgeThresholdErrorCount(1)
            assertSaveAgeThresholds(false)

            typeAgeThreshold("Doing", "warning", "1.5")
            com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat(page.getByTestId("age-threshold-error").first()).isVisible()
            assertSaveAgeThresholds(false)

            typeAgeThreshold("Doing", "warning", "0")
            assertSaveAgeThresholds(false)

            typeAgeThreshold("Doing", "warning", "10")
            com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat(page.getByTestId("age-threshold-error").first()).isVisible()
            assertSaveAgeThresholds(false)

            typeAgeThreshold("Doing", "warning", "9")
            assertAgeThresholdErrorCount(0)
            assertSaveAgeThresholds(true)
        }

    }


    @Test
    fun `a threshold of 3650 days is valid and 3651 or an absurdly large number is refused`() {

        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            openAgeThresholds()

            typeAgeThreshold("Doing", "critical", "3650")
            assertAgeThresholdErrorCount(0)
            assertSaveAgeThresholds(true)

            typeAgeThreshold("Doing", "critical", "3651")
            assertAgeThresholdErrorCount(1)
            assertSaveAgeThresholds(false)

            typeAgeThreshold("Doing", "critical", "99999999999")
            assertAgeThresholdErrorCount(1)
            assertSaveAgeThresholds(false)
        }

    }


    @Test
    fun `Cancel discards edits and Reset to defaults refills 5, 10 and 15 without saving`() {

        store("Doing", 2, 4, 6)
        `sign in and open the dashboard`()

        projectDashboardPage.apply {
            openAgeThresholds()
            typeAgeThreshold("To Do", "warning", "1")
            cancelAgeThresholds()
            openAgeThresholds()
            assertAgeThresholdInputs("To Do", "5", "10", "15")

            resetAgeThresholdsToDefaults()
            assertAgeThresholdInputs("Doing", "5", "10", "15")
            cancelAgeThresholds()

            openAgeThresholds()
            assertAgeThresholdInputs("Doing", "2", "4", "6")
            cancelAgeThresholds()
        }

        assertThat(ageThresholdRepo.findAllBy(AgeThresholdEntityFilters().amyProject `eq` UUID.fromString(projectId)).map { it.warningDays })
            .containsExactly(2)

    }


    @Test
    fun `columns with no stored row use the defaults and the hidden table has a level column`() {

        // Doing is stored far above any plotted Age; Review has no row, so the defaults (5, 10, 15) apply to its older issues
        `sign in and open the dashboard`()
        val doing = ageOf("EDG-1")
        store("Doing", doing + 10, doing + 20, doing + 30)
        page.reload()

        projectDashboardPage.apply {
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            assertThat(ageingTableHeadings()).containsExactly("Work item", "Column", "Days in column", "Level")
            assertThat(ageOf("EDG-3")).isGreaterThanOrEqualTo(15)
            assertLevelOf("EDG-1", "healthy")
            assertLevelOf("EDG-3", "Critical")
            assertLevelOf("EDG-5", "Critical")
            assertThat(levelCellOf("EDG-1")).isEqualTo("healthy")
            assertThat(levelCellOf("EDG-3")).isEqualTo("Critical")
        }

    }


    @Test
    fun `an Age exactly at a threshold takes that level and one day below does not`() {

        `sign in and open the dashboard`()
        val age = ageOf("EDG-1")

        // (warning, overdue, critical) relative to the Age, and the level EDG-1 must have
        val cases = listOf(
            Triple(age + 1, age + 2, age + 3) to "healthy",
            Triple(age, age + 1, age + 2) to "Warning",
            Triple(age - 1, age + 1, age + 2) to "Warning",
            Triple(age - 2, age, age + 1) to "Overdue",
            Triple(age - 2, age - 1, age + 1) to "Overdue",
            Triple(age - 3, age - 2, age) to "Critical",
            Triple(age - 3, age - 2, age - 1) to "Critical",
        )

        cases.forEach { (thresholds, level) ->
            replaceStored("Doing", thresholds.first, thresholds.second, thresholds.third)
            page.reload()
            projectDashboardPage.assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            projectDashboardPage.assertLevelOf("EDG-1", level)
        }

    }


    @Test
    fun `the tooltip heading names a non-healthy level and a healthy marker's tooltip is unchanged`() {

        `sign in and open the dashboard`()
        val doing = ageOf("EDG-1")
        val review = ageOf("EDG-3")
        // Doing is Overdue; Review is healthy (EDG-3 and EDG-5 sit a day apart, so their markers overlap: hover EDG-1 and EDG-3 only)
        store("Doing", doing - 2, doing, doing + 1)
        store("Review", review + 5, review + 6, review + 7)
        page.reload()

        projectDashboardPage.apply {
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            assertLevelOf("EDG-1", "Overdue")
            assertThat(tooltipFor("EDG-1")).contains("$doing days in column · Overdue")
            assertLevelOf("EDG-3", "healthy")
            assertThat(tooltipFor("EDG-3")).contains("$review days in column").doesNotContain("·").doesNotContain("healthy")
        }

        replaceStored("Doing", doing, doing + 1, doing + 2)
        page.reload()
        projectDashboardPage.assertLevelOf("EDG-1", "Warning")
        assertThat(projectDashboardPage.tooltipFor("EDG-1")).contains("$doing days in column · Warning")

        replaceStored("Doing", doing - 2, doing - 1, doing)
        page.reload()
        projectDashboardPage.assertLevelOf("EDG-1", "Critical")
        assertThat(projectDashboardPage.tooltipFor("EDG-1")).contains("$doing days in column · Critical")

    }


    @Test
    fun `issues sharing a marker share its level`() {

        val site = fakeJira.site
        val twin = site.issues.first { it.key == "EDG-3" }.copy(id = "90003", key = "EDG-31", summary = "Twin of EDG-3")
        fakeJira.site = site.copy(issues = site.issues + twin)
        try {
            `sign in and open the dashboard`()
            val review = ageOf("EDG-3")
            store("Review", review, review + 1, review + 2)
            page.reload()

            projectDashboardPage.apply {
                assertPlottedKeys("EDG-1", "EDG-3", "EDG-31", "EDG-5")
                assertThat(ageOf("EDG-31")).isEqualTo(review)
                assertLevelOf("EDG-3", "Warning")
                assertLevelOf("EDG-31", "Warning")
                // EDG-5 is a day older, so it is its own marker and has reached Overdue
                assertLevelOf("EDG-5", "Overdue")
                val tooltip = tooltipFor("EDG-3")
                assertThat(tooltip).contains("$review days in column · Warning").contains("EDG-3").contains("EDG-31")
            }
        } finally {
            fakeJira.site = site
        }

    }


    @Test
    fun `after an admin saves, the chart recolours from the save with no Jira fetch`() {

        `sign in and open the dashboard`()
        val doing = ageOf("EDG-1")

        projectDashboardPage.apply {
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            // Defaults: everything here is far past Critical
            assertLevelOf("EDG-1", "Critical")
            val before = searches()

            openAgeThresholds()
            // Typed from the top down so the matrix stays ascending at each step
            typeAgeThreshold("Doing", "critical", "${doing + 3}")
            typeAgeThreshold("Doing", "overdue", "${doing + 2}")
            typeAgeThreshold("Doing", "warning", "${doing + 1}")
            saveAgeThresholds()
            assertLevelOf("EDG-1", "healthy")
            assertLevelOf("EDG-3", "Critical")

            openAgeThresholds()
            typeAgeThreshold("Doing", "warning", "$doing")
            saveAgeThresholds()
            assertLevelOf("EDG-1", "Warning")

            assertThat(searches()).isEqualTo(before)
        }

    }


    @Test
    fun `the issue type filter changes no threshold and no level`() {

        `sign in and open the dashboard`()
        val review = ageOf("EDG-3")
        store("Review", review, review + 1, review + 2)
        page.reload()

        projectDashboardPage.apply {
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            assertLevelOf("EDG-5", "Overdue")
            assertThat(listOf("EDG-1", "EDG-3", "EDG-5").map { levelOf(it) }).containsExactly("Critical", "Warning", "Overdue")

            // EDG-1 is a Task, EDG-3 a Bug and EDG-5 a Story
            chooseIssueTypes("Story")
            assertPlottedKeys("EDG-5")
            assertLevelOf("EDG-5", "Overdue")

            chooseIssueTypes("Bug", "Story", "Task")
            assertPlottedKeys("EDG-1", "EDG-3", "EDG-5")
            assertLevelOf("EDG-5", "Overdue")
            assertThat(listOf("EDG-1", "EDG-3", "EDG-5").map { levelOf(it) }).containsExactly("Critical", "Warning", "Overdue")

            openAgeThresholds()
            assertAgeThresholdInputs("Review", "$review", "${review + 1}", "${review + 2}")
            assertAgeThresholdInputs("Doing", "5", "10", "15")
            cancelAgeThresholds()
        }

    }


    private fun createViewer(email: String) {

        userRepo.insert(
            UserEntity.newInstance(
                authorities = listOf(),
                emailAddress = EmailAddress(email),
                encryptedPassword = passwordEncoder.encode(VIEWER_PASSWORD),
                name = "viewer",
                state = UserState.ACTIVE
            )
        )
        val group = UserGroupEntity.newInstance(
            authorities = listOf(Authority("AMY_PROJECT_VIEW")),
            description = "viewers",
            name = "viewers ${UUID.randomUUID()}"
        )
        userGroupRepo.insert(group)
        linkRepo.insert(GroupProjectLinkEntity.newInstance(amyProject = UUID.fromString(projectId), userGroup = group.id))
        membershipRepo.insert(UserGroupMembershipEntity.newInstance(user = userRepo.findOneOrNullByEmailAddress(EmailAddress(email))!!.id, userGroup = group.id))

    }


    private fun signInAs(email: String) {

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        loginPage.submitForm(email, VIEWER_PASSWORD)
        page.waitForURL("**/projects/$projectId")
        projectDashboardPage.assertOnPage()

    }


    private fun ageOf(key: String): Int = projectDashboardPage.daysOf(key).toInt()


    private fun searches() = fakeJira.requestsTo("/rest/api/3/search/jql").size


    private fun replaceStored(column: String, warning: Int, overdue: Int, critical: Int) {

        this.ageThresholdRepo.deleteByColumnNameAndAmyProject(column, UUID.fromString(projectId))
        store(column, warning, overdue, critical)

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


    companion object {

        const val VIEWER_PASSWORD = "a-viewer-password-123"

    }


}
