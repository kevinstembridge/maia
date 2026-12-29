package org.maiaframework.showcase.testing.pages

import com.microsoft.playwright.Page
import org.maiaframework.webtesting.UrlHelper
import java.util.UUID


class AirportVisitEditPage(
    page: Page,
    urlHelper: UrlHelper
) : AbstractSelectOptionsFormPage(
    page,
    urlHelper,
    "/airport-visit/edit",
    "airport_visit_edit"
) {


    fun navigateToVisit(id: UUID) {

        navigateToUrl("/airport-visit/edit/$id")
        assertOnPage()

    }


}
