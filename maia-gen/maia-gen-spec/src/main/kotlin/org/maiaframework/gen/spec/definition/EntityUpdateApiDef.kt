package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.flags.DelegateFormSubmission
import org.maiaframework.gen.spec.definition.flags.EmitEventsOnError
import org.maiaframework.gen.spec.definition.flags.EmitEventsOnSuccess
import org.maiaframework.gen.spec.definition.flags.InlineFormOrDialog
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldName
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.util.TreeSet

class EntityUpdateApiDef(
    entityDef: EntityDef,
    val crudApiDef: CrudApiDef,
    private val moduleName: ModuleName?,
    private val angularFormSystem: AngularFormSystem
) : AbstractEntityApiDef(entityDef) {


    private val dtoBaseName = DtoBaseName(this.entityDef.entityBaseName.withSuffix("Update").value)


    private val angularComponentBaseName = AngularComponentBaseName(this.entityDef.entityBaseName.value)


    val timestampedJoinRequestDtosByAssociation: Map<ManyToManyEntityDef, RequestDtoDef> by lazy {
        entityDef.entityCrudApiDef?.createApiDef
            ?.timestampedJoinRequestDtosByAssociation
            ?: emptyMap()
    }


    val formGroupFields = this.entityDef.allEntityFields
        .filter { entityFieldDef ->
            val classFieldDef = entityFieldDef.classFieldDef
            val classFieldName = classFieldDef.classFieldName
            (classFieldName != ClassFieldName.createdTimestamp && classFieldName != ClassFieldName.lastModifiedTimestamp)
        }.map { angularFormFieldDefFor(it) }


    val editHtmlFormFields: List<AngularFormFieldDef> = this.entityDef.allEntityFields
        .filter { entityFieldDef ->
            val classFieldDef = entityFieldDef.classFieldDef
            val classFieldName = classFieldDef.classFieldName
            !entityFieldDef.isPrimaryKey.value
                && !entityFieldDef.isVersionField
                && classFieldName != ClassFieldName.createdTimestamp
                && classFieldName != ClassFieldName.lastModifiedTimestamp
                && classFieldDef.displayName != null
        }
        .map { angularFormFieldDefFor(it) }


    val htmlFormFields: List<AngularFormFieldDef> = this.entityDef.allEntityFields
        .filter { entityFieldDef -> entityFieldDef.classFieldDef.isEditableByUser.value }
        .map { angularFormFieldDefFor(it) }


    private fun angularFormFieldDefFor(entityFieldDef: EntityFieldDef): AngularFormFieldDef {

        val classFieldDef = entityFieldDef.classFieldDef
        val selectSourceFieldDef = selectSourceFieldDefFor(entityFieldDef)

        return AngularFormFieldDef(
            dtoBaseName,
            classFieldDef,
            classFieldDef.displayName?.let { name -> FieldLabel(name.value) },
            renderFieldLabel = true,
            classFieldDef.formPlaceholderText,
            HtmlInputType.text,
            autoFocus = false,
            autocomplete = null,
            entityFieldDef.typeaheadRequiredValidatorFunctionName.takeIf { classFieldDef.typeaheadDef != null },
            if (classFieldDef.typeaheadDef != null) entityFieldDef.typeaheadRequiredValidatorTypescriptImport else null,
            asyncValidatorDef = this.entityDef.findUniqueDatabaseIndexDefFor(classFieldDef.classFieldName)?.asyncValidator,
            selectSourceFieldDef = selectSourceFieldDef?.classFieldDef,
            selectSourceIsReadOnly = selectSourceFieldDef != null && !selectSourceFieldDef.classFieldDef.isEditableByUser.value
        )

    }


    /** The source of a dependent select (ADR-0020), or null if this form does not offer the field as one. */
    private fun selectSourceFieldDefFor(entityFieldDef: EntityFieldDef): EntityFieldDef? {

        return this.entityDef.selectSourceFieldDefFor(entityFieldDef)
            ?.takeIf { entityFieldDef.classFieldDef.isEditableByUser.value && loadsReferenceOf(it) }

    }


    /**
     * True if the form knows which record this foreign key refers to. A signal form shows a read-only one from the fetched
     * DTO. The form model gets the current value only of one offered as a select or a typeahead, not of one shown as a text
     * box for the id.
     */
    fun loadsReferenceOf(foreignKey: EntityFieldDef): Boolean {

        val isReadOnly = !foreignKey.classFieldDef.isEditableByUser.value

        return (isReadOnly && angularFormSystem == AngularFormSystem.SIGNAL)
            || foreignKey.classFieldDef.typeaheadDef != null
            || foreignKey.foreignKeyFieldDef?.selectOptionsDef != null
            || selectSourceFieldDefFor(foreignKey) != null

    }


    private val dtoFields: List<RequestDtoFieldDef> by lazy { this.entityDef.allEntityFields
        .filter { it.classFieldDef.isEditableByUser.value || it.isPrimaryKey.value || it.isVersionField }
        .map { it.classFieldDef }
        .map { RequestDtoFieldDef(it, this.entityDef.findUniqueDatabaseIndexDefFor(it.classFieldName)) }
        .plus(
            entityDef.manyToManyAssociations.map { manyToManyEntityDef ->
                val otherSide = manyToManyEntityDef.otherSideFrom(entityDef)
                if (manyToManyEntityDef.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP) {
                    val joinDtoDef = timestampedJoinRequestDtosByAssociation[manyToManyEntityDef]
                        ?: error("No timestamped join DTO for association ${manyToManyEntityDef.entityDef.entityBaseName} — entity ${entityDef.entityBaseName} has an update API but no create API")
                    RequestDtoFieldDef(
                        ClassFieldDef.aClassField(
                            "${otherSide.fieldName}Entities",
                            FieldTypes.list(FieldTypes.requestDto(joinDtoDef))
                        ).nullable().build(), null
                    )
                } else {
                    RequestDtoFieldDef(
                        ClassFieldDef.aClassField(
                            "${otherSide.fieldName}EntityIds",
                            FieldTypes.list(otherSide.entityDef.primaryKeyFields.first().classFieldDef.fieldType)
                        ).nullable().build(), null
                    )
                }
            }
        )
    }


    val preAuthorizeExpression = this.crudApiDef.authorityDef?.let { PreAuthorizeExpression("hasAuthority('$it')") }


    override val requestDtoDef by lazy { RequestDtoDef(
        dtoBaseName,
        packageName = entityDef.packageName,
        dtoFieldDefs = this.dtoFields,
        preAuthorizeExpression = preAuthorizeExpression,
        moduleName = moduleName,
        useJakartaValueConstraints = !entityDef.hasEntityValidator
    ) }


    val inlineEditDtoDefs: List<InlineEditDtoDef>
        get() = this.entityDef.allUserEditableFields
            .map { entityFieldDef ->

                val requestDtoFieldDefs = this.entityDef.primaryKeyFields
                    .plus(this.entityDef.versionField)
                    .plus(entityFieldDef)
                    .filterNotNull()
                    .map {
                        RequestDtoFieldDef(
                            it.classFieldDef,
                            this.entityDef.findUniqueDatabaseIndexDefFor(it.classFieldName)
                        )
                    }

                val inlineEditDtoBaseName = DtoBaseName(this.dtoBaseName.value + "_" + entityFieldDef.classFieldName)
                val requestDtoDef = RequestDtoDef(
                    dtoBaseName = inlineEditDtoBaseName,
                    packageName = this.entityDef.packageName,
                    dtoFieldDefs = requestDtoFieldDefs,
                    preAuthorizeExpression = this.preAuthorizeExpression,
                    moduleName = moduleName,
                    useJakartaValueConstraints = !this.entityDef.hasEntityValidator
                )
                InlineEditDtoDef(requestDtoDef, entityFieldDef)

            }


    private val modulePath = if (moduleName == null) "" else "${moduleName.value}/"


    val endpointUrl = "/api/${modulePath}${this.entityDef.entityBaseName.toKebabCase()}/update"


    override val angularDialogComponentNames = AngularComponentNames(this.entityDef.packageName, "${entityDef.entityBaseName}EditDialog")


    override val angularFormComponentNames = AngularComponentNames(this.entityDef.packageName, "${entityDef.entityBaseName}EditForm")


    private val entityIdInjectType = if (entityDef.hasCompositePrimaryKey) {
        val parts = entityDef.primaryKeyClassFields.joinToString(", ") { field ->
            val tsType = when (field.unqualifiedToString) {
                "Int", "Long" -> "number"
                else -> "string"
            }
            "${field.classFieldName.value}: $tsType"
        }
        "{$parts}"
    } else {
        "string"
    }


    val angularDialogDef by lazy { AngularFormDef(
        angularComponentBaseName,
        requestDtoDef,
        TreeSet(),
        htmlFormFields,
        formGroupFields,
        delegateFormSubmission = DelegateFormSubmission.FALSE,
        emitEventOnSuccess = EmitEventsOnSuccess.FALSE,
        emitEventOnError = EmitEventsOnError.FALSE,
        onSuccessUrl = null,
        submitButtonText = null,
        InlineFormOrDialog.DIALOG,
        FormPurpose.edit,
        context = crudApiDef.context,
        dialogTitle = null,
        multiFieldDatabaseIndexDefs = entityDef.multiFieldUniqueIndexDefs,
        onSubmitServiceFunctionName = "edit",
        entityDef.crudAngularComponentNames.serviceTypescriptImport,
        angularFormSystem,
        fetchForEditDtoDef = entityDef.fetchForEditDtoDef,
        entityIdInjectType = entityIdInjectType,
        readOnlyFormFields = editHtmlFormFields.filter { !it.isEditable },
        conditionalPresenceRuleDefs = entityDef.conditionalPresenceRuleDefs
    ) }


}
