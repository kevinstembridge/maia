package org.maiaframework.showcase.testing.pages

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import org.maiaframework.webtesting.AbstractPage
import org.maiaframework.webtesting.PageExtensions.inputForField
import org.maiaframework.webtesting.UrlHelper


/** What the forms that pick records of Selectable Entities have in common. Selects are found by their label. */
abstract class AbstractSelectOptionsFormPage(
    protected val page: Page,
    urlHelper: UrlHelper,
    pageUrl: String,
    pageTestId: String
) : AbstractPage(
    page,
    urlHelper,
    pageUrl,
    pageTestId
) {


    fun fillName(name: String) {

        page.inputForField("name").fill(name)

    }


    fun pick(label: String, optionText: String) {

        select(label).click()
        option(optionText).click()
        assertThat(options()).hasCount(0)

    }


    fun assertOptions(label: String, vararg expected: String) {

        select(label).click()
        assertThat(options()).hasText(expected)
        page.keyboard().press("Escape")
        assertThat(options()).hasCount(0)

    }


    fun assertSelected(label: String, optionText: String) {

        assertThat(select(label)).hasText(optionText)

    }


    fun assertNothingSelected(label: String) {

        assertThat(select(label)).hasText("")

    }


    fun assertDisabled(label: String) {

        assertThat(select(label)).isDisabled()

    }


    fun assertEnabled(label: String) {

        assertThat(select(label)).isEnabled()

    }


    fun assertReadOnly(label: String, value: String) {

        val row = page.locator(".maia-detail-row").filter(Locator.FilterOptions().setHasText(label))
        assertThat(row.locator(".maia-detail-value")).hasText(value)
        assertThat(select(label)).hasCount(0)

    }


    fun assertError(label: String, message: String) {

        assertThat(formField(label).locator("mat-error")).hasText(message)

    }


    fun assertNoError(label: String) {

        assertThat(formField(label).locator("mat-error")).hasCount(0)

    }


    fun clickSubmitButton() {

        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Submit")).click()

    }


    protected fun select(label: String): Locator =
        page.getByRole(AriaRole.COMBOBOX, Page.GetByRoleOptions().setName(label))


    private fun formField(label: String): Locator =
        page.locator("mat-form-field").filter(Locator.FilterOptions().setHas(select(label)))


    private fun options(): Locator = page.getByRole(AriaRole.OPTION)


    private fun option(text: String): Locator =
        page.getByRole(AriaRole.OPTION, Page.GetByRoleOptions().setName(text).setExact(true))


}
