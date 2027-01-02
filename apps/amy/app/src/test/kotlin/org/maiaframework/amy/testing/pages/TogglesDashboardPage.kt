package org.maiaframework.amy.testing.pages

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import org.maiaframework.webtesting.AbstractPage
import org.maiaframework.webtesting.UrlHelper


class TogglesDashboardPage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/toggles",
    "toggles"
) {


    /** Opens the dashboard from the Admin section of the main menu, as a user would. */
    fun navigateViaMenu() {

        this.page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Main menu")).click()
        this.page.getByRole(AriaRole.MENUITEM, Page.GetByRoleOptions().setName("Feature toggles").setExact(true)).click()
        assertOnPage()

    }


    fun card(featureName: String): Locator = this.page.getByTestId("toggle-card-$featureName")


    fun assertEmptyStateShown() {

        assertThat(this.page.getByTestId("toggles-empty-state")).isVisible()
        assertThat(this.page.getByTestId("toggles-empty-state")).containsText("No feature toggles yet")

    }


    fun assertCardIsDisabled(featureName: String) {

        assertThat(card(featureName).locator(".maia-toggle-badge.maia-status--disabled")).isVisible()

    }


    fun assertCardIsEnabled(featureName: String) {

        assertThat(card(featureName).locator(".maia-toggle-badge.maia-status--enabled")).isVisible()

    }


    fun enable(featureName: String, comment: String) {

        card(featureName).getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Enable $featureName")).click()
        val dialog = this.page.getByRole(AriaRole.DIALOG)
        dialog.getByLabel("Comment (optional)").fill(comment)
        dialog.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Enable").setExact(true)).click()
        assertThat(dialog).not().isVisible()

    }


    fun assertLastComment(featureName: String, comment: String) {

        assertThat(card(featureName)).containsText(comment)

    }


}
