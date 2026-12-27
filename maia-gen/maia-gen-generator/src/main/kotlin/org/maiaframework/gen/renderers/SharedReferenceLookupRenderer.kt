package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.SharedReferenceRuleDef


/**
 * Renders the domain-layer lookup for one Shared reference rule of an Entity. It answers "which shared record does the
 * record this key points at refer to?".
 */
class SharedReferenceLookupRenderer(
    entityDef: EntityDef,
    private val rule: SharedReferenceRuleDef
) : AbstractKotlinRenderer(
    entityDef.sharedReferenceLookupClassDef(rule)
) {


    override fun renderFunctions() {

        val field = this.rule.fieldDef
        val sharedField = this.rule.sharedFieldDef

        addImportFor(field.fieldType)
        addImportFor(sharedField.fieldType)

        blankLine()
        blankLine()
        appendLine("    /** Null if the ${field.classFieldName} does not exist, or has no ${sharedField.classFieldName}. */")
        appendLine("    fun ${this.rule.lookupFunctionName}(${field.classFieldName}: ${field.fieldType.fqcn.uqcn}): ${sharedField.fieldType.fqcn.uqcn}?")

    }


}
