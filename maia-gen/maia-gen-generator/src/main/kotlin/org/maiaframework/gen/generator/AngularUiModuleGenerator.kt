package org.maiaframework.gen.generator

import org.maiaframework.gen.renderers.ui.AgGridBlotterComponentRenderer
import org.maiaframework.gen.renderers.ui.AgGridBlotterHtmlRenderer
import org.maiaframework.gen.renderers.ui.AgGridDatasourceRenderer
import org.maiaframework.gen.renderers.ui.AngularFormServiceRenderer
import org.maiaframework.gen.renderers.ui.AngularReactiveFormComponentRenderer
import org.maiaframework.gen.renderers.ui.AngularSignalFormComponentRenderer
import org.maiaframework.gen.renderers.ui.AsyncValidatorRenderer
import org.maiaframework.gen.renderers.ui.AuthApiServiceRenderer
import org.maiaframework.gen.renderers.ui.AuthGuardRenderer
import org.maiaframework.gen.renderers.ui.AuthServiceTypescriptRenderer
import org.maiaframework.gen.renderers.ui.BlotterComponentRenderer
import org.maiaframework.gen.renderers.ui.BlotterHtmlRenderer
import org.maiaframework.gen.renderers.ui.BlotterPageComponentRenderer
import org.maiaframework.gen.renderers.ui.BlotterPageHtmlRenderer
import org.maiaframework.gen.renderers.ui.BlotterRoutesRenderer
import org.maiaframework.gen.renderers.ui.BlotterScssRenderer
import org.maiaframework.gen.renderers.ui.BlotterServiceTypescriptRenderer
import org.maiaframework.gen.renderers.ui.CheckForeignKeyReferencesDialogComponentRenderer
import org.maiaframework.gen.renderers.ui.CheckForeignKeyReferencesDialogHtmlRenderer
import org.maiaframework.gen.renderers.ui.CurrentUserStoreRenderer
import org.maiaframework.gen.renderers.ui.DataClassTypescriptRenderer
import org.maiaframework.gen.renderers.ui.DtoCrudServiceTypescriptRenderer
import org.maiaframework.gen.renderers.ui.EntityCreateDialogHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityCreateDialogReactiveFormHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityCreateDialogScssRenderer
import org.maiaframework.gen.renderers.ui.EntityCreateFormHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityCreateSignalFormHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityCreateFormPageComponentRenderer
import org.maiaframework.gen.renderers.ui.EntityCreateFormScssRenderer
import org.maiaframework.gen.renderers.ui.EntityCreatePageHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityCreateReactiveFormHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityCrudRoutesRenderer
import org.maiaframework.gen.renderers.ui.EntityDeleteDialogComponentRenderer
import org.maiaframework.gen.renderers.ui.EntityDeleteDialogHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityDetailDtoServiceTypescriptRenderer
import org.maiaframework.gen.renderers.ui.EntityDetailViewComponentRenderer
import org.maiaframework.gen.renderers.ui.EntityDetailViewContentHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityDetailViewPageComponentRenderer
import org.maiaframework.gen.renderers.ui.EntityDetailViewPageHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityEditDialogHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityEditDialogScssRenderer
import org.maiaframework.gen.renderers.ui.EntityEditFormPageComponentRenderer
import org.maiaframework.gen.renderers.ui.EntityEditFormScssRenderer
import org.maiaframework.gen.renderers.ui.EntityEditPageHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityEditReactiveDialogHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityEditReactiveFormHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityEditSignalFormHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityHistoryBlotterAgGridDatasourceRenderer
import org.maiaframework.gen.renderers.ui.EntityHistoryBlotterComponentRenderer
import org.maiaframework.gen.renderers.ui.EntityHistoryBlotterHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityHistoryBlotterPageComponentRenderer
import org.maiaframework.gen.renderers.ui.EntityHistoryBlotterPageHtmlRenderer
import org.maiaframework.gen.renderers.ui.EntityHistoryBlotterRowDtoTypescriptRenderer
import org.maiaframework.gen.renderers.ui.EntityHistoryBlotterServiceRenderer
import org.maiaframework.gen.renderers.ui.EnumSelectionOptionsTypescriptRenderer
import org.maiaframework.gen.renderers.ui.EnumTypescriptRenderer
import org.maiaframework.gen.renderers.ui.ForeignKeyReferenceServiceRenderer
import org.maiaframework.gen.renderers.ui.ForeignKeyReferencesExistResponseDtoRenderer
import org.maiaframework.gen.renderers.ui.FormHtmlRenderer
import org.maiaframework.gen.renderers.ui.SignalFormHtmlRenderer
import org.maiaframework.gen.renderers.ui.FormScssRenderer
import org.maiaframework.gen.renderers.ui.ManyToManyChipFieldDef
import org.maiaframework.gen.renderers.ui.ManyToManyTimestampedFieldDef
import org.maiaframework.gen.renderers.ui.SearchDtoServiceTypescriptRenderer
import org.maiaframework.gen.renderers.ui.SigninRequestDtoRenderer
import org.maiaframework.gen.renderers.ui.TimelineBlotterAgGridDatasourceRenderer
import org.maiaframework.gen.renderers.ui.TimelineBlotterComponentRenderer
import org.maiaframework.gen.renderers.ui.TimelineBlotterHtmlRenderer
import org.maiaframework.gen.renderers.ui.TimelineBlotterPageComponentRenderer
import org.maiaframework.gen.renderers.ui.TimelineBlotterPageHtmlRenderer
import org.maiaframework.gen.renderers.ui.TimelineBlotterRowDtoTypescriptRenderer
import org.maiaframework.gen.renderers.ui.SelectOptionsAngularComponentRenderer
import org.maiaframework.gen.renderers.ui.SelectOptionsAngularServiceRenderer
import org.maiaframework.gen.renderers.ui.TypeaheadAngularComponentRenderer
import org.maiaframework.gen.renderers.ui.TypeaheadAngularServiceRenderer
import org.maiaframework.gen.renderers.ui.TypeaheadFieldValidatorRenderer
import org.maiaframework.gen.renderers.ui.TypescriptInterfaceDtoRenderer
import org.maiaframework.gen.renderers.ui.UserSummaryDtoRenderer
import org.maiaframework.gen.spec.definition.AngularComponentNames
import org.maiaframework.gen.spec.definition.AngularFormDef
import org.maiaframework.gen.spec.definition.AngularFormSystem
import org.maiaframework.gen.spec.definition.BlotterPageDef
import org.maiaframework.gen.spec.definition.EffectiveRangeDateType
import org.maiaframework.gen.spec.definition.EntityCreateApiDef
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityUpdateApiDef
import org.maiaframework.gen.spec.definition.ManyToManyEntityDef
import org.maiaframework.gen.spec.definition.RequestDtoDef
import org.maiaframework.gen.spec.definition.flags.SearchModelType
import org.maiaframework.gen.spec.definition.flags.DelegateFormSubmission
import org.maiaframework.gen.spec.definition.flags.EmitEventsOnError
import org.maiaframework.gen.spec.definition.flags.EmitEventsOnSuccess
import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.flags.InlineFormOrDialog
import org.maiaframework.gen.spec.definition.lang.ClassDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.Uqcn


