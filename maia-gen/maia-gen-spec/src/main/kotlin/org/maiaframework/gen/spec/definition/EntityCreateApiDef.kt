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


class EntityCreateApiDef(
    entityDef: EntityDef,
    val crudApiDef: CrudApiDef,
    moduleName: ModuleName?,
    angularFormSystem: AngularFormSystem
) : AbstractEntityApiDef(entityDef) {


    private val dtoBaseName = DtoBaseName(this.entityDef.entityBaseName.withSuffix("Create").value)


    private val angularComponentBaseName = AngularComponentBaseName(this.entityDef.entityBaseName.value)


    val timestampedJoinRequestDtosByAssociation: Map<ManyToManyEntityDef, RequestDtoDef> by lazy {
        entityDef.manyToManyAssociations
            .filter { it.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP }
            .associateWith { m2m ->
                val otherSide = m2m.otherSideFrom(entityDef)
                val thisSideFieldName = m2m.idFieldName(entityDef)
                val extraFields = m2m.entityDef.allFieldsRequiredInCreateRequest
                    .filterNot { it.classFieldDef.classFieldName.value == thisSideFieldName }
                    .filterNot { it.classFieldDef.classFieldName.value == otherSide.fieldName }
                    .filterNot { it.classFieldDef.classFieldName.value == "effectiveFrom" }
                    .filterNot { it.classFieldDef.classFieldName.value == "effectiveTo" }
                RequestDtoDef(
                    dtoBaseName = DtoBaseName("${otherSide.displayName.replace(" ", "")}Join"),
                    packageName = entityDef.packageName,
                    dtoFieldDefs = listOf(
                        RequestDtoFieldDef(
                            ClassFieldDef.aClassField("id", FieldTypes.uuid).nullable().build(),
                            null
                        ),
                        RequestDtoFieldDef(
                            ClassFieldDef.aClassField(
                                "${otherSide.fieldName}EntityId",
                                otherSide.entityDef.primaryKeyFields.first().classFieldDef.fieldType
                            ).build(),
                            null
                        ),
                        RequestDtoFieldDef(
                            ClassFieldDef.aClassField("effectiveFrom", FieldTypes.instant).nullable().build(),
                            null
                        ),
                        RequestDtoFieldDef(
                            ClassFieldDef.aClassField("effectiveTo", FieldTypes.instant).nullable().build(),
                            null
                        )
                    ) + extraFields.map { RequestDtoFieldDef(it.classFieldDef, null) },
                    preAuthorizeExpression = null,
                    moduleName = moduleName
                )
            }
    }


    val manyToManyTimestampedJoinRequestDtoDefs: List<RequestDtoDef> by lazy {
        timestampedJoinRequestDtosByAssociation.values.toList()
    }


    val htmlFormFields = this.entityDef.allEntityFields
        .filter { field -> field.isCreatableByUser.value }
        .map { entityFieldDef ->

            val classFieldDef = entityFieldDef.classFieldDef

            val typeaheadRequiredValidatorFunctionName = if (classFieldDef.typeaheadDef != null) {
                entityFieldDef.typeaheadRequiredValidatorFunctionName
            } else {
                null
            }

            val typeaheadRequiredValidatorTypescriptImport = if (classFieldDef.typeaheadDef != null) {
                entityFieldDef.typeaheadRequiredValidatorTypescriptImport
            } else {
                null
            }

            val fieldLabel = classFieldDef.displayName?.let { FieldLabel(it.value) }
                ?: throw RuntimeException("No field label or display name provided for field named [${classFieldDef.classFieldName}] on entity ${entityDef.entityBaseName} ")

            AngularFormFieldDef(
                dtoBaseName,
                classFieldDef,
                fieldLabel,
                renderFieldLabel = true,
                classFieldDef.formPlaceholderText,
                HtmlInputType.text,
                autoFocus = false,
                autocomplete = null,
                typeaheadRequiredValidatorFunctionName,
                typeaheadRequiredValidatorTypescriptImport,
                asyncValidatorDef = this.entityDef.findUniqueDatabaseIndexDefFor(classFieldDef.classFieldName)?.asyncValidator,
                selectSourceDef = this.entityDef.selectSourceFieldDefFor(entityFieldDef)
                    ?.takeIf { it.isCreatableByUser.value }
                    ?.let { SelectSourceDef(it.classFieldDef, isReadOnly = false) }
            )

        }


    private val dtoFields by lazy { this.entityDef.allEntityFields
        .asSequence()
        .filterNot { it.isDerived.value }
        .filterNot { it.isHardcoded.value }
        .map { it.classFieldDef }
        .plus(crudApiDef.context?.let {
            ClassFieldDef(
                classFieldName = ClassFieldName("context"),
                fieldType = FieldTypes.requestDto(it)
            )
        }).filterNotNull()
        .filter { field ->
            val classFieldName = field.classFieldName
            (
                classFieldName != ClassFieldName.id
                && classFieldName != ClassFieldName.createdById
                && classFieldName != ClassFieldName.createdByUsername
                && classFieldName != ClassFieldName.createdTimestamp
                && classFieldName != ClassFieldName.version
                && classFieldName != ClassFieldName.lastModifiedById
                && classFieldName != ClassFieldName.lastModifiedByUsername
                && classFieldName != ClassFieldName.lastModifiedTimestamp
                && classFieldName != ClassFieldName.lifecycleState
            )
        }.map { RequestDtoFieldDef(
            it,
            databaseIndexDef = this.entityDef.findUniqueDatabaseIndexDefFor(it.classFieldName
            )
        )}.toList()
        .plus(
            entityDef.manyToManyAssociations.map { manyToManyEntityDef ->
                val otherSide = manyToManyEntityDef.otherSideFrom(entityDef)
                if (manyToManyEntityDef.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP) {
                    val joinDtoDef = timestampedJoinRequestDtosByAssociation[manyToManyEntityDef]!!
                    val classFieldDef = ClassFieldDef.aClassField(
                        "${otherSide.fieldName}Entities",
                        FieldTypes.list(FieldTypes.requestDto(joinDtoDef))
                    ).nullable().build()
                    RequestDtoFieldDef(classFieldDef, null)
                } else {
                    val classFieldDef = ClassFieldDef.aClassField(
                        "${otherSide.fieldName}EntityIds",
                        FieldTypes.list(otherSide.entityDef.primaryKeyFields.first().classFieldDef.fieldType)
                    ).nullable().build()
                    RequestDtoFieldDef(classFieldDef, null)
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


    private val modulePath = if (moduleName == null) "" else "${moduleName.value}/"


    val endpointUrl = "/api/$modulePath${this.entityDef.entityBaseName.toKebabCase()}/create"


    override val angularDialogComponentNames = AngularComponentNames(this.entityDef.packageName, "${entityDef.entityBaseName}CreateDialog")


    override val angularFormComponentNames = AngularComponentNames(this.entityDef.packageName, "${entityDef.entityBaseName}CreateForm")


    val angularDialogComponentHtmlFilePath = angularDialogComponentNames.htmlRenderedFilePath


    val angularEntityFormComponentHtmlFilePath = angularFormComponentNames.htmlRenderedFilePath


    val angularDialogScssPath = angularDialogComponentNames.componentScssRenderedFilePath


    val angularDialogDef by lazy { AngularFormDef(
        angularComponentBaseName,
        requestDtoDef,
        featureNames = TreeSet(),
        htmlFormFields,
        htmlFormFields,
        delegateFormSubmission = DelegateFormSubmission.FALSE,
        emitEventOnSuccess = EmitEventsOnSuccess.FALSE,
        emitEventOnError = EmitEventsOnError.FALSE,
        onSuccessUrl = null,
        submitButtonText = null,
        InlineFormOrDialog.DIALOG,
        FormPurpose.create,
        context = crudApiDef.context,
        dialogTitle = null,
        multiFieldDatabaseIndexDefs = entityDef.multiFieldUniqueIndexDefs,
        onSubmitServiceFunctionName = "create",
        entityDef.crudAngularComponentNames.serviceTypescriptImport,
        angularFormSystem,
        conditionalPresenceRuleDefs = entityDef.conditionalPresenceRuleDefs
    ) }


}
