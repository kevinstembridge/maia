package org.maiaframework.gen.spec.definition.builders

import org.maiaframework.gen.spec.definition.AuthorityDef
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityEditPageDef
import org.maiaframework.gen.spec.definition.EntityUpdateApiDef

@MaiaDslMarker
class EntityEditPageDefBuilder(private val entityDef: EntityDef) {

    var pageTitle: String = "Edit ${entityDef.entityBaseName.toTitleCase()}"

    var authority: AuthorityDef? = entityDef.entityCrudApiDef?.updateApiDef?.crudApiDef?.authorityDef

    fun build(): EntityEditPageDef {

        val editPageDef = EntityEditPageDef(entityDef, pageTitle, authority)

        checkDependentSelects(editPageDef.updateApiDef)

        return editPageDef

    }


    private fun checkDependentSelects(updateApiDef: EntityUpdateApiDef) {

        val editableFields = entityDef.allEntityFields.filter { it.classFieldDef.isEditableByUser.value && it.classFieldDef.displayName != null }

        checkDependentSelectsHaveASource(entityDef, "edit form", editableFields) { fieldDef, sourceFieldDef ->

            val fieldName = fieldDef.classFieldName
            val sourceFieldName = sourceFieldDef.classFieldName

            ("the value of '$sourceFieldName' is not available to the form, which loads it only for a select or a typeahead. Make the " +
                "Entity it refers to selectable(), or declare a typeahead on '$sourceFieldName' or on '$fieldName'.")
                .takeUnless { updateApiDef.loadsReferenceOf(sourceFieldDef) }

        }

    }

}
