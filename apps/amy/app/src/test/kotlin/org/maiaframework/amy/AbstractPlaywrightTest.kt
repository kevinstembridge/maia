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
import org.maiaframework.amy.testing.pages.LoginPage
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


    protected fun `assert that the signed-in toolbar is hidden`() {

        PlaywrightAssertions.assertThat(button("User menu")).isHidden()

    }


}
