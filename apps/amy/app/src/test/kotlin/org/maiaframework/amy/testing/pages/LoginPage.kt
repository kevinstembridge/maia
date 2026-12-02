package org.maiaframework.amy.testing.pages

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.maiaframework.webtesting.AbstractPage
import org.maiaframework.webtesting.PageExtensions.inputForField
import org.maiaframework.webtesting.UrlHelper


class LoginPage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/login",
    "login_page"
) {


    private val emailAddressInput = this.page.inputForField("emailAddress")


    private val passwordInput = this.page.inputForField("password")


    fun submitForm(emailAddress: String, password: String) {

        this.emailAddressInput.clear()
        this.emailAddressInput.fill(emailAddress)

        this.passwordInput.clear()
        this.passwordInput.fill(password)

        this.passwordInput.press("Enter")

    }


    fun assertBadCredentialsMessageShown() {

        assertThat(this.page.getByRole(com.microsoft.playwright.options.AriaRole.ALERT))
            .containsText("Incorrect email address or password.")

    }


}
