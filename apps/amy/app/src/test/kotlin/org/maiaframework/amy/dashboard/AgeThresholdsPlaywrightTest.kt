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


/** The Ageing card's Age Thresholds dialog, against the fake Jira's edge-case board (plotted columns To Do, Doing and Review). */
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
            """{"name":"Thresholds one","jiraFilterId":"30001","boardId":2,"startColumn":"Doing","doneColumn":"Done"}"""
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
            assertThat(ageThresholdColumns()).containsExactly("To Do", "Doing", "Review")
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

            assertThat(ageThresholdColumns()).containsExactly("To Do", "Doing", "Review")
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
            assertThat(ageThresholdColumns()).containsExactly("To Do", "Doing", "Review")
            assertThat(ageThresholdValues("Doing")).containsExactly("2", "4", "6")
            assertThat(page.locator("[data-testid='age-thresholds-dialog'] input").count()).isZero()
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
            .containsExactlyInAnyOrder("To Do", "Doing", "Review")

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
