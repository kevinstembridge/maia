package org.maiaframework.gen.spec.definition.builders

import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityFieldDef
import org.maiaframework.gen.spec.definition.ModelDefinitionException


/**
 * Checks that a generated form has a source for each of its dependent selects. Without one, the select of a split
 * Selectable Entity (ADR-0020) could not tell which list to offer.
 *
 * @param formName such as "create form"
 * @param settableFields the fields that a user can set on the form
 * @param reasonSourceIsMissing says why the form does not have the value of a source, and what to do, or null if it has it
 */
internal fun checkDependentSelectsHaveASource(
    entityDef: EntityDef,
    formName: String,
    settableFields: List<EntityFieldDef>,
    reasonSourceIsMissing: (fieldDef: EntityFieldDef, sourceFieldDef: EntityFieldDef) -> String?
) {

    settableFields.forEach { fieldDef ->

        val splitSelectOptionsDef = fieldDef.foreignKeyFieldDef?.splitSelectOptionsDef ?: return@forEach
        val splitBy = splitSelectOptionsDef.selectableDef.by
        val fieldName = fieldDef.classFieldName

        val sourceFieldDef = entityDef.selectSourceFieldDefFor(fieldDef)

        val reason = if (sourceFieldDef == null) {
            "no rule says which field supplies it. Declare sameReference(\"$fieldName\", \"$splitBy\"), or a typeahead on the field."
        } else {
            reasonSourceIsMissing(fieldDef, sourceFieldDef)
        }

        if (reason != null) {
            throw ModelDefinitionException(
                "The $formName of entity '${entityDef.entityBaseName}' cannot offer field '$fieldName', because " +
                    "'${splitSelectOptionsDef.entityDef.entityBaseName}' is declared selectable(by = \"$splitBy\") and $reason"
            )
        }

    }

}
