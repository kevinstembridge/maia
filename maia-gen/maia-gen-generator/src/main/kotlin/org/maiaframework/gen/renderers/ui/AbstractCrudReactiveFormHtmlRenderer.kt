package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.definition.AngularFormFieldDef
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.flags.InlineFormOrDialog
import org.maiaframework.gen.spec.definition.lang.DoubleFieldType
import org.maiaframework.gen.spec.definition.lang.IntFieldType
import org.maiaframework.gen.spec.definition.lang.IntTypeFieldType
import org.maiaframework.gen.spec.definition.lang.IntValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.LongFieldType
import org.maiaframework.gen.spec.definition.lang.LongTypeFieldType
import org.maiaframework.lang.text.StringFunctions

// TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
abstract class AbstractCrudReactiveFormHtmlRenderer(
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
        MatFormFieldRenderer.renderFormField(formFieldDef, this)
    }


    private fun renderManyToManyTimestampedFields() {

        timestampedFields.forEach { field ->

            val bindings = ManyToManyTimestampedFieldRenderer.Bindings(
                entriesLoop = "join of ${field.joinsFieldName}; track join.entityId",
                entryName = "join.entityName",
                entryEffectiveFrom = """[(ngModel)]="join.effectiveFrom" [ngModelOptions]="{standalone: true}"""",
                entryEffectiveTo = """[(ngModel)]="join.effectiveTo" [ngModelOptions]="{standalone: true}"""",
                newEntity = """[formControl]="${field.addEntityControlName}"""",
                newEffectiveFrom = """[formControl]="${field.effectiveFromControlName}"""",
                newEffectiveTo = """[formControl]="${field.effectiveToControlName}"""",
                newExtraInputs = extraTimestampedJoinInputs(field)
            )

            ManyToManyTimestampedFieldRenderer.render(field, bindings, this)

        }

    }


    protected open fun renderManyToManyChipFields() {

        chipFields.forEach { chip ->

            append("""
                |        <div class="${StylingContract.formFieldClasses(chip.uniqueFieldName)}">
                |            <${chip.typeaheadDef.angularComponentSelector}
                |                chips
                |                label="${chip.labelText}"
                |                placeholder="${chip.searchPlaceholder}"
                |                [selected]="${chip.selectedFieldName}"
                |                (added)="${chip.addMethodName}(${'$'}event)"
                |                (removed)="${chip.removeMethodName}(${'$'}event)"
                |            ></${chip.typeaheadDef.angularComponentSelector}>
                |        </div>
                |""".trimMargin())

        }

    }


    private fun extraTimestampedJoinInputs(field: ManyToManyTimestampedFieldDef): List<ManyToManyTimestampedFieldRenderer.ExtraInput> {

        val knownFieldNames = setOf("id", field.joinEntityIdFieldName, "effectiveFrom", "effectiveTo")
        val controlPrefix = field.effectiveFromControlName.removeSuffix("EffectiveFromControl")

        return field.joinRequestDtoDef.classFieldDefs
            .filterNot { it.classFieldName.value in knownFieldNames }
            .map { f ->
                val label = StringFunctions.toTitleCase(f.classFieldName.value)
                val controlName = "$controlPrefix${StringFunctions.firstToUpper(f.classFieldName.value)}Control"
                val inputType = when (f.fieldType) {
                    is IntFieldType, is IntTypeFieldType, is IntValueClassFieldType,
                    is LongFieldType, is LongTypeFieldType, is DoubleFieldType -> "number"
                    else -> "text"
                }
                ManyToManyTimestampedFieldRenderer.ExtraInput(
                    f.classFieldName.value,
                    label,
                    inputType,
                    """[formControl]="$controlName""""
                )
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

        appendLine("<form class=\"${StylingContract.formClasses(entityDef.entityBaseName)}\" [formGroup]=\"formGroup\" novalidate (ngSubmit)=\"onSubmit()\">")

        if (isDialog) {
            appendLine("  <div mat-dialog-content>")
        }

        append("""
            |    @if (problemDetail()) {
            |        <p class="maia-form-error" role="alert">{{ problemDetail()!.title }}</p>
            |    }
            |""".trimMargin())

        if (this.entityDef.multiFieldUniqueIndexDefs.isNotEmpty()) {
            append("""
                |    @if (formGroup.errors?.message && (formGroup.touched || formGroup.dirty)) {
                |        <p class="maia-form-error" role="alert">{{ formGroup.errors.message }}</p>
                |    }
                |""".trimMargin())
        }

        appendLine("    <div class=\"maia-form-fields\">")

        formFields.forEach { formFieldDef ->
            renderSingleFormField(formFieldDef)
        }

        renderManyToManyChipFields()
        renderManyToManyTimestampedFields()

        appendLine("    </div>")

        if (isDialog) {
            appendLine("  </div>")
        }

        val matDialogActionsText = if (isDialog) " mat-dialog-actions" else ""

        appendLine("    <div class=\"maia-form-actions\"$matDialogActionsText>")
        appendLine("        <button class=\"maia-submit-button\" mat-flat-button type=\"submit\">Submit</button>")

        if (isDialog || withCancelButton) {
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
