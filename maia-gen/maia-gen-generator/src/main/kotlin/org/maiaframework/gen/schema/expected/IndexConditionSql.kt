package org.maiaframework.gen.schema.expected

import org.maiaframework.gen.spec.definition.IndexConditionDef


object IndexConditionSql {


    /** The predicate of a partial Database Index, as written after WHERE in CREATE INDEX and in an upsert's conflict target. */
    fun of(conditionDef: IndexConditionDef): String {

        // Enum constant names need no escaping.
        val values = conditionDef.enumValueNames.joinToString(", ") { "'$it'" }

        return "${conditionDef.entityFieldDef.dbColumnFieldDef.tableColumnName} IN ($values)"

    }


}
