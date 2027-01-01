package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.definition.AngularFormDef
import org.maiaframework.gen.spec.definition.flags.InlineFormOrDialog

// TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
class FormHtmlRenderer(private val angularFormDef: AngularFormDef) : AbstractSourceFileRenderer() {


    override fun renderedFilePath(): String {

        return this.angularFormDef.formHtmlFilePath

    }


    override fun renderSource(): String {

        if (this.angularFormDef.inlineFormOrDialog == InlineFormOrDialog.DIALOG) {
            appendLine("<h1 mat-dialog-title>${this.angularFormDef.dialogTitle}</h1>")
        }

        if (this.angularFormDef.fetchForEditDtoDef != null) {
            append("""
                |@if (loading()) {
                |    <div class="maia-loading">
                |        <mat-spinner diameter="40"></mat-spinner>
                |    </div>
                |} @else {
                |""".trimMargin())
        }

        appendLine("<form class=\"${StylingContract.formClasses(this.angularFormDef.componentBaseName)}\" [formGroup]=\"formGroup\" (ngSubmit)=\"onSubmit()\">")

        val isDialog = this.angularFormDef.inlineFormOrDialog == InlineFormOrDialog.DIALOG

        if (isDialog) {

            append("""
                |  <div mat-dialog-content>
                |    @if (problemDetail()) {
                |        <p class="maia-form-error" role="alert">{{ problemDetail().title }}</p>
                |    }
                |    @if (formGroup.errors?.message && (formGroup.touched || formGroup.dirty)) {
                |        <p class="maia-form-error" role="alert">{{ formGroup.errors.message }}</p>
                |    }
                |""".trimMargin())

        }

        appendLine("    <div class=\"maia-form-fields\">")

        // TODO we might need some way of defining form-level and cross-field validators
//        if (this.angularFormDef.entityDef.entityIndexDefs.isNotEmpty()) {
//            appendLine("      <div *ngIf=\"formGroup.errors?.message && (formGroup.touched || formGroup.dirty)\" class=\"form-level-error-message alert alert-danger\">")
//            appendLine("        {{formGroup.errors.message}}")
//            appendLine("      </div>")
//        }

        this.angularFormDef.htmlFormFields.forEach { htmlFormField ->

            if (htmlFormField.classFieldDef.fieldLinkedTo != null) {

                blankLine()
                appendLine("        @if (${htmlFormField.fieldName}IsVisible()) {")
                blankLine()
                MatFormFieldRenderer.renderFormField(htmlFormField, this, indentSize = 12)
                blankLine()
                appendLine("        }")
                blankLine()

            } else {
                MatFormFieldRenderer.renderFormField(htmlFormField, this)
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
            appendLine("        <button class=\"maia-cancel-button\" mat-button type=\"button\" (click)=\"onCancelClicked()\">Cancel</button>")
        }

        appendLine("    </div>")
        appendLine("</form>")

        if (this.angularFormDef.fetchForEditDtoDef != null) {
            appendLine("}")
        }

        return sourceCode.toString()

    }


}
