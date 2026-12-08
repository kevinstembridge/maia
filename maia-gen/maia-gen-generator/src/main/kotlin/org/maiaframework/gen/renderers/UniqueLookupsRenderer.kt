package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.EntityDef


/**
 * Renders the repo-layer default implementation of every unique-value lookup of an Entity, as one Spring bean
 * delegating to the Entity's repo.
 */
class UniqueLookupsRenderer(
    private val entityDef: EntityDef
) : AbstractKotlinRenderer(
    entityDef.uniqueLookupsImplClassDef
) {


    init {

        addConstructorArg(ClassFieldDef.aClassField("repo", this.entityDef.entityRepoFqcn).privat().build())

    }


    override fun renderFunctions() {

        this.entityDef.primaryKeyClassFields.forEach { addImportFor(it.fieldType) }

        this.entityDef.validatorUniqueIndexDefs.forEach { index ->

            val field = index.indexDef.classFieldDefs.single()
            addImportFor(field.fieldType)
            val name = field.classFieldName

            val primaryKeyArgs = if (this.entityDef.hasCompositePrimaryKey) {
                this.entityDef.primaryKeyClassFields.joinToString(", ") { "excludingPrimaryKey.${it.classFieldName}" }
            } else {
                "excludingPrimaryKey"
            }

            blankLine()
            blankLine()
            appendLine("    override fun isTaken($name: ${field.fqcn.uqcn}, excludingPrimaryKey: ${this.entityDef.primaryKeyType}?): Boolean {")
            blankLine()
            appendLine("        return if (excludingPrimaryKey == null) {")
            appendLine("            this.repo.${index.existsByFunctionName}($name)")
            appendLine("        } else {")
            appendLine("            this.repo.${index.existsExcludingPrimaryKeyFunctionName}($name, $primaryKeyArgs)")
            appendLine("        }")
            blankLine()
            appendLine("    }")

        }

    }


}
