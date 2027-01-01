package org.maiaframework.showcase.styling

import com.microsoft.playwright.Locator
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractPlaywrightTest
import org.maiaframework.webtesting.AbstractPage


/**
 * What text tests of the generated markup cannot show: that with Maia's Default stylesheet a blotter fills the window
 * below the header of the application, and that only its rows scroll.
 */
class BlotterStylingPlaywrightTest : AbstractPlaywrightTest() {


    @BeforeAll
    fun setUp() {

        initAdminUserFixture()

        fixtures.resetDatabaseState()

    }


    @BeforeEach
    fun logOut() {

        `log out`()

    }


    @Test
    fun `a blotter with an Add button fills the window and the page does not scroll`() {

        `assert that the blotter fills the window`(simpleBlotterPage, hasToolbar = true)

    }


    @Test
    fun `a client-side blotter with a Refresh button fills the window and the page does not scroll`() {

        `assert that the blotter fills the window`(bravoHzBlotterPage, hasToolbar = true)

    }


    @Test
    fun `a blotter without a toolbar fills the window and the page does not scroll`() {

        `assert that the blotter fills the window`(userGroupMembershipBlotterPage, hasToolbar = false)

    }


    @Test
    fun `in a low window the grid keeps a usable height and the page scrolls instead`() {

        `log in as admin user`()

        val viewport = page.viewportSize()

        try {

            page.setViewportSize(viewport.width, 300)

            `navigate to the`(simpleBlotterPage)

            assertThat(grid()).hasCSS("height", "320px")
            assertThat(hiddenHeight()).isGreaterThan(0)

        } finally {
            page.setViewportSize(viewport.width, viewport.height)
        }

    }


    private fun `assert that the blotter fills the window`(blotterPage: AbstractPage, hasToolbar: Boolean) {

        `log in as admin user`()

        `navigate to the`(blotterPage)

        assertThat(grid().locator(".ag-header").first()).isVisible()
        assertThat(page.locator(".maia-blotter-toolbar")).hasCount(if (hasToolbar) 1 else 0)

        assertThat(hiddenHeight()).describedAs("height the user has to scroll to see").isEqualTo(0)

        val box = grid().boundingBox()
        val gapBelow = page.viewportSize().height - (box.y + box.height)

        assertThat(gapBelow).describedAs("gap below the grid").isBetween(0.0, 24.0)

        // The rows are inside the grid, so the grid itself must be as high as its element.
        assertThat(grid().locator(".ag-root-wrapper").boundingBox().height).isEqualTo(box.height)

    }


    private fun grid(): Locator = page.locator(".maia-blotter > .maia-blotter-grid")


    /** The Showcase scrolls in its `main` element, not in the document. Neither may scroll. */
    private fun hiddenHeight(): Int = page.evaluate(
        "() => [document.documentElement, document.querySelector('main')].reduce((sum, e) => sum + e.scrollHeight - e.clientHeight, 0)"
    ) as Int


}
