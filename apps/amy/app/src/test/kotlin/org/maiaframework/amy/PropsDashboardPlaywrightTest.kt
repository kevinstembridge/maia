package org.maiaframework.amy

import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.maiaframework.amy.testing.pages.PropsDashboardPage
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.UUID


/** The properties dashboard in the Admin menu: the seeded admin changes and removes an override, anyone else never sees it. */
class PropsDashboardPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var userRepo: UserRepo

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder


    @AfterEach
    fun signOut() {

        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()

    }


    @Test
    fun `the seeded admin opens Properties from the menu, sets an override and removes it`() {

        val propsDashboardPage = PropsDashboardPage(page, urlHelper)

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()
        projectsPage.assertOnPage()

        propsDashboardPage.navigateViaMenu()

        val propertyName = "playwright.test.property"
        propsDashboardPage.apply {
            clickAddOverride()
            fillOverrideForm(propertyName, value = "first", comment = "Added by the Playwright test", reviewDate = "01/15/2030")
            submitOverrideForm()
            assertCardIsOverridden(propertyName, "first")

            clickRemove(propertyName)
            confirmRemove("Removed by the Playwright test")
            assertCardIsAbsent(propertyName)
        }

    }


    @Test
    fun `a user without the properties authority sees no Properties item and is refused at the address`() {

        val email = "no-props-${UUID.randomUUID().toString().take(6)}@amy.test"
        userRepo.insert(
            UserEntity.newInstance(
                authorities = listOf(Authority("MAIA_TOGGLES_READ")),
                emailAddress = EmailAddress(email),
                inviteExpiresTimestamp = null,
                encryptedPassword = passwordEncoder.encode("a-playwright-password-123"),
                name = "Nora Noprops",
                state = UserState.ACTIVE
            )
        )

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        loginPage.submitForm(email, "a-playwright-password-123")
        projectsPage.assertOnPage()

        button("Main menu").click()
        assertThat(menuItem("Projects")).isVisible()
        assertThat(menuItem("Properties")).hasCount(0)
        page.keyboard().press("Escape")

        val propsDashboardPage = PropsDashboardPage(page, urlHelper)
        propsDashboardPage.tryToNavigateToMe()
        projectsPage.assertOnPage()
        propsDashboardPage.assertNotOnPage()

    }


}
