package org.maiaframework.showcase.testing.pages

import com.microsoft.playwright.Page
import org.maiaframework.webtesting.UrlHelper
import java.util.UUID


class CountryTripEditPage(
    page: Page,
    urlHelper: UrlHelper
) : AbstractSelectOptionsFormPage(
    page,
    urlHelper,
    "/country-trip/edit",
    "country_trip_edit"
) {


    fun navigateToTrip(id: UUID) {

        navigateToUrl("/country-trip/edit/$id")
        assertOnPage()

    }


}
