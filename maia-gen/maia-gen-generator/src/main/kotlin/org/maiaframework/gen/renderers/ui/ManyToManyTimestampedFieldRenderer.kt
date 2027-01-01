package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.renderers.AbstractSourceRenderer


/**
 * Renders the controls for a many-to-many field whose join has an effective range: the entries that are linked already,
 * and a small form for adding one. Signal and reactive forms differ only in how the inputs are bound.
 */
object ManyToManyTimestampedFieldRenderer {


    /** The attributes that bind the inputs, and the expressions that read an entry. */
    class Bindings(
        val entriesLoop: String,
        val entryName: String,
        val entryEffectiveFrom: String,
        val entryEffectiveTo: String,
        val newEntity: String,
        val newEffectiveFrom: String,
        val newEffectiveTo: String,
        val newExtraInputs: List<ExtraInput>,
    )


    class ExtraInput(val fieldName: String, val label: String, val htmlInputType: String, val binding: String)


    fun render(field: ManyToManyTimestampedFieldDef, bindings: Bindings, r: AbstractSourceRenderer) {

        r.append("""
            |        <div class="${StylingContract.formFieldClasses(field.uniqueFieldName)}">
            |            <div class="maia-join-entries">
            |                @for (${bindings.entriesLoop}) {
            |                    <div class="maia-join-entry">
            |                        <span class="maia-join-name">{{ ${bindings.entryName} }}</span>
            |                        <button class="maia-join-remove-button" mat-icon-button type="button" (click)="${field.removeMethodName}(${'$'}index)">
            |                            <mat-icon>delete</mat-icon>
            |                        </button>
            |""".trimMargin())

        if (!field.isManagedBySystem) {
            renderEffectiveDate("From", "effectiveFrom", bindings.entryEffectiveFrom, isEntry = true, r)
            renderEffectiveDate("To", "effectiveTo", bindings.entryEffectiveTo, isEntry = true, r)
        }

        r.append("""
            |                    </div>
            |                }
            |            </div>
            |            <button class="maia-join-add-button" mat-stroked-button type="button" (click)="${field.showFormSignalName}.set(true)">
            |                <mat-icon>add</mat-icon> Add ${field.labelText}
            |            </button>
            |            @if (${field.showFormSignalName}()) {
            |                <div class="maia-join-mini-form">
            |                    <div class="${StylingContract.formFieldClasses("entity")}">
            |                        <${field.typeaheadDef.angularComponentSelector}
            |                            ${bindings.newEntity}
            |                            label="${field.labelText}"
            |                            placeholder="${field.searchPlaceholder}"
            |                        ></${field.typeaheadDef.angularComponentSelector}>
            |                    </div>
            |""".trimMargin())

        if (!field.isManagedBySystem) {
            renderEffectiveDate("From", "newEffectiveFrom", bindings.newEffectiveFrom, isEntry = false, r)
            renderEffectiveDate("To", "newEffectiveTo", bindings.newEffectiveTo, isEntry = false, r)
        }

        bindings.newExtraInputs.forEach { extra ->
            r.append("""
                |                    <div class="${StylingContract.formFieldClasses(extra.fieldName)}">
                |                        <mat-form-field>
                |                            <mat-label>${extra.label}</mat-label>
                |                            <input matInput type="${extra.htmlInputType}" ${extra.binding} />
                |                        </mat-form-field>
                |                    </div>
                |""".trimMargin())
        }

        r.append("""
            |                    <div class="maia-join-actions">
            |                        <button class="maia-join-confirm-button" mat-flat-button type="button" (click)="${field.confirmMethodName}()">Add</button>
            |                        <button class="maia-join-cancel-button" mat-button type="button" (click)="${field.cancelMethodName}()">Cancel</button>
            |                    </div>
            |                </div>
            |            }
            |        </div>
            |""".trimMargin())

    }


    /** @param fromOrTo "From" or "To" */
    private fun renderEffectiveDate(
        fromOrTo: String,
        pickerName: String,
        binding: String,
        isEntry: Boolean,
        r: AbstractSourceRenderer
    ) {

        val inputClass = "maia-join-effective-${fromOrTo.lowercase()}"
        val dateClass = if (isEntry) """ class="$inputClass-date"""" else ""
        val timeClass = if (isEntry) """ class="$inputClass-time"""" else ""

        r.append("""
            |                        <div class="${StylingContract.formFieldClasses("effective$fromOrTo")}">
            |                            <mat-form-field>
            |                                <mat-label>Effective $fromOrTo Date</mat-label>
            |                                <input matInput$dateClass [matDatepicker]="${pickerName}DatePicker"
            |                                    $binding />
            |                                <mat-datepicker-toggle matIconSuffix [for]="${pickerName}DatePicker"></mat-datepicker-toggle>
            |                                <mat-datepicker #${pickerName}DatePicker></mat-datepicker>
            |                            </mat-form-field>
            |                            <mat-form-field>
            |                                <mat-label>Effective $fromOrTo Time</mat-label>
            |                                <input matInput$timeClass [matTimepicker]="${pickerName}TimePicker"
            |                                    $binding />
            |                                <mat-timepicker #${pickerName}TimePicker></mat-timepicker>
            |                                <mat-timepicker-toggle matSuffix [for]="${pickerName}TimePicker"></mat-timepicker-toggle>
            |                            </mat-form-field>
            |                        </div>
            |""".trimMargin().let { if (isEntry) it else it.replace(Regex("(?m)^ {4}"), "") })

    }


}
