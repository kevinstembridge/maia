package org.maiaframework.amy.allowlist

import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.maiaframework.amy.user.UserEntity
import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.maiaframework.domain.auth.Authority
import org.maiaframework.domain.contact.EmailAddress
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder
import org.maiaframework.amy.AbstractPlaywrightTest
import org.maiaframework.amy.testing.pages.AllowlistBlotterPage
import org.maiaframework.amy.testing.pages.AllowlistCreatePage
import org.maiaframework.amy.testing.pages.AllowlistViewPage


class AllowlistPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var userRepo: UserRepo


    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder


    @BeforeAll
    fun createOrdinaryUser() {

        if (this.userRepo.findOneOrNullByEmailAddress(EmailAddress(ORDINARY_EMAIL)) == null) {
            this.userRepo.insert(
                UserEntity.newInstance(
                    authorities = listOf(Authority("AMY_PROJECT_VIEW")),
                    emailAddress = EmailAddress(ORDINARY_EMAIL),
                    inviteExpiresTimestamp = null,
                    encryptedPassword = this.passwordEncoder.encode(ORDINARY_PASSWORD),
                    name = "Ordinary User",
                    state = UserState.ACTIVE
                )
            )
        }

    }


    @AfterEach
    fun signOut() {

        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()

    }


    @Test
    fun `the system admin adds an allowlist entry from the Admin menu and sees it in the grid`() {

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        `sign in as the system admin`()
        projectsPage.assertOnPage()

        val blotterPage = AllowlistBlotterPage(page, urlHelper)
        val createPage = AllowlistCreatePage(page, urlHelper)
        val viewPage = AllowlistViewPage(page, urlHelper)

        button("Main menu").click()
        assertThat(page.getByTestId("admin-menu-section")).isVisible()
        menuItem("Jira projects").click()
        blotterPage.assertOnPage()

        blotterPage.clickAddButton()
        createPage.assertOnPage()
        createPage.fillKey("JOURNEY")
        createPage.clickSubmitButton()

        // Saving lands on the new entry's page; the Admin menu leads back to the grid, which lists it
        viewPage.assertOnPage()
        viewPage.assertShowsKey("JOURNEY")

        button("Main menu").click()
        menuItem("Jira projects").click()
        blotterPage.assertOnPage()
        blotterPage.assertGridShowsKey("JOURNEY")

        // Adding the same key again is refused with a clear message
        blotterPage.clickAddButton()
        createPage.assertOnPage()
        createPage.fillKey("JOURNEY")
        createPage.assertDuplicateMessageShown()

    }


    @Test
    fun `a user without the system admin authority does not see the Admin menu section`() {

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()
        loginPage.submitForm(ORDINARY_EMAIL, ORDINARY_PASSWORD)
        projectsPage.assertOnPage()

        button("Main menu").click()
        assertThat(menuItem("Projects")).isVisible()
        assertThat(page.getByTestId("admin-menu-section")).hasCount(0)

        // Typing an admin URL by hand does not get past the route guard either
        page.keyboard().press("Escape")
        page.navigate(urlHelper.url("/jira-project-allowlist-entry-blotter"))
        assertThat(page.getByTestId("admin-menu-section")).hasCount(0)
        assertThat(page.locator("[data-page-id='jira_project_allowlist_entry_blotter']")).hasCount(0)

    }


    companion object {

        const val ORDINARY_EMAIL = "ordinary-ui@amy.test"
        const val ORDINARY_PASSWORD = "an-ordinary-password-123"

    }


}
