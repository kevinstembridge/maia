package org.maiaframework.gen.spec.definition.builders

import org.maiaframework.gen.spec.definition.AuthorityDef
import org.maiaframework.gen.spec.definition.EntityCreatePageDef
import org.maiaframework.gen.spec.definition.EntityDef

@MaiaDslMarker
class EntityCreatePageDefBuilder(private val entityDef: EntityDef) {


    var pageTitle: String = "Create ${entityDef.entityBaseName.toTitleCase()}"


    var authority: AuthorityDef? = entityDef.entityCrudApiDef?.createApiDef?.crudApiDef?.authorityDef


    fun build(): EntityCreatePageDef {

        checkDependentSelects()

        return EntityCreatePageDef(entityDef, pageTitle, authority)

    }


    private fun checkDependentSelects() {

        val creatableFields = entityDef.allEntityFields.filter { it.isCreatableByUser.value }

        checkDependentSelectsHaveASource(entityDef, "create form", creatableFields) { fieldDef, sourceFieldDef ->

            val fieldName = fieldDef.classFieldName
            val sourceFieldName = sourceFieldDef.classFieldName

            "'$sourceFieldName' is not on the form. Let the user set it, declare a typeahead on '$fieldName', or make that notCreatableByUser()."
                .takeUnless { sourceFieldDef.isCreatableByUser.value }

        }

    }


}
