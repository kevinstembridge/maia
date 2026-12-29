package org.maiaframework.gen.spec.definition.builders

import org.maiaframework.gen.spec.definition.AuthorityDef
import org.maiaframework.gen.spec.definition.EntityCreatePageDef
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.ModelDefinitionException

@MaiaDslMarker
class EntityCreatePageDefBuilder(private val entityDef: EntityDef) {


    var pageTitle: String = "Create ${entityDef.entityBaseName.toTitleCase()}"


    var authority: AuthorityDef? = entityDef.entityCrudApiDef?.createApiDef?.crudApiDef?.authorityDef


    fun build(): EntityCreatePageDef {

        checkDependentSelectsHaveASource()

        return EntityCreatePageDef(entityDef, pageTitle, authority)

    }


    /** Without its source, the select of a split Selectable Entity (ADR-0020) could not tell which list to offer. */
    private fun checkDependentSelectsHaveASource() {

        entityDef.allEntityFields.filter { it.isCreatableByUser.value }.forEach { fieldDef ->

            val splitEntityDef = fieldDef.foreignKeyFieldDef?.splitSelectOptionsDef ?: return@forEach
            val splitBy = splitEntityDef.selectableDef.by
            val fieldName = fieldDef.classFieldName

            fun reject(reason: String): Nothing {
                throw ModelDefinitionException(
                    "The create form of entity '${entityDef.entityBaseName}' cannot offer field '$fieldName', because " +
                        "'${splitEntityDef.entityDef.entityBaseName}' is declared selectable(by = \"$splitBy\") and $reason"
                )
            }

            val sourceFieldDef = entityDef.selectSourceFieldDefFor(fieldDef)
                ?: reject("no rule says which field supplies it. Declare sameReference(\"$fieldName\", \"$splitBy\"), or a typeahead on the field.")

            if (!sourceFieldDef.isCreatableByUser.value) {
                reject("'$splitBy' is not on the form. Let the user set it, declare a typeahead on '$fieldName', or make that notCreatableByUser().")
            }

        }

    }


}
