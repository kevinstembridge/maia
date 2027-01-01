package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.renderers.AbstractSourceRenderer
import org.maiaframework.gen.spec.definition.AngularFormFieldDef
import org.maiaframework.gen.spec.definition.HtmlInputType
import org.maiaframework.gen.spec.definition.SelectSourceDef
import org.maiaframework.gen.spec.definition.lang.BooleanFieldType
import org.maiaframework.gen.spec.definition.lang.BooleanTypeFieldType
import org.maiaframework.gen.spec.definition.lang.BooleanValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.DoubleFieldType
import org.maiaframework.gen.spec.definition.lang.EnumFieldType
import org.maiaframework.gen.spec.definition.lang.ForeignKeyFieldType
import org.maiaframework.gen.spec.definition.lang.IntFieldType
import org.maiaframework.gen.spec.definition.lang.IntTypeFieldType
import org.maiaframework.gen.spec.definition.lang.IntValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.BigDecimalFieldType
import org.maiaframework.gen.spec.definition.lang.ListFieldType
import org.maiaframework.gen.spec.definition.lang.LongFieldType
import org.maiaframework.gen.spec.definition.lang.LongTypeFieldType
import org.maiaframework.gen.spec.definition.lang.InstantFieldType
import org.maiaframework.gen.spec.definition.lang.LocalDateFieldType
import org.maiaframework.gen.spec.definition.validation.EmailConstraintDef
import org.maiaframework.gen.spec.definition.validation.NotBlankConstraintDef
import org.maiaframework.gen.spec.definition.validation.NotNullConstraintDef
import org.maiaframework.gen.spec.definition.validation.UrlConstraintDef

/** True if the field is entered through a native `<input type="number">`, whose signal-form value is `number | null`. */
val AngularFormFieldDef.isNumberInput: Boolean
    get() = !isTypeahead && when (fieldType) {
        is IntFieldType, is IntTypeFieldType, is IntValueClassFieldType,
        is LongFieldType, is LongTypeFieldType, is DoubleFieldType -> true
        else -> false
    }

/** True if the field is rendered as a checkbox. An unchecked checkbox (`false`) is a valid value, so it is never `required`. */
val AngularFormFieldDef.isCheckbox: Boolean
    get() = when (fieldType) {
        is BooleanFieldType, is BooleanTypeFieldType, is BooleanValueClassFieldType -> true
        else -> false
    }

/** True if the field is a list of free values, entered as chips. */
val AngularFormFieldDef.isFreeList: Boolean
    get() = fieldType is ListFieldType && !isEnumList && stringValueClassListEnumOptionsDef == null


val AngularFormFieldDef.freeListAddMethodName: String
    get() = "add" + classFieldDef.classFieldName.value.replaceFirstChar { it.uppercase() }


val AngularFormFieldDef.freeListRemoveMethodName: String
    get() = "remove" + classFieldDef.classFieldName.value.replaceFirstChar { it.uppercase() }

/** True if the field is a date without a time, entered through a calendar. */
val AngularFormFieldDef.isLocalDate: Boolean
    get() = !isTypeahead && fieldType is LocalDateFieldType


object MatFormFieldRenderer {


