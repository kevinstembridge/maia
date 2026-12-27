package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityFieldDef


/**
 * Renders the domain-layer foreign-key-exists lookup for one foreign key field of an Entity that has an Entity
 * validator. It answers "does the row this key points at exist?".
 */
class ForeignKeyExistsLookupRenderer(
    private val entityDef: EntityDef,
    private val field: EntityFieldDef
) : AbstractKotlinRenderer(
    entityDef.foreignKeyExistsLookupClassDef(field)
) {


    override fun renderFunctions() {

        addImportFor(this.field.fieldType)

        blankLine()
        blankLine()
        appendLine("    fun ${this.entityDef.foreignKeyExistsLookupFunctionName(this.field)}(${this.field.classFieldName}: ${this.field.fieldType.fqcn.uqcn}): Boolean")

    }


}
