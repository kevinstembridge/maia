package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.definition.flags.TextCase
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.EnumFieldType
import org.maiaframework.gen.spec.definition.lang.ListFieldType
import org.maiaframework.gen.spec.definition.lang.TypescriptImport
import org.maiaframework.gen.spec.definition.validation.AbstractValidationConstraintDef
import org.maiaframework.gen.spec.definition.validation.NotEmptyConstraintDef
import org.maiaframework.gen.spec.definition.validation.NotNullConstraintDef


class AngularFormFieldDef(
    private val dtoBaseName: DtoBaseName,
    val classFieldDef: ClassFieldDef,
    val fieldLabel: FieldLabel?,
    val renderFieldLabel: Boolean,
    val placeholder: FormPlaceholderText?,
    val htmlInputType: HtmlInputType,
    val autoFocus: Boolean,
    val autocomplete: FormAutocompleteText?,
    val typeaheadRequiredValidatorFunctionName: String?,
    val typeaheadRequiredValidatorTypescriptImport: TypescriptImport?,
    val asyncValidatorDef: AsyncValidatorDef?,
    /**
     * Set only for a foreign key to a split Selectable Entity (ADR-0020) that the form offers as a select: the field whose
     * record decides which of the lists is offered.
     */
    val selectSourceFieldDef: ClassFieldDef? = null,
    /** True on an edit form that shows the source without letting the user change it, so that it is not in the form model. */
    val selectSourceIsReadOnly: Boolean = false
) {


    val isEnum = classFieldDef.isEnum


    val isEnumList = classFieldDef.isEnumList


    val isTypeahead = classFieldDef.typeaheadDef != null


    /** Set if the field is a foreign key that a form offers as a select. Its value is the id of the picked record. */
    val selectOptionsDef: SelectOptionsDef? = classFieldDef.foreignKeyFieldDef?.let {
        if (selectSourceFieldDef == null) it.selectOptionsDef else it.splitSelectOptionsDef
    }


    /** An optional select with nothing picked is null, as it is once cleared. */
    val initialFormValue: String? = if (selectOptionsDef != null && classFieldDef.nullable) "null" else classFieldDef.defaultFormFieldValue


    val isUuid = classFieldDef.fieldType.isUuid && !isTypeahead


    val fieldType = classFieldDef.fieldType


    val fieldName = classFieldDef.classFieldName


    val enumDef: EnumDef? = when (this.classFieldDef.fieldType) {
        is EnumFieldType -> this.classFieldDef.fieldType.enumDef
        else -> null
    }


    val enumListDef: EnumDef? = when {
        classFieldDef.isEnumList -> ((classFieldDef.fieldType as ListFieldType).parameterFieldType as EnumFieldType).enumDef
        else -> null
    }


    val stringValueClassListEnumOptionsDef: EnumOptionsDef? =
        if (classFieldDef.isStringValueClassListWithEnumOptions) classFieldDef.enumOptionsDef else null


    val isRequired: Boolean
        get() = hasValidationConstraint(NotNullConstraintDef::class.java) || hasValidationConstraint(NotEmptyConstraintDef::class.java)


    val isCreatable = this.classFieldDef.isCreatableByUser.value


    val isEditable: Boolean = this.classFieldDef.isEditableByUser.value


    val fieldKey: String = this.dtoBaseName.toString() + "_" + fieldName


    val linksToAField = this.classFieldDef.fieldLinkedTo != null


    fun hasValidationConstraint(type: Class<out AbstractValidationConstraintDef>): Boolean {

        return this.classFieldDef.hasValidationConstraint(type)

    }


    fun hasAnyValidationConstraint(): Boolean {

        return this.classFieldDef.hasAnyValidationConstraint()

    }


    val inputEventText = when (classFieldDef.textCase) {
        TextCase.ORIGINAL -> null
        TextCase.LOWER -> "(input)=\"formGroup.controls['${classFieldDef.classFieldName}'].setValue(formGroup.controls['${classFieldDef.classFieldName}'].value.toLowerCase())\""
        TextCase.UPPER -> "(input)=\"formGroup.controls['${classFieldDef.classFieldName}'].setValue(formGroup.controls['${classFieldDef.classFieldName}'].value.toUpperCase())\""
    }



    /** The same case conversion for a signal form, where the control is `dialogForm.<field>` and its value is a writable signal. */
    val signalFormInputEventText = when (classFieldDef.textCase) {
        TextCase.ORIGINAL -> null
        TextCase.LOWER -> "(input)=\"dialogForm.${classFieldDef.classFieldName}().value.set(dialogForm.${classFieldDef.classFieldName}().value().toLowerCase())\""
        TextCase.UPPER -> "(input)=\"dialogForm.${classFieldDef.classFieldName}().value.set(dialogForm.${classFieldDef.classFieldName}().value().toUpperCase())\""
    }


}
