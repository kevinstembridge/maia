package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef


/**
 * Renders the repo-layer default implementation of every foreign-key-exists and Shared reference lookup of an Entity,
 * as one Spring bean delegating to the referenced Entities' repos.
 */
class ForeignKeyLookupsRenderer(
    private val entityDef: EntityDef
) : AbstractKotlinRenderer(
    entityDef.foreignKeyLookupsImplClassDef
) {


    init {

        this.entityDef.validatorForeignKeyFieldDefs
            .map { it.requireForeignEntityDef() }
            .distinctBy { it.entityBaseName }
            .forEach { addConstructorArg(ClassFieldDef.aClassField(it.entityRepoFqcn.uqcn.firstToLower(), it.entityRepoFqcn).privat().build()) }

    }


    override fun renderFunctions() {

        this.entityDef.validatorForeignKeyFieldDefs.forEach { field ->

            addImportFor(field.fieldType)
            val repo = field.requireForeignEntityDef().entityRepoFqcn.uqcn.firstToLower()

            blankLine()
            blankLine()
            appendLine("    override fun ${this.entityDef.foreignKeyExistsLookupFunctionName(field)}(${field.classFieldName}: ${field.fieldType.fqcn.uqcn}): Boolean {")
            blankLine()
            appendLine("        return this.$repo.existsByPrimaryKey(${field.classFieldName})")
            blankLine()
            appendLine("    }")

        }

        this.entityDef.sharedReferenceRuleDefs.forEach { rule ->

            val field = rule.fieldDef
            val sharedField = rule.sharedFieldDef
            val repo = field.requireForeignEntityDef().entityRepoFqcn.uqcn.firstToLower()

            blankLine()
            blankLine()
            appendLine("    override fun ${rule.lookupFunctionName}(${field.classFieldName}: ${field.fieldType.fqcn.uqcn}): ${sharedField.fieldType.fqcn.uqcn}? {")
            blankLine()
            appendLine("        return this.$repo.findByPrimaryKeyOrNull(${field.classFieldName})?.${sharedField.classFieldName}")
            blankLine()
            appendLine("    }")

        }

    }

}
