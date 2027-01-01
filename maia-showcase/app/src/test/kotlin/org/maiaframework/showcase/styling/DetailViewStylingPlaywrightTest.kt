package org.maiaframework.showcase.styling

import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractPlaywrightTest


/**
 * What text tests of the generated markup cannot show: that Maia's Default stylesheet reaches a generated component,
 * and that an ordinary rule of the application overrides it (docs/adr/0021).
 */
class DetailViewStylingPlaywrightTest : AbstractPlaywrightTest() {


    @BeforeAll
    fun setUp() {

        initAdminUserFixture()

        fixtures.resetDatabaseState()

        // Simple entities are not covered by resetDatabaseState(), truncate separately
        jdbcOps.update("truncate maia.simple cascade")

    }


    @BeforeEach
    fun logOut() {

        `log out`()

    }


    @Test
    fun `the application's rules win over the Default stylesheet, which styles the rest`() {

        `log in as admin user`()

        `navigate to the`(simpleBlotterPage)

        simpleBlotterPage.clickAddButton()

        simpleCreatePage.apply {
            assertOnPage()
            fillCreateForm(someString = "styled-string")
            clickSubmitButton()
        }

        simpleViewPage.assertOnPage()

        val row = simpleViewPage.detailRow("some-string")
        val label = row.locator(".maia-detail-label")

        assertThat(row.locator(".maia-detail-value")).hasText("styled-string")

        // Only the Default stylesheet sets this.
        assertThat(row).hasCSS("display", "grid")

        // The Default stylesheet says uppercase. The Showcase overrides it with a selector of no specificity.
        assertThat(label).hasCSS("text-transform", "none")

    }


    @Test
    fun `the buttons of a page are between the title and the content, for the eye and for the Tab key`() {

        `log in as admin user`()

        `navigate to the`(simpleBlotterPage)

        simpleBlotterPage.clickAddButton()

        simpleCreatePage.apply {
            assertOnPage()
            fillCreateForm(someString = "framed-string")
            clickSubmitButton()
        }

        simpleViewPage.assertOnPage()

        assertThat(simpleViewPage.title).hasCSS("border-bottom-width", "2px")

        val title = simpleViewPage.title.boundingBox()
        val actions = simpleViewPage.actions.boundingBox()
        val content = simpleViewPage.content.boundingBox()

        assertThat(actions.y).isGreaterThanOrEqualTo(title.y + title.height)
        assertThat(content.y).isGreaterThanOrEqualTo(actions.y + actions.height)

        // DOCUMENT_POSITION_FOLLOWING: the content comes after the actions in the markup.
        assertThat(simpleViewPage.actions.evaluate("a => a.compareDocumentPosition(a.parentElement.querySelector('.maia-page-content'))"))
            .isEqualTo(4)

    }


}
