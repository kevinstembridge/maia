package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef

class ForeignKeyReferenceServiceRenderer(
        private val entityDef: EntityDef,
        private val referencingEntityDefs: List<EntityDef>
) : AbstractKotlinRenderer(
        entityDef.foreignKeyReferencesServiceClassDef
) {


    init {

        this.referencingEntityDefs.forEach { referencingEntityDef ->
            addConstructorArg(ClassFieldDef.aClassField(referencingEntityDef.entityRepoFqcn.uqcn.firstToLower(), referencingEntityDef.entityRepoFqcn).privat().build())
        }

    }


    override fun renderPreClassFields() {

        `render the logger class field`()

    }


    override fun renderFunctions() {

        renderFunction_checkForeignKeyReferences()

    }


    private fun renderFunction_checkForeignKeyReferences() {

        addImportFor(Fqcns.FOREIGN_KEY_REFERENCES_EXIST_RESPONSE_DTO)

        val idFieldType = this.entityDef.primaryKeyClassFields.first().fieldType
        addImportFor(idFieldType)

        blankLine()
        blankLine()
        appendLine("    fun checkForeignKeyReferences(id: ${idFieldType.unqualifiedToString}): ${Fqcns.FOREIGN_KEY_REFERENCES_EXIST_RESPONSE_DTO.uqcn} {")

        appendDeleteChecks(
            referencedEntityDef = this.entityDef,
            referencingEntityDefs = this.referencingEntityDefs,
            argsCsv = "id",
            repoNameFor = { it.entityRepoFqcn.uqcn.firstToLower() },
            statementWhenReferenced = { "return ${Fqcns.FOREIGN_KEY_REFERENCES_EXIST_RESPONSE_DTO.uqcn}(id, true, \"${it.entityBaseName}\")" }
        )

        blankLine()
        appendLine("        return ${Fqcns.FOREIGN_KEY_REFERENCES_EXIST_RESPONSE_DTO.uqcn}(id, false, null)")
        blankLine()
        appendLine("    }")

    }


}
