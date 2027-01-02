package org.maiaframework.showcase.testing.pages

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import org.maiaframework.webtesting.AbstractPage
import org.maiaframework.webtesting.UrlHelper


class PropsDashboardPage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/props-dashboard",
    "props_dashboard"
) {


    /**
     * Navigates to the dashboard by clicking its menu item, as a user would.
     */
    fun navigateViaMenu() {

        this.page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Example icon-button with a menu")).click()
        this.page.getByRole(AriaRole.MENUITEM, Page.GetByRoleOptions().setName("Props Dashboard")).click()
        assertOnPage()

    }


    fun card(propertyName: String): Locator = this.page.getByTestId("property-card-$propertyName")


    fun assertCardIsOverridden(propertyName: String, value: String) {

        assertNoActionFailed(card(propertyName))
        assertThat(card(propertyName).locator(".maia-prop-badge.maia-status--overridden")).isVisible()
        assertThat(card(propertyName).locator(".maia-prop-value")).hasText(value)

    }


    /** Waits for the [expected] element, and fails with the page's own message if that is what appears instead. */
    private fun assertNoActionFailed(expected: Locator) {

        val actionError = this.page.getByTestId("props-action-error")
        assertThat(expected.or(actionError).first()).isVisible()
        if (actionError.isVisible) {
            throw AssertionError("The page reported: ${actionError.textContent()}")
        }

    }


    fun assertCardIsAbsent(propertyName: String) {

        assertThat(card(propertyName)).hasCount(0)

    }


    fun clickAddOverride() {

        this.page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Add override")).click()

    }


    fun clickEdit(propertyName: String) {

        card(propertyName).getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Edit $propertyName")).click()

    }


    fun clickRemove(propertyName: String) {

        card(propertyName).getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Remove $propertyName")).click()

    }


    fun fillOverrideForm(propertyName: String?, value: String, comment: String, reviewDate: String) {

        val dialog = focusedDialog()
        propertyName?.let { dialog.getByLabel("Property name").fill(it) }
        dialog.getByLabel("Value").fill(value)
        dialog.getByLabel("Comment (optional)").fill(comment)
        dialog.getByLabel("Review date (optional)").fill(reviewDate)

    }


    fun assertPropertyNameIsReadOnly() {

        assertThat(dialog().getByLabel("Property name")).not().isEditable()

    }


    fun submitOverrideForm() {

        dialog().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Submit")).click()
        assertThat(dialog()).not().isVisible()

    }


    fun assertSubmitIsDisabled() {

        assertThat(dialog().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Submit"))).isDisabled()

    }


    fun cancelDialog() {

        dialog().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Cancel")).click()
        assertThat(dialog()).not().isVisible()

    }


    fun confirmRemove(comment: String) {

        focusedDialog().getByLabel("Comment (optional)").fill(comment)
        dialog().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Remove").setExact(true)).click()
        assertThat(dialog()).not().isVisible()

    }


    /**
     * A dialog moves the focus to its first field a moment after it opens. Text typed into another field before that can
     * end up in the first one.
     */
    private fun focusedDialog(): Locator {

        assertThat(dialog().locator(":focus")).hasCount(1)
        return dialog()

    }


    private fun dialog() = this.page.getByRole(AriaRole.DIALOG)


}
