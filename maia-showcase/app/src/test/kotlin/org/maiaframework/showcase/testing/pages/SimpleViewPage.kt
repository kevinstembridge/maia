package org.maiaframework.showcase.testing.pages

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import org.maiaframework.webtesting.AbstractPage
import org.maiaframework.webtesting.UrlHelper

class SimpleViewPage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/simple/view",
    "simple_view"
) {


    val title: Locator = page.locator(".maia-page > .maia-page-title")


    val actions: Locator = page.locator(".maia-page > .maia-page-actions")


    val content: Locator = page.locator(".maia-page > .maia-page-content")


    fun assertEditButtonIsVisible() {
        assertThat(editButton()).isVisible()
    }


    fun clickEditButton() {
        editButton().click()
    }


    fun assertShowsText(text: String) {
        assertThat(page.getByText(text, Page.GetByTextOptions().setExact(true))).isVisible()
    }


    /** The label and value of a field, found by the classes of the Styling contract. */
    fun detailRow(fieldName: String): Locator = page.locator(".maia-detail-view--simple > .maia-detail-row--$fieldName")


    private fun editButton() =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Edit"))


}
