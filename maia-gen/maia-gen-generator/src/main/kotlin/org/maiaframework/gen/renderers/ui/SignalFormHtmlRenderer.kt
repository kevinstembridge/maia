package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.definition.AngularFormDef
import org.maiaframework.gen.spec.definition.flags.InlineFormOrDialog

/**
 * Renders the HTML of a standalone form, i.e. one that is not generated for an entity, as a signal form.
 */
class SignalFormHtmlRenderer(private val angularFormDef: AngularFormDef) : AbstractSourceFileRenderer() {


    override fun renderedFilePath(): String {

        return this.angularFormDef.formHtmlFilePath

    }


    override fun renderSource(): String {

        if (this.angularFormDef.inlineFormOrDialog == InlineFormOrDialog.DIALOG) {
            appendLine("<h1 mat-dialog-title>${this.angularFormDef.dialogTitle}</h1>")
        }

        appendLine("<form class=\"${StylingContract.formClasses(this.angularFormDef.componentBaseName)}\" novalidate (submit)=\"onSubmit(\$event)\">")

        val isDialog = this.angularFormDef.inlineFormOrDialog == InlineFormOrDialog.DIALOG

        if (isDialog) {

            append("""
                |  <div mat-dialog-content>
                |    @if (problemDetail()) {
                |        <p class="maia-form-error" role="alert">{{ problemDetail()!.title }}</p>
                |    }
                |""".trimMargin())

        }

        appendLine("    <div class=\"maia-form-fields\">")

        this.angularFormDef.htmlFormFields.forEach { htmlFormField ->

            if (htmlFormField.classFieldDef.fieldLinkedTo != null) {

                blankLine()
                appendLine("        @if (${htmlFormField.fieldName}IsVisible()) {")
                blankLine()
                MatFormFieldRenderer.renderSignalFormField(htmlFormField, this, indentSize = 12)
                blankLine()
                appendLine("        }")
                blankLine()

            } else {
                MatFormFieldRenderer.renderSignalFormField(htmlFormField, this)
            }

        }

        appendLine("    </div>")

        if (isDialog) {
            appendLine("  </div>")
        }

        val matDialogActionsText = if (isDialog) " mat-dialog-actions" else ""

        append("""
            |    <div class="maia-form-actions"$matDialogActionsText>
            |        <button class="maia-submit-button" mat-flat-button type="submit" name="submit${this.angularFormDef.htmlFormName}Btn">${this.angularFormDef.submitButtonText ?: "Submit"}</button>
            |""".trimMargin())

        if (isDialog) {
            appendLine("        <button class=\"maia-cancel-button\" mat-button type=\"button\" (click)=\"onCancel()\">Cancel</button>")
        }

        appendLine("    </div>")
        appendLine("</form>")

        return sourceCode.toString()

    }


}
