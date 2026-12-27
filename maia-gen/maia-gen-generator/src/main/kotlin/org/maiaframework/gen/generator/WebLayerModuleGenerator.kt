package org.maiaframework.gen.generator

import org.maiaframework.gen.renderers.*
import org.maiaframework.gen.renderers.RequestDtoEndpointRenderer
import org.maiaframework.gen.renderers.SelectOptionsEndpointRenderer
import org.maiaframework.gen.renderers.TimelineBlotterSearchEndpointRenderer
import org.maiaframework.gen.spec.definition.*
import org.maiaframework.gen.spec.definition.flags.WithGeneratedEndpoint


fun main(args: Array<String>) {

    try {

        val moduleGeneratorFixture = ModuleGeneratorFixture.from(args)
        val moduleGenerator = WebLayerModuleGenerator(moduleGeneratorFixture.maiaGenerationContext)
        moduleGenerator.generateSource(moduleGeneratorFixture.applicationModelDef)

    } catch (throwable: Throwable) {
        throwable.printStackTrace()
    }

}


class WebLayerModuleGenerator(
    maiaGenerationContext: MaiaGenerationContext
): AbstractModuleGenerator(
    maiaGenerationContext
) {


    override fun onGenerateSource() {

        processAngularFormDefs()
        processEntityCrudApiDefs()
        processForeignKeyEntityDefs()
        renderEntityDetailDtoEndpoints()
        renderRequestDtoEndpoints()
        renderResponseDtoEndpoints()
        renderSearchableDtoEndpoints()
        renderTableDtoEndpoints()
        renderTypeaheadEndpoints()
        renderEntityHistoryBlotterEndpoints()
        renderTimelineBlotterEndpoints()
        renderSelectOptionsEndpoints()

    }


    private fun renderSelectOptionsEndpoints() {

        this.applicationModelDef.selectOptionsDefs.forEach {
            SelectOptionsEndpointRenderer(it).renderToDir(this.kotlinOutputDir)
        }

    }


    private fun processEntityCrudApiDefs() {

        this.applicationModelDef.entityCrudApiDefs
            .filter { it.entityDef.isConcrete }
            .forEach { processEntityCrudApiDef(it) }

    }


    private fun processForeignKeyEntityDefs() {

        this.applicationModelDef.entitiesReferencedByForeignKey.filter { it.isDeletable }.forEach { renderCheckForeignKeyReferencesEndpoint(it) }

    }


    private fun processAngularFormDefs() {

        this.applicationModelDef.angularFormDefs.forEach { processRequestDto(it.requestDtoDef) }

    }


    private fun renderEntityDetailDtoEndpoints() {

        this.applicationModelDef.entityDetailViewDefs.forEach {
            EntityDetailDtoEndpointRenderer(it).renderToDir(kotlinOutputDir)
        }

    }


    private fun renderRequestDtoEndpoints() {

        this.applicationModelDef.requestDtoDefs.forEach { processRequestDto(it) }

    }


    private fun renderResponseDtoEndpoints() {

        this.applicationModelDef.responseDtoDefs.forEach { processResponseDto(it) }

    }


    private fun renderSearchableDtoEndpoints() {

        this.applicationModelDef.allSearchableDtoDefs.forEach { processSearchableDto(it) }

    }


    private fun processSearchableDto(searchableDtoDef: SearchableDtoDef) {

        val searchDtoDef = searchableDtoDef.searchDtoDef

        if (searchDtoDef.withGeneratedEndpoint == WithGeneratedEndpoint.TRUE) {
            DtoSearchEndpointRenderer(searchDtoDef).renderToDir(this.kotlinOutputDir)
        }

    }


    private fun renderTableDtoEndpoints() {

        this.applicationModelDef.blotterDefs
            .filter { it.withGeneratedDto.value }
            .forEach { processBlotterDef(it) }

    }


    private fun processBlotterDef(blotterDef: BlotterDef) {

        renderBlotterDtoEndpoint(blotterDef)

    }


    private fun renderBlotterDtoEndpoint(blotterDef: BlotterDef) {

        val searchDtoDef = blotterDef.searchDtoDef

        if (searchDtoDef.withGeneratedEndpoint == WithGeneratedEndpoint.TRUE) {

            if (blotterDef.isClientSide) {
                HazelcastBlotterEndpointRenderer(blotterDef).renderToDir(this.kotlinOutputDir)
            } else {
                DtoSearchEndpointRenderer(searchDtoDef).renderToDir(this.kotlinOutputDir)
            }

        }

    }


    private fun renderTypeaheadEndpoints() {

        this.applicationModelDef.typeaheadDefs.forEach { processTypeaheadDef(it) }

    }


    private fun processEntityCrudApiDef(entityCrudApiDef: EntityCrudApiDef) {

        renderCrudEndpoint(entityCrudApiDef)

    }


    private fun processRequestDto(requestDtoDef: RequestDtoDef) {

        if (requestDtoDef.withGeneratedEndpoint.value) {
            RequestDtoEndpointRenderer(requestDtoDef).renderToDir(kotlinOutputDir)
        }

    }


    private fun processResponseDto(responseDtoDef: ResponseDtoDef) {

        renderResponseDtoEndpoint(responseDtoDef)

    }


    private fun processTypeaheadDef(typeaheadDef: TypeaheadDef) {

        renderTypeaheadDtoEndpoint(typeaheadDef)

    }


    private fun renderCrudEndpoint(entityCrudApiDef: EntityCrudApiDef) {

        CrudEndpointRenderer(entityCrudApiDef).renderToDir(this.kotlinOutputDir)

    }


    private fun renderEntityDetailEndpoint(entityDetailViewDef: EntityDetailViewDef) {

        EntityDetailDtoEndpointRenderer(entityDetailViewDef).renderToDir(this.kotlinOutputDir)

    }


    private fun renderCheckForeignKeyReferencesEndpoint(entityDef: EntityDef) {

        ForeignKeyReferencesEndpointRenderer(entityDef).renderToDir(this.kotlinOutputDir)

    }


    private fun renderResponseDtoEndpoint(responseDtoDef: ResponseDtoDef) {

        ResponseDtoEndpointRenderer(responseDtoDef).renderToDir(this.kotlinOutputDir)

    }


    private fun renderTypeaheadDtoEndpoint(typeaheadDef: TypeaheadDef) {

        TypeaheadEndpointRenderer(typeaheadDef).renderToDir(this.kotlinOutputDir)

    }


    private fun renderEntityHistoryBlotterEndpoints() {

        this.applicationModelDef.entityHistoryBlotterDefs.forEach { def ->
            EntityHistoryBlotterSearchEndpointRenderer(def).renderToDir(this.kotlinOutputDir)
        }

    }


    private fun renderTimelineBlotterEndpoints() {

        this.applicationModelDef.timelineBlotterDefs.forEach { def ->
            TimelineBlotterSearchEndpointRenderer(def).renderToDir(this.kotlinOutputDir)
        }

    }


}
