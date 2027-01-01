package org.maiaframework.showcase.testing.pages

import com.microsoft.playwright.Locator
import org.maiaframework.webtesting.PageExtensions.inputForField
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.WaitForSelectorState
import com.microsoft.playwright.options.AriaRole
import org.maiaframework.webtesting.AbstractPage
import org.maiaframework.webtesting.UrlHelper


class LeftManyCreatePage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/left-many/create",
    "left_many_create"
) {


    fun fillCreateForm(
        someInt: String = "42",
        someString: String = "testleft",
    ) {
        page.inputForField("someInt").fill(someInt)
        page.inputForField("someString").fill(someString)
    }


    /** The wrapper of a field, found by the classes of the Styling contract. */
    fun formField(name: String): Locator = page.locator(".maia-form-field--$name")


    fun clickAddRightEntityButton() {

        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Add Right Entities"))
            .click()

    }


    fun searchAndSelectRightEntityInMiniForm(searchTerm: String) {

        page.locator(".maia-join-mini-form input[placeholder='Search Right Entities...']").fill(searchTerm)
        val option = page.locator("mat-option").filter(Locator.FilterOptions().setHasText(searchTerm))
        option.waitFor()
        option.evaluate("el => el.click()")

    }


    fun clickConfirmAddInMiniForm() {

        val addButton = page.locator(".maia-join-mini-form button[type='button']").filter(Locator.FilterOptions().setHasText("Add"))
        addButton.click()

        // Confirming collapses the mini form, which moves everything below it (e.g. the Submit button).
        // Wait for that so the next click doesn't target the pre-collapse layout.
        addButton.waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN))

    }


    fun clickAddRightJoinEntityButton() {

        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Add Right Entities"))
            .click()

    }


    fun searchAndSelectRightJoinEntityInMiniForm(searchTerm: String) {

        page.locator(".maia-join-mini-form input[placeholder='Search Right Entities...']").fill(searchTerm)
        val option = page.locator("mat-option").filter(Locator.FilterOptions().setHasText(searchTerm))
        option.waitFor()
        option.evaluate("el => el.click()")

    }


    fun clickConfirmAddRightJoinInMiniForm() {

        val addButton = page.locator(".maia-join-mini-form button[type='button']").filter(Locator.FilterOptions().setHasText("Add"))
        addButton.click()

        // Confirming collapses the mini form, which moves everything below it (e.g. the Submit button).
        // Wait for that so the next click doesn't target the pre-collapse layout.
        addButton.waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN))

    }


    fun clickSubmitButton() {
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Submit"))
            .click(Locator.ClickOptions().setForce(true))
    }


}
