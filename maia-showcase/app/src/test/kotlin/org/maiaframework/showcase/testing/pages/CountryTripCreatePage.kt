package org.maiaframework.showcase.testing.pages

import com.microsoft.playwright.Page
import org.maiaframework.webtesting.UrlHelper


class CountryTripCreatePage(
    page: Page,
    urlHelper: UrlHelper
) : AbstractSelectOptionsFormPage(
    page,
    urlHelper,
    "/country-trip/create",
    "country_trip_create"
)
