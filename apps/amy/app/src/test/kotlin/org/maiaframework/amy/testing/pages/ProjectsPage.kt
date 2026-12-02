package org.maiaframework.amy.testing.pages

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.maiaframework.webtesting.AbstractPage
import org.maiaframework.webtesting.UrlHelper


class ProjectsPage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/projects",
    "projects_page"
) {


    fun assertShowsNoProjects() {

        assertThat(this.page.getByText("There are no projects yet.")).isVisible()

    }


}
