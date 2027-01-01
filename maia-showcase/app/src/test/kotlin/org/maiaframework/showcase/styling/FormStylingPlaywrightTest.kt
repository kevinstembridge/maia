package org.maiaframework.showcase.styling

import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractPlaywrightTest


/**
 * What text tests of the generated markup cannot show: that Maia's Default stylesheet reaches a generated form, and
 * that the two inputs of a timestamp are laid out as one field (docs/adr/0021).
 */
class FormStylingPlaywrightTest : AbstractPlaywrightTest() {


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
    fun `the Default stylesheet lays out a form, with the inputs of a timestamp side by side`() {

        `log in as admin user`()

        `navigate to the`(allFieldTypesCreatePage)

        allFieldTypesCreatePage.assertOnPage()

        // Only the Default stylesheet sets these.
        assertThat(allFieldTypesCreatePage.form).hasCSS("max-width", "576px")
        assertThat(allFieldTypesCreatePage.form.locator(".maia-form-actions")).hasCSS("display", "flex")

        val timestamp = allFieldTypesCreatePage.formField("some-instant")
        val inputs = timestamp.locator("mat-form-field")

        assertThat(inputs).hasCount(2)

        val date = inputs.nth(0).boundingBox()
        val time = inputs.nth(1).boundingBox()

        assertThat(time.y).isEqualTo(date.y)
        assertThat(time.x).isGreaterThanOrEqualTo(date.x + date.width)

        // Any other field is as wide as the form.
        val form = allFieldTypesCreatePage.form.boundingBox()
        val other = allFieldTypesCreatePage.formField("some-string").locator("mat-form-field").boundingBox()

        assertThat(other.width).isEqualTo(form.width)

    }


    @Test
    fun `the error of a field is shown below its input, once the field has been touched`() {

        `log in as admin user`()

        `navigate to the`(simpleCreatePage)

        simpleCreatePage.apply {
            assertOnPage()
            assertNoErrorIsShown()
            assertRequiredErrorIsShownBelowTheInput()
        }

    }


}
