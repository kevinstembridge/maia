package org.maiaframework.gen.schema.expected

import org.maiaframework.gen.spec.definition.jdbc.TableColumnName

data class ExpectedIndexDef(
    val name: String,
    val columns: List<TableColumnName>,
    val unique: Boolean,
    val lowercasedColumns: Set<TableColumnName> = emptySet(),
    /** The predicate of a partial Database Index, or null if the Database Index covers every row. */
    val conditionSql: String? = null,
    val nullsEqual: Boolean = false,
) {

    /**
     * A Database Index over an expression, a partial one, or one that treats nulls as equal is not recognised by its columns in
     * the database, only by its name.
     */
    val isMatchedByName: Boolean
        get() = lowercasedColumns.isNotEmpty() || conditionSql != null || nullsEqual


    /** What follows the table name in CREATE INDEX: the indexed columns and expressions, then any null rule and condition. */
    val definitionSql: String
        get() {
            val columnList = columns.joinToString(", ") { if (it in lowercasedColumns) "lower($it)" else "$it" }
            return "($columnList)" + (if (nullsEqual) " NULLS NOT DISTINCT" else "") + conditionSql?.let { " WHERE $it" }.orEmpty()
        }

}
