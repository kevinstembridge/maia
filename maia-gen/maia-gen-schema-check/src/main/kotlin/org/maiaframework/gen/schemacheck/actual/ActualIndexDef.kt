package org.maiaframework.gen.schemacheck.actual

import org.maiaframework.gen.spec.definition.jdbc.TableColumnName

data class ActualIndexDef(
    val name: String,
    val columns: List<TableColumnName>,
    val unique: Boolean,
    /** True if any part of the Database Index is an expression. [columns] holds only its plain columns. */
    val hasExpression: Boolean = false,
    /** True if the Database Index covers only the rows meeting a condition. */
    val isPartial: Boolean = false,
)
