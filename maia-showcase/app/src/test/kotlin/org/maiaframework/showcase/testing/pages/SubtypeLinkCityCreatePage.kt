package org.maiaframework.showcase.testing.pages

import com.microsoft.playwright.Page
import org.maiaframework.webtesting.UrlHelper


class SubtypeLinkCityCreatePage(
    page: Page,
    urlHelper: UrlHelper
) : AbstractSelectOptionsFormPage(
    page,
    urlHelper,
    "/subtype-link-city/create",
    "subtype_link_city_create"
) {


    /** The City has no view page to go to, so the response is what shows that it was created. */
    fun submitSuccessfully() {

        val response = page.waitForResponse("**/api/subtype-link-city/create") { clickSubmitButton() }

        check(response.ok()) { "The City was not created: ${response.status()} ${response.text()}" }

    }


}