    /**
     * @param withFieldErrors renders the field-level error block even when the field has no validation constraint of
     *      its own, for a field whose only validator is a Conditional presence rule.
     */
    fun renderSignalFormField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indentSize: Int = 8,
        withFieldErrors: Boolean = false
    ) {

        val wrapperIndent = " ".repeat(indentSize)
        val indent = "$wrapperIndent    "

        r.appendLine("$wrapperIndent<div class=\"${StylingContract.formFieldClasses(htmlFormField.classFieldDef.classFieldName.value)}\">")

        if (htmlFormField.isTypeahead) {

            renderFieldWithTypeahead(htmlFormField, r, indent)

        } else if (htmlFormField.selectOptionsDef != null) {

            renderFieldWithSelectOptions(htmlFormField, r, indent, "[formField]=\"dialogForm.${htmlFormField.fieldName}\"") { sourceDef ->
                // The model holds only what the form submits, and the fetched DTO holds a foreign key as an Entity ref.
                val sourceFieldName = sourceDef.fieldDef.classFieldName
                if (sourceDef.isReadOnly) "fetchedDto()?.$sourceFieldName?.id" else "dialogFormModel().$sourceFieldName${typeaheadIdAccess(sourceDef.fieldDef)}"
            }

        } else if (htmlFormField.isFreeList) {

            renderSignalFormFreeListField(htmlFormField, r, indent)

        } else if (htmlFormField.isEnumList) {

            renderSignalFormMultiSelect(htmlFormField, htmlFormField.enumListDef!!.selectOptionsUqcn, r, indent)

        } else if (htmlFormField.stringValueClassListEnumOptionsDef != null) {

            renderSignalFormMultiSelect(htmlFormField, htmlFormField.stringValueClassListEnumOptionsDef!!.selectOptionsUqcn, r, indent)

        } else if (htmlFormField.isEnum) {

            renderSelectFieldForEnum(htmlFormField, r, indent, withFieldErrors)

        } else if (htmlFormField.fieldType is InstantFieldType) {

            renderSignalFormDatepickerField(htmlFormField, r, indent, withFieldErrors)

        } else if (htmlFormField.isLocalDate) {

            renderSignalFormLocalDateField(htmlFormField, r, indent, withFieldErrors)

        } else if (htmlFormField.fieldType is BooleanFieldType
            || htmlFormField.fieldType is BooleanTypeFieldType
            || htmlFormField.fieldType is BooleanValueClassFieldType
        ) {

            renderSignalFormCheckboxField(htmlFormField, r, indent)

        } else {

            renderHtmlInputField(htmlFormField, r, indent, withFieldErrors)

        }

        r.appendLine("$wrapperIndent</div>")

    }


    /**
     * The errors are in one block, with no other around it. Angular passes a block to the error slot of the
     * `mat-form-field` only if the `mat-error` is its direct content, and otherwise shows it inside the border of the
     * input. The `mat-form-field` itself shows errors only once the field has been touched and is invalid.
     *
     * Signal forms own the `name` attribute of a control, so each control is given an `id` for tests to locate it by.
     */
    private fun renderSignalFormFieldErrors(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String,
        withFieldErrors: Boolean
    ) {

        val classFieldDef = htmlFormField.classFieldDef
        val classFieldName = classFieldDef.classFieldName

        if (withFieldErrors || classFieldDef.hasAnyValidationConstraints() || classFieldDef.isUnique) {

            r.blankLine()
            r.appendLine("$indent@for (error of dialogForm.$classFieldName().errors(); track error) {")
            r.appendLine("$indent    <mat-error class=\"maia-form-field-error\">{{ error.message }}</mat-error>")
            r.appendLine("$indent}")

        }

    }


    private fun renderSignalFormDatepickerField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String,
        withFieldErrors: Boolean
    ) {

        val classFieldName = htmlFormField.classFieldDef.classFieldName
        val fieldLabel = htmlFormField.fieldLabel

        r.appendLine("$indent<mat-form-field>")
        r.appendLine("$indent    <mat-label>${fieldLabel} Date</mat-label>")
        r.appendLine("$indent    <input")
        r.appendLine("$indent        matInput")
        r.appendLine("$indent        [matDatepicker]=\"${classFieldName}Picker\"")
        r.appendLine("$indent        [formField]=\"dialogForm.$classFieldName\"")
        r.appendLine("$indent        id=\"$classFieldName\"")
        r.appendLine("$indent    />")
        r.appendLine("$indent    <mat-datepicker-toggle matIconSuffix [for]=\"${classFieldName}Picker\"></mat-datepicker-toggle>")
        r.appendLine("$indent    <mat-datepicker #${classFieldName}Picker></mat-datepicker>")

        renderSignalFormFieldErrors(htmlFormField, r, "$indent    ", withFieldErrors)

        r.appendLine("$indent</mat-form-field>")
        r.appendLine("$indent<mat-form-field>")
        r.appendLine("$indent    <mat-label>${fieldLabel} Time</mat-label>")
        r.appendLine("$indent    <input")
        r.appendLine("$indent        matInput")
        r.appendLine("$indent        [matTimepicker]=\"${classFieldName}Timepicker\"")
        r.appendLine("$indent        [formField]=\"dialogForm.$classFieldName\"")
        r.appendLine("$indent        id=\"${classFieldName}Time\"")
        r.appendLine("$indent    />")
        r.appendLine("$indent    <mat-timepicker #${classFieldName}Timepicker></mat-timepicker>")
        r.appendLine("$indent    <mat-timepicker-toggle matSuffix [for]=\"${classFieldName}Timepicker\"></mat-timepicker-toggle>")
        r.appendLine("$indent</mat-form-field>")

    }


    private fun renderSignalFormFreeListField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String
    ) {

        val classFieldName = htmlFormField.classFieldDef.classFieldName

        r.append("""
            |$indent<mat-form-field>
            |$indent    <mat-label>${htmlFormField.fieldLabel}</mat-label>
            |$indent    <mat-chip-grid #${classFieldName}Grid>
            |$indent        @for (item of dialogForm.$classFieldName().value(); track ${'$'}index) {
            |$indent            <mat-chip-row (removed)="${htmlFormField.freeListRemoveMethodName}(${'$'}index)">
            |$indent                {{ item }}
            |$indent                <button matChipRemove type="button" [attr.aria-label]="'Remove ' + item">
            |$indent                    <mat-icon>cancel</mat-icon>
            |$indent                </button>
            |$indent            </mat-chip-row>
            |$indent        }
            |$indent        <input
            |$indent            id="$classFieldName"
            |$indent            [matChipInputFor]="${classFieldName}Grid"
            |$indent            [matChipInputAddOnBlur]="true"
            |$indent            (matChipInputTokenEnd)="${htmlFormField.freeListAddMethodName}(${'$'}event)"
            |$indent        />
            |$indent    </mat-chip-grid>
            |$indent    <mat-hint>Press Enter to add</mat-hint>
            |$indent</mat-form-field>
            |$indent@if (dialogForm.$classFieldName().touched() && dialogForm.$classFieldName().invalid()) {
            |$indent    @for (error of dialogForm.$classFieldName().errors(); track error) {
            |$indent        <div class="maia-form-field-error">{{ error.message }}</div>
            |$indent    }
            |$indent}
            |""".trimMargin())

    }


    private fun renderSignalFormLocalDateField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String,
        withFieldErrors: Boolean
    ) {

        val classFieldName = htmlFormField.classFieldDef.classFieldName

        r.appendLine("$indent<mat-form-field>")
        r.appendLine("$indent    <mat-label>${htmlFormField.fieldLabel}</mat-label>")
        r.appendLine("$indent    <input")
        r.appendLine("$indent        matInput")
        r.appendLine("$indent        [matDatepicker]=\"${classFieldName}Picker\"")
        r.appendLine("$indent        [formField]=\"dialogForm.$classFieldName\"")
        r.appendLine("$indent        id=\"$classFieldName\"")
        r.appendLine("$indent    />")
        r.appendLine("$indent    <mat-datepicker-toggle matIconSuffix [for]=\"${classFieldName}Picker\"></mat-datepicker-toggle>")
        r.appendLine("$indent    <mat-datepicker #${classFieldName}Picker></mat-datepicker>")

        renderSignalFormFieldErrors(htmlFormField, r, "$indent    ", withFieldErrors)

        r.appendLine("$indent</mat-form-field>")

    }


    private fun renderSignalFormCheckboxField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String
    ) {

        val classFieldDef = htmlFormField.classFieldDef
        val classFieldName = classFieldDef.classFieldName

        r.appendLine("$indent<mat-checkbox")
        r.appendLine("$indent    [formField]=\"dialogForm.$classFieldName\"")
        r.appendLine("$indent    id=\"$classFieldName\"")
        r.appendLine("$indent>")
        r.appendLine("$indent    ${htmlFormField.fieldLabel}")
        r.appendLine("$indent</mat-checkbox>")

    }


    private fun renderSignalFormMultiSelect(
        htmlFormField: AngularFormFieldDef,
        selectOptionsUqcn: Any,
        r: AbstractSourceRenderer,
        indent: String
    ) {

        val classFieldName = htmlFormField.classFieldDef.classFieldName

        r.append("""
            |$indent<mat-form-field>
            |$indent    <mat-label>${htmlFormField.fieldLabel}</mat-label>
            |$indent    <mat-select [formField]="dialogForm.$classFieldName" id="$classFieldName" multiple>
            |$indent        @for ($classFieldName of $selectOptionsUqcn; track $classFieldName.name) {
            |$indent            <div [matTooltip]="$classFieldName.description" matTooltipShowDelay="1000">
            |$indent                <mat-option [value]="$classFieldName.name">{{$classFieldName.displayName}}</mat-option>
            |$indent            </div>
            |$indent        }
            |$indent    </mat-select>
            |$indent</mat-form-field>
            |""".trimMargin())

    }


    fun renderReadOnlyField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indentSize: Int = 8
    ) {
        val indent = " ".repeat(indentSize)
        val fieldLabel = htmlFormField.fieldLabel ?: return
        val fieldName = htmlFormField.fieldName
        val rowClasses = StylingContract.detailRowClasses(htmlFormField.classFieldDef.classFieldName)

        if (htmlFormField.isUuid) {
            r.append("""
                |${indent}<div class="$rowClasses">
                |${indent}    <span class="maia-detail-label">${fieldLabel}</span>
                |${indent}    <span class="maia-detail-value"><maia-short-id [id]="formGroup.getRawValue().${fieldName}" /></span>
                |${indent}</div>
                |""".trimMargin())
            return
        }

        val valueExpr = if (htmlFormField.isTypeahead) {
            "formGroup.getRawValue().${fieldName}?.displayName"
        } else {
            "formGroup.getRawValue().${fieldName}"
        }

        r.append("""
            |${indent}<div class="$rowClasses">
            |${indent}    <span class="maia-detail-label">${fieldLabel}</span>
            |${indent}    <span class="maia-detail-value">{{ ${valueExpr} }}</span>
            |${indent}</div>
            |""".trimMargin())
    }


    fun renderSignalReadOnlyField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indentSize: Int = 8
    ) {
        val indent = " ".repeat(indentSize)
        val fieldLabel = htmlFormField.fieldLabel ?: return
        val fieldName = htmlFormField.fieldName
        val rowClasses = StylingContract.detailRowClasses(htmlFormField.classFieldDef.classFieldName)

        val isNamedReference = htmlFormField.isTypeahead || htmlFormField.fieldType is ForeignKeyFieldType

        if (htmlFormField.isUuid && !isNamedReference) {
            r.append("""
                |${indent}<div class="$rowClasses">
                |${indent}    <span class="maia-detail-label">${fieldLabel}</span>
                |${indent}    <span class="maia-detail-value"><maia-short-id [id]="fetchedDto()?.${fieldName}" /></span>
                |${indent}</div>
                |""".trimMargin())
            return
        }

        val valueExpr = if (isNamedReference) {
            "fetchedDto()?.${fieldName}?.displayName"
        } else {
            "fetchedDto()?.${fieldName}"
        }

        r.append("""
            |${indent}<div class="$rowClasses">
            |${indent}    <span class="maia-detail-label">${fieldLabel}</span>
            |${indent}    <span class="maia-detail-value">{{ ${valueExpr} }}</span>
            |${indent}</div>
            |""".trimMargin())
    }


    fun renderFormField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indentSize: Int = 8
    ) {

        val wrapperIndent = " ".repeat(indentSize)
        val indent = "$wrapperIndent    "

        r.appendLine("$wrapperIndent<div class=\"${StylingContract.formFieldClasses(htmlFormField.classFieldDef.classFieldName.value)}\">")

        if (htmlFormField.isTypeahead) {

            renderReactiveFormFieldWithTypeahead(htmlFormField, r, indent)

        } else if (htmlFormField.selectOptionsDef != null) {

            renderFieldWithSelectOptions(htmlFormField, r, indent, "formControlName=\"${htmlFormField.fieldName}\"") { sourceDef ->
                "\$any(formGroup.controls['${sourceDef.fieldDef.classFieldName}'].value)${typeaheadIdAccess(sourceDef.fieldDef)}"
            }

        } else if (htmlFormField.isEnumList) {

            renderReactiveFormMultiSelectFieldForEnumList(htmlFormField, r, indent)

        } else if (htmlFormField.stringValueClassListEnumOptionsDef != null) {

            renderReactiveFormMultiSelectForStringValueClassList(htmlFormField, r, indent)

        } else if (htmlFormField.isEnum) {

            renderReactiveFormSelectFieldForEnum(htmlFormField, r, indent)

        } else if (htmlFormField.fieldType is InstantFieldType) {

            renderReactiveFormDatepickerField(htmlFormField, r, indent)

        } else if (htmlFormField.fieldType is BooleanFieldType
            || htmlFormField.fieldType is BooleanTypeFieldType
            || htmlFormField.fieldType is BooleanValueClassFieldType
        ) {

            renderReactiveFormCheckboxField(htmlFormField, r, indent)

        } else {

            renderReactiveFormHtmlInputField(htmlFormField, r, indent)

        }

        r.appendLine("$wrapperIndent</div>")

    }


    private fun renderHtmlInputField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String,
        withFieldErrors: Boolean
    ) {

        val classFieldDef = htmlFormField.classFieldDef
        val classFieldName = classFieldDef.classFieldName
        val fieldLabel = htmlFormField.fieldLabel

        r.appendLine("$indent<mat-form-field>")

        if (htmlFormField.renderFieldLabel) {
            r.appendLine("$indent    <mat-label>${fieldLabel}</mat-label>")
        }

        r.appendLine("$indent    <input")
        r.appendLine("$indent        [formField]=\"dialogForm.$classFieldName\"")
        r.appendLine("$indent        id=\"$classFieldName\"")

        htmlFormField.placeholder?.let {
            r.appendLine("$indent        placeholder=\"${it}\"")
        }

        htmlFormField.signalFormInputEventText?.let {
            r.appendLine("$indent        $it")
        }

        if (htmlFormField.htmlInputType == HtmlInputType.password) {
            r.appendLine("$indent        [type]=\"${classFieldName}PasswordVisible() ? 'text' : 'password'\"")
        } else {
            val inputType = if (htmlFormField.isNumberInput) "number" else "${htmlFormField.htmlInputType}"
            r.appendLine("$indent        type=\"$inputType\"")
        }

        htmlFormField.autocomplete?.let {
            r.appendLine("$indent        autocomplete=\"$it\"")
        }

        if (htmlFormField.autoFocus) {
            r.appendLine("$indent        autoFocus")
        }

        r.appendLine("$indent        matInput")

        r.appendLine("$indent    />")

        if (htmlFormField.htmlInputType == HtmlInputType.password) {
            r.appendLine("$indent    <button mat-icon-button matSuffix type=\"button\" (click)=\"${classFieldName}PasswordVisible.set(!${classFieldName}PasswordVisible())\" [attr.aria-label]=\"${classFieldName}PasswordVisible() ? 'Hide password' : 'Show password'\">")
            r.appendLine("$indent        <mat-icon>{{ ${classFieldName}PasswordVisible() ? 'visibility_off' : 'visibility' }}</mat-icon>")
            r.appendLine("$indent    </button>")
        }

        renderSignalFormFieldErrors(htmlFormField, r, "$indent    ", withFieldErrors || classFieldDef.fieldType is BigDecimalFieldType)

        r.blankLine()
        r.appendLine("$indent</mat-form-field>")
    }


    // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
    private fun renderReactiveFormHtmlInputField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String
    ) {

        val classFieldDef = htmlFormField.classFieldDef
        val classFieldName = classFieldDef.classFieldName
        val fieldLabel = htmlFormField.fieldLabel

        r.appendLine("$indent<mat-form-field>")

        if (htmlFormField.renderFieldLabel) {

            if (fieldLabel == null) {
                throw IllegalStateException("Field label is null for DTO field ${htmlFormField.fieldKey}")
            }

            r.appendLine("$indent    <mat-label>${fieldLabel}</mat-label>")
        }

        r.appendLine("$indent    <input")
        r.appendLine("$indent        formControlName=\"$classFieldName\"")
        r.appendLine("$indent        name=\"$classFieldName\"")

        htmlFormField.placeholder?.let {
            r.appendLine("$indent        placeholder=\"${it}\"")
        }

        htmlFormField.inputEventText?.let {
            r.appendLine("$indent        $it")
        }

        if (htmlFormField.htmlInputType == HtmlInputType.password) {
            r.appendLine("$indent        [type]=\"${classFieldName}PasswordVisible() ? 'text' : 'password'\"")
        } else {
            r.appendLine("$indent        type=\"${htmlFormField.htmlInputType}\"")
        }

        htmlFormField.autocomplete?.let {
            r.appendLine("$indent        autocomplete=\"$it\"")
        }

        if (htmlFormField.autoFocus) {
            r.appendLine("$indent        autoFocus")
        }

        r.appendLine("$indent        matInput")

        r.appendLine("$indent    />")

        if (htmlFormField.htmlInputType == HtmlInputType.password) {
            r.appendLine("$indent    <button mat-icon-button matSuffix type=\"button\" (click)=\"${classFieldName}PasswordVisible.set(!${classFieldName}PasswordVisible())\" [attr.aria-label]=\"${classFieldName}PasswordVisible() ? 'Hide password' : 'Show password'\">")
            r.appendLine("$indent        <mat-icon>{{ ${classFieldName}PasswordVisible() ? 'visibility_off' : 'visibility' }}</mat-icon>")
            r.appendLine("$indent    </button>")
        }

        if (classFieldDef.hasAnyValidationConstraints() || classFieldDef.isUnique) {

            if (fieldLabel == null) {
                throw IllegalStateException("Field label is null for DTO field ${htmlFormField.fieldKey}")
            }

            if (classFieldDef.hasValidationConstraint(NotNullConstraintDef::class.java)
                || classFieldDef.hasValidationConstraint(NotBlankConstraintDef::class.java)
            ) {
                r.appendLine("$indent    @if (formGroup.controls['$classFieldName'].hasError('required')) {")
                r.appendLine("$indent        <mat-error class=\"maia-form-field-error\">${fieldLabel} is required.</mat-error>")
                r.appendLine("$indent    }")
            }

            if (classFieldDef.hasValidationConstraint(EmailConstraintDef::class.java)) {
                r.appendLine("$indent    @if (formGroup.controls['$classFieldName'].hasError('email')) {")
                r.appendLine("$indent        <mat-error class=\"maia-form-field-error\">${fieldLabel} must be valid.</mat-error>")
                r.appendLine("$indent    }")
            }

            if (classFieldDef.hasValidationConstraint(UrlConstraintDef::class.java)) {
                r.appendLine("$indent    @if (formGroup.controls['$classFieldName'].hasError('invalidUrl')) {")
                r.appendLine("$indent        <mat-error class=\"maia-form-field-error\">${fieldLabel} must be a valid URL.</mat-error>")
                r.appendLine("$indent    }")
            }

            classFieldDef.minConstraint?.minValue?.let { min ->
                r.appendLine("$indent  @if (formGroup.controls['$classFieldName'].hasError('min')) {")
                r.appendLine("$indent      <mat-error class=\"maia-form-field-error\">${fieldLabel} must be at least $min.</mat-error>")
                r.appendLine("$indent  }")
            }

            classFieldDef.maxConstraint?.maxValue?.let { max ->
                r.appendLine("$indent    @if (formGroup.controls['$classFieldName'].hasError('max')) {")
                r.appendLine("$indent        <mat-error class=\"maia-form-field-error\">${fieldLabel} must not be more than $max.</mat-error>")
                r.appendLine("$indent    }")
            }

            classFieldDef.lengthConstraint?.min?.let { minLength ->
                r.appendLine("$indent    @if (formGroup.controls['$classFieldName'].hasError('minlength')) {")
                r.appendLine("$indent        <mat-error class=\"maia-form-field-error\">${fieldLabel} must be at least $minLength characters.</mat-error>")
                r.appendLine("$indent    }")
            }

            classFieldDef.lengthConstraint?.max?.let { maxLength ->
                r.appendLine("$indent    @if (formGroup.controls['$classFieldName'].hasError('maxlength')) {")
                r.appendLine("$indent        <mat-error class=\"maia-form-field-error\">${fieldLabel} must not be more than $maxLength characters.</mat-error>")
                r.appendLine("$indent    }")
            }

            if (classFieldDef.isUnique) {
                r.appendLine("$indent    @if (formGroup.controls['$classFieldName'].hasError('message')) {")
                r.appendLine("$indent        <mat-error class=\"maia-form-field-error\">{{ formGroup.controls['$classFieldName']?.['errors']?.['message'] }}</mat-error>")
                r.appendLine("$indent    }")
            }

        }

        r.appendLine("$indent</mat-form-field>")
    }


    // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
    private fun renderReactiveFormDatepickerField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String
    ) {

        val classFieldDef = htmlFormField.classFieldDef
        val classFieldName = classFieldDef.classFieldName
        val fieldLabel = htmlFormField.fieldLabel

        r.appendLine("$indent<mat-form-field>")
        r.appendLine("$indent    <mat-label>${fieldLabel} Date</mat-label>")
        r.appendLine("$indent    <input")
        r.appendLine("$indent        matInput")
        r.appendLine("$indent        [matDatepicker]=\"${classFieldName}Picker\"")
        r.appendLine("$indent        formControlName=\"$classFieldName\"")
        r.appendLine("$indent        name=\"$classFieldName\"")
        r.appendLine("$indent    />")
        r.appendLine("$indent    <mat-datepicker-toggle matIconSuffix [for]=\"${classFieldName}Picker\"></mat-datepicker-toggle>")
        r.appendLine("$indent    <mat-datepicker #${classFieldName}Picker></mat-datepicker>")

        if (classFieldDef.hasValidationConstraint(NotNullConstraintDef::class.java)
            || classFieldDef.hasValidationConstraint(NotBlankConstraintDef::class.java)
        ) {
            r.appendLine("$indent    @if (formGroup.controls['$classFieldName'].hasError('required')) {")
            r.appendLine("$indent        <mat-error class=\"maia-form-field-error\">${fieldLabel} is required.</mat-error>")
            r.appendLine("$indent    }")
        }

        r.appendLine("$indent</mat-form-field>")
        r.appendLine("$indent<mat-form-field>")
        r.appendLine("$indent    <mat-label>${fieldLabel} Time</mat-label>")
        r.appendLine("$indent    <input")
        r.appendLine("$indent        matInput")
        r.appendLine("$indent        [matTimepicker]=\"${classFieldName}Timepicker\"")
        r.appendLine("$indent        formControlName=\"$classFieldName\"")
        r.appendLine("$indent        name=\"${classFieldName}Time\"")
        r.appendLine("$indent    />")
        r.appendLine("$indent    <mat-timepicker #${classFieldName}Timepicker></mat-timepicker>")
        r.appendLine("$indent    <mat-timepicker-toggle matSuffix [for]=\"${classFieldName}Timepicker\"></mat-timepicker-toggle>")
        r.appendLine("$indent</mat-form-field>")

    }


    private fun renderSelectFieldForEnum(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String,
        withFieldErrors: Boolean
    ) {

        val label = htmlFormField.fieldLabel
        val classFieldDef = htmlFormField.classFieldDef
        val classFieldName = classFieldDef.classFieldName
        val enumFieldType = classFieldDef.fieldType as EnumFieldType
        val enumDef = enumFieldType.enumDef

        r.append("""
            |$indent<mat-form-field>
            |$indent    <mat-label>$label</mat-label>
            |$indent    <mat-select [formField]="dialogForm.$classFieldName" id="$classFieldName">
            |$indent        @for ($classFieldName of ${enumDef.selectOptionsUqcn}; track $classFieldName.name) {
            |$indent            <div [matTooltip]="$classFieldName.description" matTooltipShowDelay="1000">
            |$indent                <mat-option [value]="$classFieldName.name">{{$classFieldName.displayName}}</mat-option>
            |$indent            </div>
            |$indent        }
            |$indent    </mat-select>
            |""".trimMargin())

        renderSignalFormFieldErrors(htmlFormField, r, "$indent    ", withFieldErrors)

        r.appendLine("$indent</mat-form-field>")

    }


    // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
    private fun renderReactiveFormMultiSelectFieldForEnumList(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String
    ) {

        val label = htmlFormField.fieldLabel
        val classFieldDef = htmlFormField.classFieldDef
        val classFieldName = classFieldDef.classFieldName
        val enumDef = htmlFormField.enumListDef!!

        r.append("""
            |$indent<mat-form-field>
            |$indent    <mat-label>$label</mat-label>
            |$indent    <mat-select formControlName="$classFieldName" multiple>
            |$indent        @for ($classFieldName of ${enumDef.selectOptionsUqcn}; track $classFieldName.name) {
            |$indent            <div [matTooltip]="$classFieldName.description" matTooltipShowDelay="1000">
            |$indent                <mat-option [value]="$classFieldName.name">{{$classFieldName.displayName}}</mat-option>
            |$indent            </div>
            |$indent        }
            |$indent    </mat-select>
            |""".trimMargin())

        r.appendLine("$indent</mat-form-field>")

    }


    // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
    private fun renderReactiveFormMultiSelectForStringValueClassList(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String
    ) {
        val label = htmlFormField.fieldLabel
        val classFieldDef = htmlFormField.classFieldDef
        val classFieldName = classFieldDef.classFieldName
        val enumOptionsDef = htmlFormField.stringValueClassListEnumOptionsDef!!

        r.append("""
            |$indent<mat-form-field>
            |$indent    <mat-label>$label</mat-label>
            |$indent    <mat-select formControlName="$classFieldName" multiple>
            |$indent        @for ($classFieldName of ${enumOptionsDef.selectOptionsUqcn}; track $classFieldName.name) {
            |$indent            <div [matTooltip]="$classFieldName.description" matTooltipShowDelay="1000">
            |$indent                <mat-option [value]="$classFieldName.name">{{$classFieldName.displayName}}</mat-option>
            |$indent            </div>
            |$indent        }
            |$indent    </mat-select>
            |""".trimMargin())

        r.appendLine("$indent</mat-form-field>")

    }


    // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
    private fun renderReactiveFormSelectFieldForEnum(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String
    ) {

        val label = htmlFormField.fieldLabel
        val classFieldDef = htmlFormField.classFieldDef
        val classFieldName = classFieldDef.classFieldName
        val enumFieldType = classFieldDef.fieldType as EnumFieldType
        val enumDef = enumFieldType.enumDef

        r.append("""
            |$indent<mat-form-field>
            |$indent    <mat-label>$label</mat-label>
            |$indent    <mat-select formControlName="$classFieldName">
            |$indent        @for ($classFieldName of ${enumDef.selectOptionsUqcn}; track $classFieldName.name) {
            |$indent            <div [matTooltip]="$classFieldName.description" matTooltipShowDelay="1000">
            |$indent                <mat-option [value]="$classFieldName.name">{{$classFieldName.displayName}}</mat-option>
            |$indent            </div>
            |$indent        }
            |$indent    </mat-select>
            |""".trimMargin())

        if (classFieldDef.hasValidationConstraint(NotNullConstraintDef::class.java)
            || classFieldDef.hasValidationConstraint(NotBlankConstraintDef::class.java)) {
            r.appendLine("$indent    @if (formGroup.controls['$classFieldName'].hasError('required')) {")
            r.appendLine("$indent        <mat-error class=\"maia-form-field-error\">$label is required.</mat-error>")
            r.appendLine("$indent    }")
        }

        if (classFieldDef.isUnique) {
            r.appendLine("$indent    @if (formGroup.controls['$classFieldName'].hasError('notUnique')) {")
            r.appendLine("$indent        <mat-error class=\"maia-form-field-error\">{{ formGroup.controls['$classFieldName'].errors.message }}</mat-error>")
            r.appendLine("$indent    }")
        }

        r.appendLine("$indent</mat-form-field>")

    }


    private fun renderFieldWithTypeahead(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String
    ) {

        val classFieldDef = htmlFormField.classFieldDef
        val typeaheadDef = classFieldDef.typeaheadDef!!
        val classFieldName = classFieldDef.classFieldName

        r.appendLine("$indent<${typeaheadDef.angularComponentSelector}")
        r.appendLine("$indent    [formField]=\"dialogForm.$classFieldName\"")
        r.appendLine("$indent    label=\"${classFieldDef.displayName}\"")

        htmlFormField.placeholder?.let {
            r.appendLine("$indent    placeholder=\"${classFieldDef.formPlaceholderText}\"")
        }

        r.appendLine("$indent></${typeaheadDef.angularComponentSelector}>")

    }


    /**
     * The select of a foreign key to a Selectable Entity. The component shows the field's errors itself.
     *
     * @param sourceIdOf renders the expression for the id of the record that the given source currently holds
     */
    private fun renderFieldWithSelectOptions(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String,
        controlBinding: String,
        sourceIdOf: (SelectSourceDef) -> String
    ) {

        val selector = htmlFormField.selectOptionsDef!!.angularComponentSelector

        r.appendLine("$indent<$selector")
        r.appendLine("$indent    $controlBinding")

        htmlFormField.selectSourceDef?.let { sourceDef ->
            r.appendLine("$indent    [sourceId]=\"${sourceIdOf(sourceDef)}\"")
        }

        r.appendLine("$indent    label=\"${htmlFormField.fieldLabel}\"")

        htmlFormField.placeholder?.let {
            r.appendLine("$indent    placeholder=\"$it\"")
        }

        if (htmlFormField.classFieldDef.nullable) {
            r.appendLine("$indent    clearable")
        }

        r.appendLine("$indent></$selector>")

    }


    /** The value of a typeahead is the picked document, or the text being typed, which has no id. */
    private fun typeaheadIdAccess(fieldDef: ClassFieldDef): String =
        fieldDef.typeaheadDef?.let { "?.${it.esDocIdFieldName}" } ?: ""


    // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
    private fun renderReactiveFormCheckboxField(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String
    ) {

        val classFieldDef = htmlFormField.classFieldDef
        val classFieldName = classFieldDef.classFieldName
        val fieldLabel = htmlFormField.fieldLabel

        r.appendLine("$indent<mat-checkbox")
        r.appendLine("$indent    formControlName=\"$classFieldName\"")
        r.appendLine("$indent    name=\"$classFieldName\"")
        if (classFieldDef.nullable) {
            r.appendLine("$indent    [indeterminate]=\"true\"")
        }
        r.appendLine("$indent>")
        r.appendLine("$indent    ${fieldLabel}")
        r.appendLine("$indent</mat-checkbox>")

    }


    // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
    private fun renderReactiveFormFieldWithTypeahead(
        htmlFormField: AngularFormFieldDef,
        r: AbstractSourceRenderer,
        indent: String
    ) {

        val classFieldDef = htmlFormField.classFieldDef
        val typeaheadDef = classFieldDef.typeaheadDef!!
        val classFieldName = classFieldDef.classFieldName

        r.appendLine("$indent<${typeaheadDef.angularComponentSelector}")
        r.appendLine("$indent    formControlName=\"$classFieldName\"")
        r.appendLine("$indent    label=\"${classFieldDef.displayName}\"")

        htmlFormField.placeholder?.let {
            r.appendLine("$indent    placeholder=\"${classFieldDef.formPlaceholderText}\"")
        }

        r.appendLine("$indent></${typeaheadDef.angularComponentSelector}>")

    }


}
