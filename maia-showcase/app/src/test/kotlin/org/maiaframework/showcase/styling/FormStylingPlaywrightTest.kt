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


    @Test
    fun `the form of a dialog is as wide as the dialog allows, whatever the width of a form on a page`() {

        `log in as admin user`()

        `navigate to the`(dialogFormPage)

        dialogFormPage.openFeedbackDialog()

        // On a page, the form is centred, with a maximum width.
        assertThat(dialogFormPage.dialogForm).hasCSS("max-width", "none")
        assertThat(dialogFormPage.dialogForm).hasCSS("margin-left", "0px")

        // offsetWidth, because the dialog is scaled while it opens.
        val formWidth = dialogFormPage.dialogForm.evaluate("e => e.offsetWidth")
        val dialogWidth = dialogFormPage.dialog().evaluate("e => e.offsetWidth")

        assertThat(formWidth).isEqualTo(dialogWidth)

        // Material already puts a margin between the buttons.
        assertThat(dialogFormPage.dialogForm.locator(".maia-form-actions")).hasCSS("gap", "0px")

    }


    @Test
    fun `the form for adding a linked record has the inputs of each effective date side by side`() {

        `log in as admin user`()

        `navigate to the`(leftManyCreatePage)

        leftManyCreatePage.assertOnPage()

        val field = leftManyCreatePage.formField("right-user-effective")

        field.locator(".maia-join-add-button").click()

        listOf("effective-from", "effective-to").forEach { name ->

            val inputs = field.locator(".maia-join-mini-form .maia-form-field--$name mat-form-field")

            assertThat(inputs).hasCount(2)

            val date = inputs.nth(0).boundingBox()
            val time = inputs.nth(1).boundingBox()

            assertThat(time.y).isEqualTo(date.y)
            assertThat(time.x).isGreaterThanOrEqualTo(date.x + date.width)

        }

    }


}
