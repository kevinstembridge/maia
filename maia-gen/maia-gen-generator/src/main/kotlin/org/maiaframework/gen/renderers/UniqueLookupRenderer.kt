package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.DatabaseIndexDef
import org.maiaframework.gen.spec.definition.EntityDef


/**
 * Renders the domain-layer unique-value lookup for one unique index of an Entity that has an Entity validator. The
 * index may cover one field or several. It answers "does any row other than this primary key hold this value?"; a
 * null primary key excludes nothing, which is what the async "exists" endpoint needs.
 */
class UniqueLookupRenderer(
    private val entityDef: EntityDef,
    private val databaseIndexDef: DatabaseIndexDef
) : AbstractKotlinRenderer(
    entityDef.uniqueLookupClassDef(databaseIndexDef)
) {


    override fun renderFunctions() {

        val fields = this.databaseIndexDef.indexDef.classFieldDefs
        fields.forEach { addImportFor(it.fieldType) }
        this.entityDef.primaryKeyClassFields.forEach { addImportFor(it.fieldType) }

        blankLine()
        blankLine()
        appendLine("    fun ${this.entityDef.uniqueLookupFunctionName(this.databaseIndexDef)}(${this.entityDef.uniqueLookupParameters(this.databaseIndexDef)}): Boolean")

    }


}
