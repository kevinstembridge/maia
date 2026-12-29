package org.maiaframework.showcase.testing.pages

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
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


    fun assertReadOnly(label: String, value: String) {

        val row = page.locator(".detail-row").filter(Locator.FilterOptions().setHasText(label))
        assertThat(row.locator(".detail-value")).hasText(value)
        assertThat(select(label)).hasCount(0)

    }


}
