package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.SelectOptionsDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField


/**
 * Renders the service that rebuilds the list of a Selectable Entity from the database, after a change that bypassed the
 * CRUD service (ADR-0019). There is no endpoint for it: [RebuildSelectOptionsJobRenderer] renders the Job that calls it.
 */
class SelectOptionsRebuildServiceRenderer(
    selectOptionsDef: SelectOptionsDef
) : AbstractKotlinRenderer(
    selectOptionsDef.rebuildServiceClassDef
) {


    init {

        addConstructorArg(aClassField("selectOptionsRepo", selectOptionsDef.repoClassDef.fqcn).privat().build())

    }


    override fun renderFunctions() {

        append("""
            |
            |
            |    /** Replaces the whole list with what the database holds now. */
            |    fun rebuild() {
            |
            |        this.selectOptionsRepo.populate()
            |
            |    }
            |""".trimMargin())

    }


}
