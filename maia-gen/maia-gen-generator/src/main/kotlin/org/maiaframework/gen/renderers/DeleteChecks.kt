package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EntityDef


/**
 * Appends an `if` block for each foreign key to check before a [referencedEntityDef] is deleted.
 *
 * A check is for ANY referencing row, active or historical/closed. A closed effective-dated join row still holds a
 * physical FK to the referenced Entity, so deleting it while such a row exists would violate that FK constraint.
 */
internal fun AbstractSourceRenderer.appendDeleteChecks(
    referencedEntityDef: EntityDef,
    referencingEntityDefs: List<EntityDef>,
    argsCsv: String,
    repoNameFor: (EntityDef) -> String,
    statementWhenReferenced: (EntityDef) -> String
) {

    referencingEntityDefs.forEach { referencingEntityDef ->

        referencingEntityDef.selfReferencesOrFirstForeignKeyTo(referencedEntityDef).forEach { field ->

            blankLine()
            appendLine("        if (this.${repoNameFor(referencingEntityDef)}.existsBy${field.classFieldName.firstToUpper()}($argsCsv)) {")
            appendLine("            ${statementWhenReferenced(referencingEntityDef)}")
            appendLine("        }")

        }

    }

}
