package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.SelectOptionsDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField


/**
 * Renders the service that rebuilds the list of a Selectable Entity from the database, after a change that bypassed the
 * CRUD service (ADR-0019). There is no endpoint for it: [RebuildSelectOptionsJobRenderer] renders the Job that calls it.
 */
class SelectOptionsRebuildServiceRenderer(
    private val selectOptionsDef: SelectOptionsDef
) : AbstractKotlinRenderer(
    selectOptionsDef.rebuildServiceClassDef
) {


    init {

        addConstructorArg(aClassField("selectOptionsRepo", selectOptionsDef.repoClassDef.fqcn).privat().build())

    }


    override fun renderFunctions() {

        val whatIsReplaced = if (selectOptionsDef.isSplit) "every list" else "the whole list"

        append("""
            |
            |
            |    /** Replaces $whatIsReplaced with what the database holds now. */
            |    fun rebuild() {
            |
            |        this.selectOptionsRepo.populate()
            |
            |    }
            |""".trimMargin())

    }


}
