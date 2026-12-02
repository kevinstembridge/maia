package org.maiaframework.amy.login

import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.amy.AbstractPlaywrightTest


class SignInPlaywrightTest : AbstractPlaywrightTest() {


    @Test
    fun `the system admin signs in, uses the shell and signs out`() {

        // Opening a protected page while signed out redirects to the login page
        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()

        // A wrong password shows a clear message and stays on the login page
        loginPage.submitForm(ADMIN_EMAIL, "not-the-password")
        loginPage.assertBadCredentialsMessageShown()
        loginPage.assertOnPage()

        // The right password returns the user to the page they asked for
        `sign in as the system admin`()
        projectsPage.assertOnPage()
        projectsPage.assertShowsNoProjects()

        // The main menu has Projects
        button("Main menu").click()
        assertThat(menuItem("Projects")).isVisible()
        page.keyboard().press("Escape")

        // The user menu offers My permissions, which lists the system admin authority
        button("User menu").click()
        assertThat(menuItem("Sign out")).isVisible()
        menuItem("My permissions").click()
        assertThat(page.getByTestId("my-permissions")).containsText("AMY_SYSADMIN")
        page.getByRole(com.microsoft.playwright.options.AriaRole.BUTTON,
            com.microsoft.playwright.Page.GetByRoleOptions().setName("Close")).click()

        // Signing out returns to the login page, and protected pages are refused again
        button("User menu").click()
        menuItem("Sign out").click()
        loginPage.assertOnPage()
        `assert that the signed-in toolbar is hidden`()

        projectsPage.tryToNavigateToMe()
        loginPage.assertOnPage()

    }


}
