package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.definition.AngularFormFieldDef
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.flags.InlineFormOrDialog

abstract class AbstractCrudFormHtmlRenderer(
    protected val entityDef: EntityDef,
    private val inlineFormOrDialog: InlineFormOrDialog,
    protected open val chipFields: List<ManyToManyChipFieldDef> = emptyList(),
    protected open val timestampedFields: List<ManyToManyTimestampedFieldDef> = emptyList()
) : AbstractSourceFileRenderer() {


    protected abstract val dialogTitle: String


    protected abstract val formFields: List<AngularFormFieldDef>


    protected open val withFetchForEditLoading: Boolean = false


    protected open val withCancelButton: Boolean = false


    protected open fun renderSingleFormField(formFieldDef: AngularFormFieldDef) {
        renderEditableFormField(formFieldDef)
    }


    protected fun renderEditableFormField(formFieldDef: AngularFormFieldDef) {
        MatFormFieldRenderer.renderSignalFormField(formFieldDef, this, withFieldErrors = isDependentFieldOfConditionalPresenceRule(formFieldDef))
    }


    /** A field with a Conditional presence rule needs its error block even if it has no other validator. */
    private fun isDependentFieldOfConditionalPresenceRule(formFieldDef: AngularFormFieldDef): Boolean {
        return entityDef.conditionalPresenceRuleDefs.any { it.dependentFieldDef.classFieldName == formFieldDef.fieldName }
    }


    protected open fun renderManyToManyChipFields() {

        chipFields.forEach { chip ->

            append("""
                |        <div class="${StylingContract.formFieldClasses(chip.uniqueFieldName)}">
                |            <${chip.typeaheadDef.angularComponentSelector}
                |                chips
                |                label="${chip.labelText}"
                |                placeholder="${chip.searchPlaceholder}"
                |                [selected]="${chip.selectedFieldName}()"
                |                (added)="${chip.addMethodName}(${'$'}event)"
                |                (removed)="${chip.removeMethodName}(${'$'}event)"
                |            ></${chip.typeaheadDef.angularComponentSelector}>
                |        </div>
                |""".trimMargin())

        }

    }


    private fun renderManyToManyTimestampedFields() {

        timestampedFields.forEach { field ->

            val bindings = ManyToManyTimestampedFieldRenderer.Bindings(
                entriesLoop = "join of ${field.joinsFormFieldName}; track join",
                entryName = "join().value().entityName",
                entryEffectiveFrom = """[formField]="join.effectiveFrom"""",
                entryEffectiveTo = """[formField]="join.effectiveTo"""",
                newEntity = """[formField]="${field.addFormFieldName}.entity"""",
                newEffectiveFrom = """[formField]="${field.addFormFieldName}.effectiveFrom"""",
                newEffectiveTo = """[formField]="${field.addFormFieldName}.effectiveTo"""",
                newExtraInputs = field.extraJoinFields.map { extra ->
                    ManyToManyTimestampedFieldRenderer.ExtraInput(
                        extra.name,
                        extra.label,
                        extra.htmlInputType,
                        """[formField]="${field.addFormFieldName}.${extra.name}""""
                    )
                }
            )

            ManyToManyTimestampedFieldRenderer.render(field, bindings, this)

        }

    }


    override fun renderSource(): String {

        val isDialog = inlineFormOrDialog == InlineFormOrDialog.DIALOG

        if (isDialog) {
            appendLine("<h1 mat-dialog-title>${this.dialogTitle}</h1>")
        }

        if (this.withFetchForEditLoading) {
            append("""
                |
                |@if (loading()) {
                |    <div class="maia-loading">
                |        <mat-spinner diameter="40"></mat-spinner>
                |    </div>
                |} @else {
                |""".trimMargin())
        }

        appendLine("<form class=\"${StylingContract.formClasses(entityDef.entityBaseName)}\" novalidate (submit)=\"onSubmit(\$event)\">")

        if (isDialog) {
            appendLine("  <div mat-dialog-content>")
        }

        append("""
            |    @if (problemDetail()) {
            |        <p class="maia-form-error" role="alert">{{ problemDetail()!.title }}</p>
            |    }
            |    <div class="maia-form-fields">
            |""".trimMargin())

        formFields.forEach { formFieldDef ->
            renderSingleFormField(formFieldDef)
        }

        renderManyToManyChipFields()
        renderManyToManyTimestampedFields()

        val matDialogActionsText = if (isDialog) " mat-dialog-actions" else ""

        appendLine("    </div>")

        if (isDialog) {
            appendLine("  </div>")
        }

        appendLine("    <div class=\"maia-form-actions\"$matDialogActionsText>")
        appendLine("        <button class=\"maia-submit-button\" mat-flat-button type=\"submit\">Submit</button>")

        if (isDialog) {
            appendLine("        <button class=\"maia-cancel-button\" mat-button type=\"button\" (click)=\"onCancel()\">Cancel</button>")
        } else if (withCancelButton) {
            appendLine("        <button class=\"maia-cancel-button\" mat-button type=\"button\" (click)=\"onCancelClicked()\">Cancel</button>")
        }

        appendLine("    </div>")
        appendLine("</form>")

        if (this.withFetchForEditLoading) {
            appendLine("}")
        }

        return sourceCode.toString()

    }


}
