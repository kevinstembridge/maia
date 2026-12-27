package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.AngularFormFieldDef
import org.maiaframework.gen.spec.definition.TypescriptImports
import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.FieldType
import org.maiaframework.gen.spec.definition.lang.FieldTypes.isBooleanBased
import org.maiaframework.gen.spec.definition.lang.TypescriptImport
import org.maiaframework.gen.spec.definition.validation.EmailConstraintDef
import org.maiaframework.gen.spec.definition.validation.NotBlankConstraintDef
import org.maiaframework.gen.spec.definition.validation.UrlConstraintDef

// TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
object FormControlRendererHelper {


    fun renderFormControlFor(
        angularFormFieldDef: AngularFormFieldDef,
        formPurpose: FormPurpose?,
        indentSize: Int = 8,
        appendLine: (String) -> Unit,
        addImportFor: (FieldType) -> Unit,
        addTypescriptImport: (TypescriptImport) -> Unit,
    ) {

        val indent = "".padStart(indentSize, ' ')

        val classFieldDef = angularFormFieldDef.classFieldDef

        if (formPurpose == FormPurpose.edit && classFieldDef.isEditableByUser.value == false) {
            addImportFor(classFieldDef.fieldType)
            appendLine("${indent}${classFieldDef.classFieldName}: new FormControl({value: ${angularFormFieldDef.initialFormValue}, disabled: true}),")
            return
        }

        val validators = if (angularFormFieldDef.typeaheadRequiredValidatorFunctionName != null) {
            if (classFieldDef.nullable) emptyList() else listOf("${angularFormFieldDef.typeaheadRequiredValidatorFunctionName}()")
        } else if (angularFormFieldDef.selectOptionsDef != null) {
            if (classFieldDef.nullable) emptyList() else listOf("Validators.required")
        } else {
            determineValidatorsFor(classFieldDef, addTypescriptImport)
        }

        val asyncValidators = determineAsyncValidatorsFor(angularFormFieldDef, formPurpose)

        val optionFields = mutableMapOf<String, String>()
        optionFields["updateOn"] = "'change'"

        if (validators.isNotEmpty()) {
            optionFields["validators"] = "[${validators.joinToString(", ")}]"
        }

        if (asyncValidators.isNotEmpty()) {
            optionFields["asyncValidators"] = "[${asyncValidators.joinToString(", ")}]"
            // TODO This should probably be 'blur' but that results in a new value not being submitted
            //  to the back end if you edit the field and hit enter without first tabbing out of the field (blurring)
            optionFields["updateOn"] = "'change'"
        }

        if (classFieldDef.fieldType.isBooleanBased() && classFieldDef.nullable == false) {
            optionFields["nonNullable"] = "true"
        }

        val controlOptions = optionFields.entries.map { entry -> "${entry.key}: ${entry.value}" }.joinToString(prefix = "{ ", separator = ", ", postfix = " }")

        val initialValue = angularFormFieldDef.initialFormValue

        appendLine("${indent}${classFieldDef.classFieldName}: new FormControl($initialValue, $controlOptions),")

    }


    private fun determineValidatorsFor(classFieldDef: ClassFieldDef, addImport: (TypescriptImport) -> Unit): List<String> {

        val validators = mutableListOf<String>()

        if (classFieldDef.hasValidationConstraint(NotBlankConstraintDef::class.java)) {
            validators.add("Validators.required")
        }

        if (classFieldDef.hasValidationConstraint(EmailConstraintDef::class.java)) {
            validators.add("Validators.email")
        }

        if (classFieldDef.hasValidationConstraint(UrlConstraintDef::class.java)) {
            addImport(TypescriptImports.customValidators)
            validators.add("CustomValidators.url")
        }

        classFieldDef.lengthConstraint?.min?.let { minLength ->
            validators.add("Validators.minLength($minLength)")
        }

        classFieldDef.lengthConstraint?.max?.let { maxLength ->
            validators.add("Validators.maxLength($maxLength)")
        }

        return validators

    }


    /** Whether the form's validator must be told the fetched value, so the component has to keep the fetched DTO. */
    fun comparesWithOwnValue(angularFormFieldDef: AngularFormFieldDef, formPurpose: FormPurpose?): Boolean =
        formPurpose == FormPurpose.edit && angularFormFieldDef.asyncValidatorDef?.ignoresCase == true


    private fun determineAsyncValidatorsFor(angularFormFieldDef: AngularFormFieldDef, formPurpose: FormPurpose?): List<String> {

        val asyncValidatorDef = angularFormFieldDef.asyncValidatorDef ?: return emptyList()
        val validator = "this.${asyncValidatorDef.validatorFieldName}"

        return if (comparesWithOwnValue(angularFormFieldDef, formPurpose)) {
            listOf("control => $validator.validate(control, this.fetchedDto?.${angularFormFieldDef.classFieldDef.classFieldName})")
        } else {
            listOf("$validator.validate.bind($validator)")
        }

    }


}
