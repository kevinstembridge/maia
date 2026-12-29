package org.maiaframework.showcase.testing.pages

import com.microsoft.playwright.Page
import org.maiaframework.webtesting.UrlHelper
import java.util.UUID


class SubtypeLinkCityEditPage(
    page: Page,
    urlHelper: UrlHelper
) : AbstractSelectOptionsFormPage(
    page,
    urlHelper,
    "/subtype-link-city/edit",
    "subtype_link_city_edit"
) {


    fun navigateToCity(id: UUID) {

        navigateToUrl("/subtype-link-city/edit/$id")
        assertOnPage()

    }


}
