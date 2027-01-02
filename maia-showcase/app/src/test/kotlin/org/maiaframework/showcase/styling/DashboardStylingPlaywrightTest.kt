package org.maiaframework.showcase.styling

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.domain.auth.Authority as DomainAuthority
import org.maiaframework.showcase.AbstractPlaywrightTest
import org.maiaframework.showcase.Authority
import org.maiaframework.showcase.testing.fixtures.UserFixture


/**
 * That the Default stylesheet of a dashboard library reaches its components, and that an ordinary rule or a status
 * variable of the application overrides it (docs/dashboard-styling.md).
 */
class DashboardStylingPlaywrightTest : AbstractPlaywrightTest() {


    private lateinit var togglesReaderUser: UserFixture


    @BeforeAll
    fun setUp() {

        togglesReaderUser = fixtures.aUser(
            loginMailVerified = true,
            { it.copy(authorities = listOf(DomainAuthority(Authority.MAIA_TOGGLES_READ.name))) }
        )

        fixtures.resetDatabaseState()

    }


    @BeforeEach
    fun logOut() {

        homePage.tryToNavigateToMe()
        `logout current user`()

    }


    @Test
    fun `the application's rules and status colours win over the Default stylesheet of a dashboard`() {

        `log in user`(togglesReaderUser)
        togglesDashboardPage.navigateViaMenu()

        val tile = page.locator(".maia-toggles-tile.maia-status--overdue")
        val dot = tile.locator(".maia-toggle-status-dot")
        val accent = page.locator(".maia-toggle-card.maia-status--overdue .maia-toggle-accent").first()

        // Only the Default stylesheet sets these.
        assertThat(tile).hasCSS("display", "flex")
        assertThat(tile).hasCSS("border-top-left-radius", "8px")
        assertThat(dot).hasCSS("background-color", "rgb(211, 47, 47)")
        assertThat(accent).hasCSS("background-color", "rgb(211, 47, 47)")

        // The selector has no specificity, so only the cascade layer of the defaults lets it win.
        page.addStyleTag(
            Page.AddStyleTagOptions().setContent(
                ":root { --maia-status-overdue: rgb(1, 2, 3) } :where(.maia-toggles-tile) { border-radius: 3px }"
            )
        )

        assertThat(tile).hasCSS("border-top-left-radius", "3px")
        assertThat(dot).hasCSS("background-color", "rgb(1, 2, 3)")
        assertThat(accent).hasCSS("background-color", "rgb(1, 2, 3)")
        assertThat(tile).hasCSS("display", "flex")

    }


}
