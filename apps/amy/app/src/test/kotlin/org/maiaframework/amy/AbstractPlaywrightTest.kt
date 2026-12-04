package org.maiaframework.amy

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.Tracing
import com.microsoft.playwright.assertions.PlaywrightAssertions
import com.microsoft.playwright.options.AriaRole
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.maiaframework.amy.testing.pages.LoginPage
import org.maiaframework.amy.testing.pages.ProjectCreatePage
import org.maiaframework.amy.testing.pages.ProjectDashboardPage
import org.maiaframework.amy.testing.pages.ProjectSettingsPage
import org.maiaframework.amy.testing.pages.ProjectsPage
import org.maiaframework.webtesting.UrlHelper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.env.Environment
import java.nio.file.Paths


abstract class AbstractPlaywrightTest : AbstractBlackBoxTest() {


    private lateinit var playwright: Playwright


    private lateinit var browserContext: BrowserContext


    protected lateinit var page: Page


    protected lateinit var urlHelper: UrlHelper


    protected lateinit var loginPage: LoginPage


    protected lateinit var projectsPage: ProjectsPage


    protected lateinit var projectCreatePage: ProjectCreatePage


    protected lateinit var projectDashboardPage: ProjectDashboardPage


    protected lateinit var projectSettingsPage: ProjectSettingsPage


    @Autowired
    private lateinit var jdbcTemplate: org.springframework.jdbc.core.JdbcTemplate


    @Autowired
    private lateinit var env: Environment


    @BeforeAll
    fun initPlaywrightPage() {

        playwright = Playwright.create()
        val headless = System.getProperty("playwright.headless", "false").toBoolean()
        val browser = playwright.chromium().launch(BrowserType.LaunchOptions().setHeadless(headless))
        browserContext = browser.newContext(Browser.NewContextOptions().setLocale("en-US"))
        browserContext.tracing().start(Tracing.StartOptions().setSnapshots(true).setScreenshots(true))
        page = browserContext.newPage()
        urlHelper = UrlHelper(env)

        loginPage = LoginPage(page, urlHelper)
        projectsPage = ProjectsPage(page, urlHelper)
        projectCreatePage = ProjectCreatePage(page, urlHelper)
        projectDashboardPage = ProjectDashboardPage(page, urlHelper)
        projectSettingsPage = ProjectSettingsPage(page, urlHelper)

    }


    /** The database is shared by every test class, so each journey starts with no Amy projects (and so none of their admin groups). */
    @BeforeEach
    fun `start with no Amy projects`() {

        jdbcTemplate.update("truncate table amy.amy_project, amy.user_group cascade")
        // The truncate took the system administrators group (inserted by the V005 migration) with it; put it back
        jdbcTemplate.update(
            "insert into amy.user_group (authorities, created_timestamp, description, id, name, version) " +
                "values ('{AMY_SYSADMIN, MAIA_PROPS_READ, MAIA_PROPS_WRITE, MAIA_TOGGLES_READ, MAIA_TOGGLES_WRITE}', current_timestamp, " +
                "'Global administration and Maia''s operations dashboards.', gen_random_uuid(), 'System administrators', 1)"
        )
        jdbcTemplate.update(
            "insert into amy.user_group_membership (created_timestamp, id, user_id, user_group_id, version) " +
                "select current_timestamp, gen_random_uuid(), u.id, g.id, 1 from amy.user u, amy.user_group g " +
                "where u.email_address = 'sysadmin@amy.local' and g.name = 'System administrators'"
        )

    }


    protected fun `allowlist only`(vararg jiraProjectKeys: String) {

        jdbcTemplate.update("truncate table amy.jira_project_allowlist_entry")
        jiraProjectKeys.forEach {
            jdbcTemplate.update(
                "insert into amy.jira_project_allowlist_entry (created_timestamp, id, jira_project_key, version) values (now(), gen_random_uuid(), ?, 1)",
                it
            )
        }

    }


    @AfterAll
    fun destroyPlaywright() {

        browserContext.tracing().stop(Tracing.StopOptions().setPath(Paths.get("build/playwright-traces/${this.javaClass.simpleName}.zip")))
        playwright.close()

    }


    protected fun `sign in as the system admin`() {

        loginPage.submitForm(ADMIN_EMAIL, ADMIN_PASSWORD)

    }


    protected fun button(ariaLabel: String): Locator {

        return page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(ariaLabel))

    }


    protected fun menuItem(name: String): Locator {

        return page.getByRole(AriaRole.MENUITEM, Page.GetByRoleOptions().setName(name).setExact(true))

    }


    /**
     * The row of the Users grid for [email]. The grid pages its results and the shared test database holds many users,
     * so a row cannot be assumed to be on the first page: this filters the grid by the address through its own Email
     * filter first, which leaves that one row however many users exist.
     */
    protected fun userRow(email: String): Locator {

        val filter = page.locator(".ag-header-cell[col-id='emailAddress'] .ag-floating-filter-input input")
        filter.fill(email)

        val row = page.locator(".ag-row:has(.ag-cell[col-id='emailAddress']:text-is('$email'))").first()
        row.waitFor()
        return row

    }


    protected fun `assert that the signed-in toolbar is hidden`() {

        PlaywrightAssertions.assertThat(button("User menu")).isHidden()

    }


}
