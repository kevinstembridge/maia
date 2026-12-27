package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.TypeaheadDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField

class TypeaheadCrudListenerRenderer(
    private val typeaheadDef: TypeaheadDef
) : AbstractKotlinRenderer(
    typeaheadDef.crudListenerClassDef!!
) {


    private val entityCrudApiDef = typeaheadDef.entityCrudApiDef!!


    init {

        addConstructorArg(aClassField("indexService", this.typeaheadDef.indexServiceClassDef.fqcn).privat().build())

    }


    override fun renderFunctions() {

        `render function onCreate`()
        `render function onUpdate`()
        `render function onDelete`()

    }


    private fun `render function onCreate`() {

        if (CrudListenerCallbacks.hasCreateCallback(this.entityCrudApiDef.entityDef)) {

            val contextDtoDef = this.entityCrudApiDef.createApiDef?.crudApiDef?.context
            val entityUqcn = this.entityCrudApiDef.entityDef.entityUqcn

            if (contextDtoDef != null) {
                addImportFor(contextDtoDef.fqcn)
                append("""
                    |
                    |
                    |    override fun on${entityUqcn}Created(entity: $entityUqcn, context: ${contextDtoDef.uqcn}) {
                    |
                    |        this.indexService.refreshById(entity.id, context)
                    |
                    |    }
                    |""".trimMargin())
            } else {
                append("""
                    |
                    |
                    |    override fun on${entityUqcn}Created(entity: $entityUqcn) {
                    |
                    |        this.indexService.refreshById(entity.id)
                    |
                    |    }
                    |""".trimMargin())
            }

        }

    }


    private fun `render function onUpdate`() {

        if (CrudListenerCallbacks.hasUpdateCallback(this.entityCrudApiDef.entityDef)) {

            val entityUqcn = this.entityCrudApiDef.entityDef.entityUqcn

            append("""
                |
                |
                |    override fun on${entityUqcn}Updated(before: $entityUqcn, after: $entityUqcn) {
                |
                |        this.indexService.refreshById(after.id)
                |
                |    }
                |""".trimMargin())

        }

    }


    private fun `render function onDelete`() {

        if (CrudListenerCallbacks.hasDeleteCallback(this.entityCrudApiDef.entityDef)) {
            append("""
                |
                |
                |    override fun on${this.entityCrudApiDef.entityDef.entityUqcn}Deleted(entity: ${this.entityCrudApiDef.entityDef.entityUqcn}) {
                |
                |        this.indexService.deleteById(entity.id)
                |
                |    }
                |""".trimMargin())
        }

    }


}
