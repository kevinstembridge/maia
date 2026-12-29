package org.maiaframework.gen.generator

import org.maiaframework.gen.renderers.HazelcastBlotterRepoRenderer
import org.maiaframework.gen.renderers.HazelcastBlotterRowDtoMapperRenderer
import org.maiaframework.gen.renderers.HazelcastRebuildServiceRenderer
import org.maiaframework.gen.renderers.HazelcastRefreshListeners
import org.maiaframework.gen.renderers.EntityDetailDtoRepoRenderer
import org.maiaframework.gen.renderers.EntityHistoryBlotterRowDtoRepoRenderer
import org.maiaframework.gen.renderers.TimelineBlotterRowDtoRepoRenderer
import org.maiaframework.gen.renderers.EntityRepoRenderer
import org.maiaframework.gen.renderers.ForeignKeyLookupsRenderer
import org.maiaframework.gen.renderers.UniqueLookupsRenderer
import org.maiaframework.gen.renderers.RefreshListenerRenderer
import org.maiaframework.gen.renderers.ResponseDtoRepoRenderer
import org.maiaframework.gen.renderers.SearchableDtoRepoRenderer
import org.maiaframework.gen.renderers.SelectOptionsRepoRenderer
import org.maiaframework.gen.spec.definition.SearchableDtoDef


fun main(args: Array<String>) {

    try {

        val moduleGeneratorFixture = ModuleGeneratorFixture.from(args)
        val moduleGenerator = RepoLayerModuleGenerator(moduleGeneratorFixture.maiaGenerationContext)
        moduleGenerator.generateSource(moduleGeneratorFixture.applicationModelDef)

    } catch (throwable: Throwable) {
        throwable.printStackTrace()
    }

}


class RepoLayerModuleGenerator(
    maiaGenerationContext: MaiaGenerationContext
) : AbstractModuleGenerator(
    maiaGenerationContext
) {


    override fun onGenerateSource() {

        `render Entity repos`()
        `render ResponseDto repos`()
        `render SearchableDto repos`()
        `render EntityDetailDto repos`()
        `render EntityHistoryBlotter repos`()
        `render TimelineBlotter repos`()
        `render select options repos`()

    }


    private fun `render select options repos`() {

        this.applicationModelDef.selectOptionsDefs.forEach {
            SelectOptionsRepoRenderer(it).renderToDir(this.kotlinOutputDir)
            // The listener enlists the ids of changed records, which are not the keys of a split Entity's map.
            if (!it.isSplit) {
                RefreshListenerRenderer.forSelectOptions(it).renderToDir(this.kotlinOutputDir)
            }
        }

    }


    private fun `render Entity repos`() {

        this.applicationModelDef.entityHierarchies.forEach {
            EntityRepoRenderer(it).renderToDir(this.kotlinOutputDir)
        }

        this.applicationModelDef.entityHierarchies
            .map { it.entityDef }
            .filter { it.validatorUniqueIndexDefs.isNotEmpty() }
            .forEach { UniqueLookupsRenderer(it).renderToDir(this.kotlinOutputDir) }

        this.applicationModelDef.entityHierarchies
            .map { it.entityDef }
            .filter { it.validatorForeignKeyFieldDefs.isNotEmpty() }
            .forEach { ForeignKeyLookupsRenderer(it).renderToDir(this.kotlinOutputDir) }

    }


    private fun `render ResponseDto repos`() {

        this.applicationModelDef.responseDtoDefs.forEach {
            ResponseDtoRepoRenderer(it).renderToDir(kotlinOutputDir)
        }

    }


    private fun `render SearchableDto repos`() {

        applicationModelDef.allSearchableDtoDefs.forEach {
            processSearchableDtoDef(it)
        }

    }


    private fun processSearchableDtoDef(searchableDtoDef: SearchableDtoDef) {

        SearchableDtoRepoRenderer(searchableDtoDef).renderToDir(kotlinOutputDir)

        if (searchableDtoDef.isHazelcastBacked) {
            val blotterDef = applicationModelDef.hazelcastBlotterDefFor(searchableDtoDef)
            HazelcastBlotterRowDtoMapperRenderer(blotterDef).renderToDir(kotlinOutputDir)
            HazelcastBlotterRepoRenderer(searchableDtoDef, blotterDef.searchDtoDef).renderToDir(kotlinOutputDir)
            HazelcastRebuildServiceRenderer(searchableDtoDef).renderToDir(kotlinOutputDir)
            HazelcastRefreshListeners.renderersFor(searchableDtoDef).forEach { it.renderToDir(kotlinOutputDir) }
        }

    }


    private fun `render EntityDetailDto repos`() {

        applicationModelDef.entityDetailViewDefs.forEach {
            EntityDetailDtoRepoRenderer(it).renderToDir(kotlinOutputDir)
        }

    }


    private fun `render EntityHistoryBlotter repos`() {

        applicationModelDef.entityHistoryBlotterDefs.forEach { def ->
            EntityHistoryBlotterRowDtoRepoRenderer(def).renderToDir(kotlinOutputDir)
        }

    }


    private fun `render TimelineBlotter repos`() {

        applicationModelDef.timelineBlotterDefs.forEach { def ->
            TimelineBlotterRowDtoRepoRenderer(def).renderToDir(kotlinOutputDir)
        }

    }


}
