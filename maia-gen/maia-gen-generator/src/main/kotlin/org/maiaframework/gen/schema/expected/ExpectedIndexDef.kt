package org.maiaframework.gen.schema.expected

import org.maiaframework.gen.spec.definition.jdbc.TableColumnName

data class ExpectedIndexDef(
    val name: String,
    val columns: List<TableColumnName>,
    val unique: Boolean,
    val lowercasedColumns: Set<TableColumnName> = emptySet(),
) {

    /** An index over an expression cannot be recognised by its columns in the database, only by its name. */
    val isMatchedByName: Boolean
        get() = lowercasedColumns.isNotEmpty()


    /** The indexed columns and expressions, as they are written in CREATE INDEX. */
    val columnListSql: String
        get() = columns.joinToString(", ") { if (it in lowercasedColumns) "lower($it)" else "$it" }

}