fun main(args: Array<String>) {

    try {

        val moduleGeneratorFixture = ModuleGeneratorFixture.from(args)
        val moduleGenerator = AngularUiModuleGenerator(moduleGeneratorFixture.maiaGenerationContext)
        moduleGenerator.generateSource(moduleGeneratorFixture.applicationModelDef)

    } catch (throwable: Throwable) {
        throwable.printStackTrace()
    }

}


class AngularUiModuleGenerator(
    maiaGenerationContext: MaiaGenerationContext
): AbstractModuleGenerator(
    maiaGenerationContext
) {

    private val typeaheadByEntityDef by lazy {
        this.applicationModelDef.typeaheadDefs
            .mapNotNull { td -> td.esDocDef.entityDef?.let { it to td } }
            .toMap()
    }


    // TODO MTM: This should live in the model somewhere, not in the generator
    private fun manyToManyChipFieldsFor(
        entityDef: EntityDef,
        associations: List<ManyToManyEntityDef>
    ): List<ManyToManyChipFieldDef> {

        return associations
            .filter { it.entityDef.effectiveRangeDef?.dateType != EffectiveRangeDateType.TIMESTAMP }
            .mapNotNull { m2m ->
                val otherSide = m2m.otherSideFrom(entityDef)
                val typeaheadDef = typeaheadByEntityDef[otherSide.entityDef] ?: return@mapNotNull null
                ManyToManyChipFieldDef(entityDef, m2m, typeaheadDef)
            }

    }


    private fun manyToManyChipFieldsForEdit(
        entityDef: EntityDef,
        associations: List<ManyToManyEntityDef>
    ): List<ManyToManyChipFieldDef> {

        return associations
            .filter { it.entityDef.effectiveRangeDef?.dateType != EffectiveRangeDateType.TIMESTAMP }
            .mapNotNull { m2m ->
                val otherSide = m2m.otherSideFrom(entityDef)
                val typeaheadDef = typeaheadByEntityDef[otherSide.entityDef] ?: return@mapNotNull null
                ManyToManyChipFieldDef(entityDef, m2m, typeaheadDef)
            }

    }


    private fun manyToManyTimestampedFieldsForEdit(
        entityDef: EntityDef,
        associations: List<ManyToManyEntityDef>
    ): List<ManyToManyTimestampedFieldDef> {

        val updateApiDef = entityDef.entityCrudApiDef?.updateApiDef ?: return emptyList()
        return associations
            .filter { it.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP }
            .mapNotNull { m2m ->
                val otherSide = m2m.otherSideFrom(entityDef)
                val typeaheadDef = typeaheadByEntityDef[otherSide.entityDef] ?: return@mapNotNull null
                val joinDtoDef = updateApiDef.timestampedJoinRequestDtosByAssociation[m2m] ?: return@mapNotNull null
                ManyToManyTimestampedFieldDef(entityDef, m2m, typeaheadDef, joinDtoDef)
            }

    }


    private fun manyToManyTimestampedFieldsFor(
        entityDef: EntityDef,
        associations: List<ManyToManyEntityDef>
    ): List<ManyToManyTimestampedFieldDef> {

        val createApiDef = entityDef.entityCrudApiDef?.createApiDef ?: return emptyList()
        return associations
            .filter { it.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP }
            .mapNotNull { m2m ->
                val otherSide = m2m.otherSideFrom(entityDef)
                val typeaheadDef = typeaheadByEntityDef[otherSide.entityDef] ?: return@mapNotNull null
                val joinDtoDef = createApiDef.timestampedJoinRequestDtosByAssociation[m2m] ?: return@mapNotNull null
                ManyToManyTimestampedFieldDef(entityDef, m2m, typeaheadDef, joinDtoDef)
            }

    }


    override fun onGenerateSource() {

        processCrudApiDefs()
        renderAgGridDataSources()
        renderAngularForms()
        renderAsyncValidatorsForIndexes()
        renderAuthorityEnum()
        renderCommonModel()
        renderCrudServices()
        renderBlotterHtml()
        renderDtoServices()
        renderBlotterComponents()
        renderDtosForAsyncValidation()
        renderDtosForFormDefs()
//        renderEntityCreateDialogComponent()
//        renderEntityCreateDialogHtml()
        renderEntityDeleteDialogComponent()
        renderEntityDeleteDialogHtml()
//        renderEntityEditDialogComponent()
//        renderEntityEditDialogHtml()
        renderEntityDetailViews()
        renderEntityDetailDtoServices()
        renderEntityCreatePages()
        renderEntityEditPages()
        renderBlotterPages()
        renderEntityHistoryBlotters()
        renderTimelineBlotters()
        renderEntityCrudRoutes()
        renderEntityDetailsDtos()
        renderEnums()
        renderDataClasses()
        renderEsDocs()
        renderFetchForEditDtos()
        renderForeignKeyDialogs()
        renderForeignKeyService()
        renderRefDtos()
        renderRequestDtos()
        renderSimpleResponseDtos()
        renderSearchableResponseDtos()
        renderSearchableServices()
        renderBlotterDto()
        renderTypeaheadDtos()
        renderTypeaheadServices()
        renderValidatorsForTypeaheadFields()
        renderSelectOptions()

    }


    private fun renderDataClasses() {

        this.applicationModelDef.dataClassDefs.filter { it.withTypescript }.forEach {
            DataClassTypescriptRenderer(it).renderToDir(this.typescriptOutputDir)
        }

    }


    private fun renderEnums() {

        this.applicationModelDef.enumDefs.filter { it.withTypescript }.forEach { enumDef ->

            EnumTypescriptRenderer(enumDef).renderToDir(this.typescriptOutputDir)

            if (enumDef.withEnumSelectionOptions) {
                EnumSelectionOptionsTypescriptRenderer(enumDef).renderToDir(this.typescriptOutputDir)
            }

        }

    }


    private fun renderDtosForFormDefs() {

        this.applicationModelDef.angularFormDefs.forEach {
            renderRequestDto(it.requestDtoDef)
        }

    }


    private fun renderAgGridDataSources() {

        this.applicationModelDef.blotterDefs
            .filter { it.searchDtoDef.searchModelType == SearchModelType.AG_GRID }
            .filterNot { it.isClientSide }
            .forEach {
                AgGridDatasourceRenderer(it).renderToDir(this.typescriptOutputDir)
            }

    }


    private fun renderEntityHistoryBlotters() {

        this.applicationModelDef.entityHistoryBlotterDefs.forEach { def ->
            val viewPageDef = this.applicationModelDef.findViewEntityPage(def.entityDef)
            EntityHistoryBlotterRowDtoTypescriptRenderer(def).renderToDir(this.typescriptOutputDir)
            EntityHistoryBlotterServiceRenderer(def).renderToDir(this.typescriptOutputDir)
            EntityHistoryBlotterAgGridDatasourceRenderer(def).renderToDir(this.typescriptOutputDir)
            EntityHistoryBlotterComponentRenderer(def).renderToDir(this.typescriptOutputDir)
            EntityHistoryBlotterHtmlRenderer(def).renderToDir(this.typescriptOutputDir)
            EntityHistoryBlotterPageComponentRenderer(def, viewPageDef).renderToDir(this.typescriptOutputDir)
            EntityHistoryBlotterPageHtmlRenderer(def, viewPageDef).renderToDir(this.typescriptOutputDir)
        }

    }


    private fun renderTimelineBlotters() {

        this.applicationModelDef.timelineBlotterDefs.forEach { def ->
            TimelineBlotterRowDtoTypescriptRenderer(def).renderToDir(this.typescriptOutputDir)
            TimelineBlotterAgGridDatasourceRenderer(def).renderToDir(this.typescriptOutputDir)
            TimelineBlotterComponentRenderer(def).renderToDir(this.typescriptOutputDir)
            TimelineBlotterHtmlRenderer(def).renderToDir(this.typescriptOutputDir)
            TimelineBlotterPageComponentRenderer(def).renderToDir(this.typescriptOutputDir)
            TimelineBlotterPageHtmlRenderer(def).renderToDir(this.typescriptOutputDir)
        }

    }


    private fun renderAngularForms() {

        this.applicationModelDef.angularFormDefs.forEach {

            when (it.angularFormSystem) {
                // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
                AngularFormSystem.REACTIVE -> FormHtmlRenderer(it).renderToDir(this.typescriptOutputDir)
                AngularFormSystem.SIGNAL -> SignalFormHtmlRenderer(it).renderToDir(this.typescriptOutputDir)
            }

            renderEntityForm(it, it.componentNames)
            FormScssRenderer(it).renderToDir(this.typescriptOutputDir)
            AngularFormServiceRenderer(it).renderToDir(this.typescriptOutputDir)

        }

    }

    // TODO MTM: Why are chipFields being passed in here?
    private fun renderEntityForm(
        def: AngularFormDef,
        angularComponentNames: AngularComponentNames,
        chipFields: List<ManyToManyChipFieldDef> = emptyList()
    ) {

        // The typeahead components provide their own API services, so the forms no longer need to.
        val providerServices = emptyList<String>()

        when (def.angularFormSystem) {

            // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
            AngularFormSystem.REACTIVE ->
                AngularReactiveFormComponentRenderer(
                    def,
                    angularComponentNames,
                    providerServices,
                    chipFields
                ).renderToDir(this.typescriptOutputDir)

            AngularFormSystem.SIGNAL ->
                AngularSignalFormComponentRenderer(
                    def,
                    angularComponentNames,
                    providerServices
                ).renderToDir(this.typescriptOutputDir)

        }

    }


    private fun renderSearchableServices() {

        this.applicationModelDef.searchableDtoDefs
            .filter { it.withGeneratedTypescriptService.value }
            .map { it.searchDtoDef }.forEach {
            SearchDtoServiceTypescriptRenderer(it).renderToDir(this.typescriptOutputDir)
        }

    }


    private fun renderBlotterDto() {

        this.applicationModelDef.blotterDefs.filter { it.disableRendering == false }.forEach { blotterDef ->

            renderTypescriptInterface(
                renderedFilePath = blotterDef.dtoDef.typescriptRenderedFilePath,
                className = blotterDef.dtoDef.uqcn,
                fields = blotterDef.dtoClassFields
            )

        }

    }


    private fun processCrudApiDefs() {

        this.applicationModelDef.entityCrudApiDefs.filter { it.entityDef.isConcrete }.forEach {

            it.createApiDef?.let { apiDef ->

                renderRequestDto(apiDef.requestDtoDef)

                apiDef.crudApiDef.context?.let { contextDtoDef ->
                    renderRequestDto(contextDtoDef)
                }

            }

            it.updateApiDef?.let { apiDef ->
                renderRequestDto(apiDef.requestDtoDef)
            }

        }

    }


    private fun renderRequestDto(requestDtoDef: RequestDtoDef) {

        renderTypescriptInterface(
            renderedFilePath = requestDtoDef.typescriptDtoRenderedFilePath,
            className = requestDtoDef.uqcn,
            fields = requestDtoDef.classFieldDefs
        )

    }


    private fun renderCrudServices() {

        this.applicationModelDef.entityCrudApiDefs.filter { it.entityDef.isConcrete }.forEach { entityCrudApiDef ->
            DtoCrudServiceTypescriptRenderer(entityCrudApiDef).renderToDir(this.typescriptOutputDir)
        }

    }


    private fun renderBlotterComponents() {

        this.applicationModelDef.blotterDefs.forEach {

            when (it.searchModelType) {
                SearchModelType.AG_GRID -> {

                    val entityIsReferencedByForeignKeys = it.blotterSourceDef.rootEntityDef?.let { rootEntityDef ->
                        this.applicationModelDef.entityIsReferencedByForeignKeys(rootEntityDef)
                    } ?: false

                    AgGridBlotterComponentRenderer(
                        it,
                        it.entityDetailViewDef,
                        it.entityEditPageDef,
                        it.entityCreatePageDef,
                        entityIsReferencedByForeignKeys,
                        this.applicationModelDef.authoritiesDef
                    ).renderToDir(this.typescriptOutputDir)
                }

                SearchModelType.MAIA -> BlotterComponentRenderer(it).renderToDir(this.typescriptOutputDir)

            }

        }

    }


    private fun renderEntityDetailViews() {

        val blotterPageByEntity = blotterPagesByEntity().mapValues { it.value.first() }

        val timelineBlotterByEntity = this.applicationModelDef.timelineBlotterDefs
            .associateBy { it.entityDef }

        this.applicationModelDef.entityDetailViewDefs.forEach {

            val blotterPageDef = blotterPageByEntity[it.entityDef]
            val timelineBlotterDef = timelineBlotterByEntity[it.entityDef]

            EntityDetailViewComponentRenderer(it).renderToDir(this.typescriptOutputDir)
            EntityDetailViewPageComponentRenderer(it, this.applicationModelDef.authoritiesDef, blotterPageDef, timelineBlotterDef).renderToDir(this.typescriptOutputDir)
            EntityDetailViewContentHtmlRenderer(it).renderToDir(this.typescriptOutputDir)
            EntityDetailViewPageHtmlRenderer(it, blotterPageDef, timelineBlotterDef).renderToDir(this.typescriptOutputDir)

        }

    }


    private fun renderEntityDetailDtoServices() {

        this.applicationModelDef.entityDetailViewDefs.forEach {

            EntityDetailDtoServiceTypescriptRenderer(it).renderToDir(this.typescriptOutputDir)

        }

    }


    private fun renderEntityCreatePages() {

        val blotterPageByEntity = blotterPagesByEntity().mapValues { it.value.first() }

        this.applicationModelDef.entityCreatePageDefs.forEach { entityCreatePageDef ->

            val viewPageDef = this.applicationModelDef.findViewEntityPage(entityCreatePageDef.entityDef)

            val blotterPageDef = blotterPageByEntity[entityCreatePageDef.entityDef]

            val chipFields = manyToManyChipFieldsFor(entityCreatePageDef.entityDef, entityCreatePageDef.entityDef.manyToManyAssociations)
            val timestampedFields = manyToManyTimestampedFieldsFor(entityCreatePageDef.entityDef, entityCreatePageDef.entityDef.manyToManyAssociations)

            // The typeahead components provide their own API services.
            val providerServices = emptyList<String>()

            val angularFormDef = AngularFormDef(
                componentBaseName = entityCreatePageDef.entityDef.crudAngularComponentBaseName,
                requestDtoDef = entityCreatePageDef.createApiDef.requestDtoDef,
                featureNames = sortedSetOf(),
                htmlFormFields = entityCreatePageDef.createApiDef.htmlFormFields,
                formModelFields = entityCreatePageDef.createApiDef.htmlFormFields,
                delegateFormSubmission = DelegateFormSubmission.FALSE, // TODO
                emitEventOnSuccess = EmitEventsOnSuccess.FALSE,
                emitEventOnError = EmitEventsOnError.FALSE,
                onSuccessUrl = viewPageDef?.viewPageUrl,
                submitButtonText = null,
                inlineFormOrDialog = InlineFormOrDialog.INLINE_FORM,
                formPurpose = FormPurpose.create,
                context = null,
                dialogTitle = null,
                multiFieldDatabaseIndexDefs = emptyList(),
                onSubmitServiceFunctionName = "create",
                formServiceTypescriptImport = entityCreatePageDef.entityDef.crudAngularComponentNames.serviceTypescriptImport,
                angularFormSystem = entityCreatePageDef.entityDef.angularFormSystem,
                fetchForEditDtoDef = null,
                entityIdInjectType = "string",
                createdEntityDef = entityCreatePageDef.entityDef,
                conditionalPresenceRuleDefs = entityCreatePageDef.entityDef.conditionalPresenceRuleDefs
            )

            when (angularFormDef.angularFormSystem) {

                // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
                AngularFormSystem.REACTIVE -> {

                    AngularReactiveFormComponentRenderer(
                        angularFormDef,
                        entityCreatePageDef.createFormAngularComponentNames,
                        providerServices,
                        chipFields,
                        timestampedFields
                    ).renderToDir(this.typescriptOutputDir)

                    EntityCreateReactiveFormHtmlRenderer(entityCreatePageDef, chipFields, timestampedFields).renderToDir(this.typescriptOutputDir)

                }

                AngularFormSystem.SIGNAL -> {

                    AngularSignalFormComponentRenderer(
                        angularFormDef,
                        entityCreatePageDef.createFormAngularComponentNames,
                        providerServices,
                        chipFields,
                        timestampedFields
                    ).renderToDir(this.typescriptOutputDir)

                    EntityCreateSignalFormHtmlRenderer(entityCreatePageDef, chipFields, timestampedFields).renderToDir(this.typescriptOutputDir)

                }

            }

            EntityCreateFormScssRenderer(entityCreatePageDef).renderToDir(this.typescriptOutputDir)
            EntityCreateFormPageComponentRenderer(entityCreatePageDef, blotterPageDef).renderToDir(this.typescriptOutputDir)
            EntityCreatePageHtmlRenderer(entityCreatePageDef).renderToDir(this.typescriptOutputDir)

        }

    }


    private fun renderEntityEditPages() {

        this.applicationModelDef.entityEditPageDefs.forEach { entityEditPageDef ->

            val viewPageDef = this.applicationModelDef.findViewEntityPage(entityEditPageDef.entityDef)

            val fetchForEditDtoDef = entityEditPageDef.entityDef.fetchForEditDtoDef

            val chipFields = manyToManyChipFieldsForEdit(entityEditPageDef.entityDef, entityEditPageDef.entityDef.manyToManyAssociations)
            val timestampedFields = manyToManyTimestampedFieldsForEdit(entityEditPageDef.entityDef, entityEditPageDef.entityDef.manyToManyAssociations)

            val angularFormDef = AngularFormDef(
                angularFormSystem = entityEditPageDef.entityDef.angularFormSystem,
                componentBaseName = entityEditPageDef.entityDef.crudAngularComponentBaseName,
                context = null,
                formPurpose = FormPurpose.edit,
                delegateFormSubmission = DelegateFormSubmission.FALSE, // TODO
                dialogTitle = null,
                emitEventOnError = EmitEventsOnError.FALSE,
                emitEventOnSuccess = EmitEventsOnSuccess.FALSE,
                entityIdInjectType = "string",
                featureNames = sortedSetOf(),
                fetchForEditDtoDef = fetchForEditDtoDef,
                formModelFields = entityEditPageDef.updateApiDef.formGroupFields,
                formServiceTypescriptImport = entityEditPageDef.entityDef.crudAngularComponentNames.serviceTypescriptImport,
                htmlFormFields = entityEditPageDef.updateApiDef.htmlFormFields,
                inlineFormOrDialog = InlineFormOrDialog.INLINE_FORM,
                multiFieldDatabaseIndexDefs = emptyList(),
                onSubmitServiceFunctionName = "edit",
                onSuccessUrl = viewPageDef?.viewPageUrl,
                requestDtoDef = entityEditPageDef.updateApiDef.requestDtoDef,
                submitButtonText = null,
                readOnlyFormFields = entityEditPageDef.updateApiDef.editHtmlFormFields.filter { !it.isEditable },
                conditionalPresenceRuleDefs = entityEditPageDef.entityDef.conditionalPresenceRuleDefs
            )

            // The typeahead components provide their own API services.
            val providerServices = emptyList<String>()

            when (angularFormDef.angularFormSystem) {

                // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
                AngularFormSystem.REACTIVE -> {

                    AngularReactiveFormComponentRenderer(
                        angularFormDef,
                        entityEditPageDef.editFormAngularComponentNames,
                        providerServices,
                        chipFields,
                        timestampedFields
                    ).renderToDir(this.typescriptOutputDir)

                    EntityEditReactiveFormHtmlRenderer(entityEditPageDef.updateApiDef, entityEditPageDef.editFormAngularComponentNames, chipFields, timestampedFields).renderToDir(this.typescriptOutputDir)

                }

                AngularFormSystem.SIGNAL -> {

                    AngularSignalFormComponentRenderer(
                        angularFormDef,
                        entityEditPageDef.editFormAngularComponentNames,
                        providerServices,
                        chipFields,
                        timestampedFields
                    ).renderToDir(this.typescriptOutputDir)

                    EntityEditSignalFormHtmlRenderer(entityEditPageDef.updateApiDef, entityEditPageDef.editFormAngularComponentNames, chipFields, timestampedFields).renderToDir(this.typescriptOutputDir)

                }

            }

//            EntityEditFormComponentRenderer(entityEditPageDef).renderToDir(this.typescriptOutputDir)
            EntityEditFormScssRenderer(entityEditPageDef).renderToDir(this.typescriptOutputDir)
            EntityEditFormPageComponentRenderer(entityEditPageDef).renderToDir(this.typescriptOutputDir)
            EntityEditPageHtmlRenderer(entityEditPageDef).renderToDir(this.typescriptOutputDir)

        }

    }


    private fun renderBlotterHtml() {

        this.applicationModelDef.blotterDefs.forEach {

            when (it.searchModelType) {
                SearchModelType.AG_GRID -> AgGridBlotterHtmlRenderer(it).renderToDir(this.typescriptOutputDir)
                SearchModelType.MAIA -> {
                    BlotterHtmlRenderer(it).renderToDir(this.typescriptOutputDir)
                    BlotterScssRenderer(it).renderToDir(this.typescriptOutputDir)
                }
            }

        }

    }


    private fun renderBlotterPages() {

        this.applicationModelDef.blotterPageDefs.forEach { pageDef ->
            BlotterPageComponentRenderer(pageDef).renderToDir(this.typescriptOutputDir)
            BlotterPageHtmlRenderer(pageDef).renderToDir(this.typescriptOutputDir)
        }

    }


    // An entity can have several blotter pages (one per blotter DTO); each gets its own route, keyed
    // by the DTO base name. Pages that link back to "the" blotter (create, detail view) use the first declared.
    private fun blotterPagesByEntity(): Map<EntityDef, List<BlotterPageDef>> {

        return this.applicationModelDef.blotterPageDefs
            .mapNotNull { pageDef -> pageDef.blotterDef.blotterSourceDef.rootEntityDef?.let { it to pageDef } }
            .groupBy({ it.first }, { it.second })

    }


    private fun renderEntityCrudRoutes() {

        val blotterPagesByEntity = blotterPagesByEntity()

        val viewPageByEntity = this.applicationModelDef.entityDetailViewDefs
            .associateBy { it.entityDef }

        val createPageByEntity = this.applicationModelDef.entityCreatePageDefs
            .associateBy { it.entityDef }

        val editPageByEntity = this.applicationModelDef.entityEditPageDefs
            .associateBy { it.entityDef }

        val historyOnlyEntities = this.applicationModelDef.entityHistoryBlotterDefs
            .map { it.entityDef }
            .toSet()

        val timelineBlotterByEntity = this.applicationModelDef.timelineBlotterDefs
            .associateBy { it.entityDef }

        val allEntities = (
                blotterPagesByEntity.keys
                + viewPageByEntity.keys
                + createPageByEntity.keys
                + editPageByEntity.keys
                + historyOnlyEntities
                + timelineBlotterByEntity.keys
                ).toSet()

        this.applicationModelDef.blotterPageDefs
            .filter { it.blotterDef.blotterSourceDef.rootEntityDef == null }
            .forEach { BlotterRoutesRenderer(it).renderToDir(this.typescriptOutputDir) }

        allEntities.forEach { entityDef ->
            EntityCrudRoutesRenderer(
                entityDef = entityDef,
                authoritiesDef = this.applicationModelDef.authoritiesDef,
                blotterPageDefs = blotterPagesByEntity[entityDef].orEmpty(),
                entityDetailViewDef = viewPageByEntity[entityDef],
                entityCreatePageDef = createPageByEntity[entityDef],
                entityEditPageDef = editPageByEntity[entityDef],
                timelineBlotterDef = timelineBlotterByEntity[entityDef],
            ).renderToDir(this.typescriptOutputDir)
        }

    }


    private fun renderDtoServices() {

        this.applicationModelDef.blotterDefs.forEach {
            BlotterServiceTypescriptRenderer(it).renderToDir(this.typescriptOutputDir)
        }

    }


    // TODO Delete after cooling off: 2026-05-23
    private fun renderEntityCreateDialogHtml() {

        this.applicationModelDef.entityCrudApiDefs.filter { it.entityDef.isConcrete }.forEach { entityCrudApiDef ->
            entityCrudApiDef.createApiDef?.let { apiDef ->
                renderEntityCreateDialogHtml(apiDef)
            }
        }

    }


    private fun renderEntityCreateDialogHtml(apiDef: EntityCreateApiDef) {

        // TODO MTM:
        val chipFields = manyToManyChipFieldsFor(apiDef.entityDef, apiDef.entityDef.manyToManyAssociations)
        when (apiDef.angularDialogDef.angularFormSystem) {
            // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
            AngularFormSystem.REACTIVE -> EntityCreateDialogReactiveFormHtmlRenderer(apiDef, chipFields).renderToDir(this.typescriptOutputDir)
            AngularFormSystem.SIGNAL -> EntityCreateDialogHtmlRenderer(apiDef, chipFields).renderToDir(this.typescriptOutputDir)
        }

    }


    private fun renderEntityCreateHtmlForm(apiDef: EntityCreateApiDef) {

        when (apiDef.angularDialogDef.angularFormSystem) {
            // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
            AngularFormSystem.REACTIVE -> {} // EntityCreateReactiveFormHtmlRenderer migrated to EntityCreatePageDef
            AngularFormSystem.SIGNAL -> EntityCreateFormHtmlRenderer(apiDef).renderToDir(this.typescriptOutputDir)
        }


    }


    private fun renderEntityEditHtmlForm(apiDef: EntityUpdateApiDef) {

        when (apiDef.angularDialogDef.angularFormSystem) {
            // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
            AngularFormSystem.REACTIVE -> EntityEditReactiveFormHtmlRenderer(apiDef).renderToDir(this.typescriptOutputDir)
            AngularFormSystem.SIGNAL -> EntityEditSignalFormHtmlRenderer(apiDef).renderToDir(this.typescriptOutputDir)
        }

    }


    private fun renderAuthorityEnum() {

        this.applicationModelDef.authoritiesDef?.enumDef?.let {

            EnumTypescriptRenderer(it).renderToDir(this.typescriptOutputDir)

            if (it.withEnumSelectionOptions) {
                EnumSelectionOptionsTypescriptRenderer(it).renderToDir(this.typescriptOutputDir)
            }

        }

    }


    private fun renderCommonModel() {

        this.applicationModelDef.authoritiesDef?.let { authoritiesDef ->

            AuthApiServiceRenderer(authoritiesDef).renderToDir(this.typescriptOutputDir)
            AuthGuardRenderer(authoritiesDef).renderToDir(this.typescriptOutputDir)
            AuthServiceTypescriptRenderer(authoritiesDef).renderToDir(this.typescriptOutputDir)
            CurrentUserStoreRenderer(authoritiesDef).renderToDir(this.typescriptOutputDir)
            SigninRequestDtoRenderer(authoritiesDef).renderToDir(this.typescriptOutputDir)
            UserSummaryDtoRenderer(authoritiesDef).renderToDir(this.typescriptOutputDir)

        }

    }


    // TODO Delete after cooling off: 2026-05-23
    private fun renderEntityCreateDialogComponent() {

        this.applicationModelDef.entityCrudApiDefs
            .mapNotNull { it.createApiDef }
            .filter { it.entityDef.isConcrete }
            .forEach {

                // TODO MTM:
                val chipFields = manyToManyChipFieldsFor(it.entityDef, it.entityDef.manyToManyAssociations)
                renderEntityForm(it.angularDialogDef, it.angularDialogComponentNames, chipFields)
                EntityCreateDialogScssRenderer(it).renderToDir(this.typescriptOutputDir)

            }

    }


    // TODO Delete after cooling off: 2026-05-23
    private fun renderEntityEditDialogHtml() {

        this.applicationModelDef.entityCrudApiDefs.filter { it.entityDef.isConcrete }.forEach { entityCrudApiDef ->

            entityCrudApiDef.updateApiDef?.let { apiDef ->

                renderEntityEditDialogHtml(apiDef)
                EntityEditDialogScssRenderer(apiDef).renderToDir(this.typescriptOutputDir)

            }

        }

    }


    private fun renderEntityEditDialogHtml(apiDef: EntityUpdateApiDef) {

        // TODO MTM:
        val chipFields = manyToManyChipFieldsFor(apiDef.entityDef, apiDef.entityDef.manyToManyAssociations)
        when (apiDef.angularDialogDef.angularFormSystem) {
            // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
            AngularFormSystem.REACTIVE -> EntityEditReactiveDialogHtmlRenderer(apiDef, chipFields).renderToDir(this.typescriptOutputDir)
            AngularFormSystem.SIGNAL -> EntityEditDialogHtmlRenderer(apiDef, chipFields).renderToDir(this.typescriptOutputDir)
        }

    }


    // TODO Delete after cooling off: 2026-05-23
    private fun renderEntityEditDialogComponent() {

        this.applicationModelDef.entityCrudApiDefs.filter { it.entityDef.isConcrete }.forEach { entityCrudApiDef ->
            entityCrudApiDef.updateApiDef?.let { apiDef ->
                if (entityCrudApiDef.entityDef.isModifiable) {
                    // TODO MTM:
                    val chipFields = manyToManyChipFieldsFor(apiDef.entityDef, apiDef.entityDef.manyToManyAssociations)
                    renderEntityForm(apiDef.angularDialogDef, apiDef.angularDialogComponentNames, chipFields)
                }
            }
        }

    }


    private fun renderEntityDeleteDialogHtml() {

        this.applicationModelDef.entityCrudApiDefs.filter { it.entityDef.isConcrete }.forEach { entityCrudApiDef ->

            entityCrudApiDef.deleteApiDef?.let { apiDef ->

                EntityDeleteDialogHtmlRenderer(apiDef).renderToDir(this.typescriptOutputDir)

            }

        }

    }


    private fun renderEntityDeleteDialogComponent() {

        this.applicationModelDef.entityCrudApiDefs.filter { it.entityDef.isConcrete }.forEach { entityCrudApiDef ->
            entityCrudApiDef.deleteApiDef?.let { apiDef ->
                EntityDeleteDialogComponentRenderer(apiDef).renderToDir(this.typescriptOutputDir)
            }
        }

    }


    private fun renderTypeaheadDtos() {

        this.applicationModelDef.typeaheadDefs
            .map { it.esDocDef.dtoDef }
            .forEach { renderTypescriptInterface(it) }

    }


    private fun renderTypeaheadServices() {

        this.applicationModelDef.typeaheadDefs.forEach {
            TypeaheadAngularServiceRenderer(it).renderToDir(this.typescriptOutputDir)
            TypeaheadAngularComponentRenderer(it).renderToDir(this.typescriptOutputDir)
        }

    }


    private fun renderSelectOptions() {

        this.applicationModelDef.selectOptionsDefs.forEach {
            SelectOptionsAngularServiceRenderer(it).renderToDir(this.typescriptOutputDir)
            // The component loads the one list there is, which a split Entity does not have.
            if (!it.isSplit) {
                SelectOptionsAngularComponentRenderer(it).renderToDir(this.typescriptOutputDir)
            }
        }

    }


    private fun renderValidatorsForTypeaheadFields() {

        this.applicationModelDef.entityHierarchies.flatMap { it.entityDefs }.flatMap { it.allTypeaheadFields }.forEach { typeaheadFieldDef ->
            TypeaheadFieldValidatorRenderer(typeaheadFieldDef).renderToDir(this.typescriptOutputDir)
        }

    }


    // TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
    /**
     * Only reactive forms use these validator classes. Signal forms declare the same check inline in the form component.
     */
    private fun renderAsyncValidatorsForIndexes() {

        this.applicationModelDef.entityCrudApiDefs
            .filter { it.entityDef.isConcrete }
            .filter { it.entityDef.angularFormSystem == AngularFormSystem.REACTIVE }
            .forEach { entityCrudApiDef ->

                entityCrudApiDef.entityDef.uniqueIndexDefs
                    .filter { it.isNotIdAndVersionIndex }
                    .filter { it.withExistsEndpoint }
                    .forEach { databaseIndexDef ->
                        AsyncValidatorRenderer(databaseIndexDef, entityCrudApiDef).renderToDir(this.typescriptOutputDir)
                    }

            }

    }


    private fun renderDtosForAsyncValidation() {

        this.applicationModelDef.entityCrudApiDefs.filter { it.entityDef.isConcrete }.forEach { entityCrudApiDef ->

            entityCrudApiDef.entityDef.databaseIndexDefs.filter { it.withExistsEndpoint }.forEach { entityIndexDef ->

                renderTypescriptInterface(
                    renderedFilePath = entityIndexDef.asyncValidator.asyncValidationDtoRenderedFilePath,
                    className = entityIndexDef.asyncValidator.asyncValidationDtoUqcn,
                    fields = entityIndexDef.indexDef.indexFieldDefs.map { it.entityFieldDef.classFieldDef }
                )

            }

        }

    }


    private fun renderForeignKeyService() {

        val foreignKeyEntityDefs = this.applicationModelDef.entitiesReferencedByForeignKey

        if (foreignKeyEntityDefs.isNotEmpty()) {
            ForeignKeyReferenceServiceRenderer(foreignKeyEntityDefs).renderToDir(this.typescriptOutputDir)
            ForeignKeyReferencesExistResponseDtoRenderer().renderToDir(this.typescriptOutputDir)
        }

    }


    private fun renderForeignKeyDialogs() {

        this.applicationModelDef.entitiesReferencedByForeignKey.forEach { entityDef ->

            CheckForeignKeyReferencesDialogComponentRenderer(entityDef).renderToDir(this.typescriptOutputDir)
            CheckForeignKeyReferencesDialogHtmlRenderer(entityDef).renderToDir(this.typescriptOutputDir)

        }

    }


    private fun renderFetchForEditDtos() {

        applicationModelDef.fetchForEditDtoDefs
            .map { it.dtoDef }
            .forEach { dtoDef -> renderTypescriptInterface(dtoDef) }

    }


    private fun renderEntityDetailsDtos() {

        applicationModelDef.entityDetailViewDefs
            .map { it.dtoDef }
            .forEach { dtoDef -> renderTypescriptInterface(dtoDef) }

        applicationModelDef.joinFetchDtoDefs.forEach { joinFetchDtoDef ->
            renderTypescriptInterface(
                renderedFilePath = joinFetchDtoDef.typescriptRenderedFilePath,
                className = joinFetchDtoDef.uqcn,
                fields = joinFetchDtoDef.dtoDef.allFieldsSorted
            )
        }

    }


    private fun renderEsDocs() {

        applicationModelDef.esDocsDefs
            .filter { it.disableRendering == false }
            .map { it.dtoDef }
            .forEach { dtoDef -> renderTypescriptInterface(dtoDef) }

    }


    private fun renderSimpleResponseDtos() {

        this.applicationModelDef.simpleResponseDtoDefs
            .map { it.dtoDef }
            .forEach { dtoDef -> renderTypescriptInterface(dtoDef) }

    }


    private fun renderSearchableResponseDtos() {

        this.applicationModelDef.searchableDtoDefs
            .filter { it.withGeneratedDto.value }
            .map { it.dtoDef }
            .forEach { dtoDef -> renderTypescriptInterface(dtoDef) }

    }


    private fun renderRefDtos() {

        this.applicationModelDef.entityHierarchies
            .map { it.entityDef }
            .filter { it.hasRefDtoDef }
            .map { it.entityRefDef.dtoDef }
            .forEach { dtoDef -> renderTypescriptInterface(dtoDef) }

    }


    private fun renderRequestDtos() {

        this.applicationModelDef.requestDtoDefs.forEach { requestDtoDef ->

            renderTypescriptInterface(
                renderedFilePath = requestDtoDef.typescriptDtoRenderedFilePath,
                className = requestDtoDef.classDef.uqcn,
                fields = requestDtoDef.classDef.allFieldsSorted
            )

        }

        this.applicationModelDef.entityCrudApiDefs
            .mapNotNull { it.createApiDef }
            .flatMap { it.manyToManyTimestampedJoinRequestDtoDefs }
            .forEach { joinDtoDef ->
                renderTypescriptInterface(
                    renderedFilePath = joinDtoDef.typescriptDtoRenderedFilePath,
                    className = joinDtoDef.uqcn,
                    fields = joinDtoDef.classFieldDefs
                )
            }

    }


    private fun renderTypescriptInterface(classDef: ClassDef) {

        renderTypescriptInterface(
            renderedFilePath = classDef.typescriptRenderedFilePath,
            className = classDef.uqcn,
            fields = classDef.allFieldsSorted
        )

    }


    private fun renderTypescriptInterface(
        renderedFilePath: String,
        className: Uqcn,
        fields: List<ClassFieldDef>
    ) {

        TypescriptInterfaceDtoRenderer(
            renderedFilePath,
            className,
            fields
        ).renderToDir(this.typescriptOutputDir)

    }


}
