package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityFieldDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.ForeignKeyFieldType


/**
 * Renders the repo-layer default implementation of every foreign-key-exists lookup of an Entity, as one Spring bean
 * delegating to the referenced Entities' repos.
 */
class ForeignKeyLookupsRenderer(
    private val entityDef: EntityDef
) : AbstractKotlinRenderer(
    entityDef.foreignKeyLookupsImplClassDef
) {


    init {

        this.entityDef.validatorForeignKeyFieldDefs
            .map { foreignEntityDef(it) }
            .distinctBy { it.entityBaseName }
            .forEach { addConstructorArg(ClassFieldDef.aClassField(it.entityRepoFqcn.uqcn.firstToLower(), it.entityRepoFqcn).privat().build()) }

    }


    override fun renderFunctions() {

        this.entityDef.validatorForeignKeyFieldDefs.forEach { field ->

            addImportFor(field.fieldType)
            val repo = foreignEntityDef(field).entityRepoFqcn.uqcn.firstToLower()

            blankLine()
            blankLine()
            appendLine("    override fun ${field.classFieldName}Exists(${field.classFieldName}: ${field.fieldType.fqcn.uqcn}): Boolean {")
            blankLine()
            appendLine("        return this.$repo.existsByPrimaryKey(${field.classFieldName})")
            blankLine()
            appendLine("    }")

        }

    }


    private fun foreignEntityDef(field: EntityFieldDef) =
        (field.fieldType as ForeignKeyFieldType).foreignKeyFieldDef.foreignEntityDef


}
