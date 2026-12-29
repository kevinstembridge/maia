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
)
