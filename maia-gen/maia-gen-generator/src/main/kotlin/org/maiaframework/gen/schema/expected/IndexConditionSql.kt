package org.maiaframework.gen.schema.expected

import org.maiaframework.gen.spec.definition.IndexConditionDef
import org.maiaframework.gen.spec.definition.IndexDef
import org.maiaframework.gen.spec.definition.jdbc.TableColumnName


object IndexConditionSql {


    /**
     * The predicate of a partial Database Index, as written after WHERE in CREATE INDEX and in an upsert's conflict target.
     * Null if the Database Index covers every row.
     */
    fun of(indexDef: IndexDef): String? {

        val predicates = listOfNotNull(
            indexDef.limitedToSubtype?.let { "${TableColumnName.typeDiscriminator} = '$it'" },
            indexDef.conditionDef?.let { enumPredicate(it) }
        )

        return predicates.joinToString(" AND ").ifEmpty { null }

    }


    private fun enumPredicate(conditionDef: IndexConditionDef): String {

        // Enum constant names need no escaping.
        val values = conditionDef.enumValueNames.joinToString(", ") { "'$it'" }

        return "${conditionDef.entityFieldDef.dbColumnFieldDef.tableColumnName} IN ($values)"

    }


}
