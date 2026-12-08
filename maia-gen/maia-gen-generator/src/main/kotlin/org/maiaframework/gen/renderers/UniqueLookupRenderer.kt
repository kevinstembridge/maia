package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.DatabaseIndexDef
import org.maiaframework.gen.spec.definition.EntityDef


/**
 * Renders the domain-layer unique-value lookup for one single-field unique index of an Entity that has an Entity
 * validator. It answers "does any row other than this primary key hold this value?"; a null primary key excludes
 * nothing, which is what the async "exists" endpoint needs.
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
        val parameters = fields.joinToString("") { "${it.classFieldName}: ${it.fqcn.uqcn}, " }

        blankLine()
        blankLine()
        appendLine("    fun isTaken(${parameters}excludingPrimaryKey: ${this.entityDef.primaryKeyType}?): Boolean")

    }


}
