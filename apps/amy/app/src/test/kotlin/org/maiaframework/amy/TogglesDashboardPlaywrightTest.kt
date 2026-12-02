package org.maiaframework.amy

import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.testing.pages.TogglesDashboardPage
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.maiaframework.toggles.FeatureName
import org.maiaframework.toggles.FeatureToggleEntity
import org.maiaframework.toggles.FeatureToggleRepo
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.UUID


/** The feature toggles dashboard in the Admin menu: the seeded admin sees the empty state and changes a toggle, anyone else never sees it. */
class TogglesDashboardPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    private lateinit var toggleRepo: FeatureToggleRepo

    @Autowired
    private lateinit var jdbc: JdbcTemplate


    @AfterEach
    fun signOut() {

        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()

    }


    @Test
    fun `the seeded admin sees a friendly empty state when amy has no toggles`() {

        jdbc.update("delete from toggles.feature_toggle")

        val togglesDashboardPage = TogglesDashboardPage(page, urlHelper)

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()
        projectsPage.assertOnPage()

        togglesDashboardPage.navigateViaMenu()
        togglesDashboardPage.assertEmptyStateShown()

    }


    @Test
    fun `the seeded admin opens Feature toggles from the menu and changes a toggle`() {

        // amy registers no toggles of its own, so the test puts one in the table the dashboard reads
        val featureName = "PlaywrightFeature${UUID.randomUUID().toString().take(6)}"
        toggleRepo.insert(
            FeatureToggleEntity.newInstance(
                activationStrategies = emptyList(), attributes = mapOf("owner" to "test"), comment = null, contactPerson = null, description = null,
                enabled = false, featureName = FeatureName(featureName), infoLink = null, lastModifiedByUsername = "test", reviewDate = null, ticketKey = null
            )
        )

        val togglesDashboardPage = TogglesDashboardPage(page, urlHelper)

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()
        projectsPage.assertOnPage()

        togglesDashboardPage.navigateViaMenu()
        togglesDashboardPage.assertCardIsDisabled(featureName)

        togglesDashboardPage.enable(featureName, "Switched on by the Playwright test")
        togglesDashboardPage.assertCardIsEnabled(featureName)
        togglesDashboardPage.assertLastComment(featureName, "Switched on by the Playwright test")

    }


    @Test
    fun `a user without the toggles authority sees no Feature toggles item and is refused at the address`() {

        val email = "no-toggles-${UUID.randomUUID().toString().take(6)}@amy.test"
        userRepo.insert(
            UserEntity.newInstance(
                authorities = listOf(Authority("MAIA_PROPS_READ")),
                emailAddress = EmailAddress(email),
                inviteExpiresTimestamp = null,
                encryptedPassword = passwordEncoder.encode("a-playwright-password-123"),
                name = "Tom Notoggles",
                state = UserState.ACTIVE
            )
        )

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        loginPage.submitForm(email, "a-playwright-password-123")
        projectsPage.assertOnPage()

        button("Main menu").click()
        assertThat(menuItem("Projects")).isVisible()
        assertThat(menuItem("Properties")).isVisible()
        assertThat(menuItem("Feature toggles")).hasCount(0)
        page.keyboard().press("Escape")

        val togglesDashboardPage = TogglesDashboardPage(page, urlHelper)
        togglesDashboardPage.tryToNavigateToMe()
        projectsPage.assertOnPage()
        togglesDashboardPage.assertNotOnPage()

    }


}
