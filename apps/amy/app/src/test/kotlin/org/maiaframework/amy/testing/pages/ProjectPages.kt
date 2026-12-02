package org.maiaframework.amy.testing.pages

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import org.maiaframework.webtesting.AbstractPage
import org.maiaframework.webtesting.PageExtensions.inputForField
import org.maiaframework.webtesting.UrlHelper


class ProjectCreatePage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/projects/new",
    "project_create"
) {


    fun fillName(name: String) {

        this.page.inputForField("name").fill(name)

    }


    fun chooseJiraProject(key: String) {

        pick("jiraProjectKeys", key)
        this.page.keyboard().press("Escape")

    }


    fun chooseBoard(name: String) {

        pick("boardId", name)

    }


    fun chooseDoneColumn(name: String) {

        pick("doneColumn", name)

    }


    fun assertStartColumnIs(name: String) {

        assertThat(this.page.locator("mat-select#startColumn")).containsText(name)

    }


    fun assertIssuesInScope(count: Int) {

        assertThat(this.page.getByTestId("issues-in-scope")).hasText(count.toString())

    }


    fun assertSectionDisabled(field: String) {

        assertThat(this.page.locator("mat-select#$field")).hasAttribute("aria-disabled", "true")

    }


    fun clickSave() {

        this.page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Save")).click()

    }


    private fun pick(field: String, optionText: String) {

        this.page.locator("mat-select#$field").click()
        this.page.getByRole(AriaRole.OPTION, Page.GetByRoleOptions().setName(optionText).setExact(true)).click()

    }


}


class ProjectDashboardPage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/projects",
    "project_dashboard"
) {


    fun assertShowsProject(name: String) {

        assertThat(this.page.getByTestId("project-name")).hasText(name)

    }


}
