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


    fun assertNewProjectIsDisabledBecauseTheAllowlistIsEmpty() {

        assertThat(this.page.getByTestId("new-project")).isDisabled()
        assertThat(this.page.getByTestId("allowlist-empty")).containsText("No Jira projects have been approved")

    }


    fun clickApproveAJiraProjectLink() {

        this.page.getByText("Approve a Jira project").click()

    }


    fun clickNewProject() {

        this.page.getByTestId("new-project").click()

    }


    /** The friendly page for a user who reaches no project: New project, and who to ask for access. */
    fun assertShowsFriendlyEmptyPage() {

        assertThat(this.page.getByTestId("no-projects")).containsText("ask a system admin to add you to a group")
        assertThat(this.page.getByTestId("new-project")).isVisible()

    }


    /** The row for a project, which says whether the user may administer it. */
    fun assertListsProject(name: String, canAdmin: Boolean) {

        val row = this.page.locator("[data-testid=project-row]", Page.LocatorOptions().setHasText(name))
        assertThat(row).hasAttribute("data-can-admin", canAdmin.toString())

    }


    fun assertListsProjects(count: Int) {

        assertThat(this.page.getByTestId("project-row")).hasCount(count)

    }


}
