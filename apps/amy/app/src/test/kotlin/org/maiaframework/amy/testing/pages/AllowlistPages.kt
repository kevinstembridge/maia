package org.maiaframework.amy.testing.pages

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import org.maiaframework.webtesting.AbstractPage
import org.maiaframework.webtesting.PageExtensions.inputForField
import org.maiaframework.webtesting.UrlHelper


class AllowlistBlotterPage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/jira-project-allowlist-entry-blotter",
    "jira_project_allowlist_entry_blotter"
) {


    fun clickAddButton() {

        this.page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Add")).click()

    }


    fun assertGridShowsKey(jiraProjectKey: String) {

        assertThat(this.page.locator(".ag-cell[col-id='jiraProjectKey']").getByText(jiraProjectKey, com.microsoft.playwright.Locator.GetByTextOptions().setExact(true))).isVisible()

    }


}


class AllowlistCreatePage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/jira-project-allowlist-entry/create",
    "jira_project_allowlist_entry_create"
) {


    fun fillKey(jiraProjectKey: String) {

        this.page.inputForField("jiraProjectKey").fill(jiraProjectKey)

    }


    fun clickSubmitButton() {

        this.page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Submit")).click()

    }


    fun assertDuplicateMessageShown() {

        // The message appears once the field has been touched and the server has answered
        this.page.inputForField("jiraProjectKey").press("Tab")
        assertThat(this.page.locator("mat-error, [role='alert']")).containsText("already")

    }


}


class AllowlistViewPage(
    private val page: Page,
    urlHelper: UrlHelper
) : AbstractPage(
    page,
    urlHelper,
    "/jira-project-allowlist-entry/view",
    "jira_project_allowlist_entry_view"
) {


    fun assertShowsKey(jiraProjectKey: String) {

        assertThat(this.page.getByText(jiraProjectKey).first()).isVisible()

    }


}
