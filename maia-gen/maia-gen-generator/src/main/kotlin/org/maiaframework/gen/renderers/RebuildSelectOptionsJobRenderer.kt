package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.SelectOptionsDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField


/** Renders the Job by which an operator rebuilds the list of a Selectable Entity (ADR-0019). It has no schedule. */
class RebuildSelectOptionsJobRenderer(
    private val selectOptionsDef: SelectOptionsDef
) : AbstractKotlinRenderer(
    selectOptionsDef.rebuildJobClassDef
) {


    init {

        addConstructorArg(aClassField("service", selectOptionsDef.rebuildServiceClassDef.fqcn).privat().build())

    }


    override fun renderPreClassFields() {

        addImportFor(Fqcns.MAIA_JOB_NAME)

        val lists = if (selectOptionsDef.isSplit) "lists" else "list"

        append("""
            |
            |
            |    override val jobName = JobName("${selectOptionsDef.rebuildJobName}")
            |
            |
            |    override val description = "Rebuild the $lists of ${selectOptionsDef.entityDef.entityBaseName} records from the database, after a change that bypassed the CRUD service"
            |""".trimMargin())

    }


    override fun renderFunctions() {

        addImportFor(Fqcns.MAIA_JOB_METRICS)

        append("""
            |
            |
            |    override fun executeJob(jm: JobMetrics) {
            |
            |        this.service.rebuild()
            |
            |    }
            |""".trimMargin())

    }


}
