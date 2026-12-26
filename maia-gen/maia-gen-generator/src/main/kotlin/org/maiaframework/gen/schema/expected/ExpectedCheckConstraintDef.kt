package org.maiaframework.gen.schema.expected


data class ExpectedCheckConstraintDef(
    /** Unique within its table, without the schema, and within Postgres's identifier length limit. */
    val name: String,
    /** The condition as written between the parentheses of `CHECK (...)`. Postgres rewrites it when storing it. */
    val conditionSql: String,
) {


    /** As written in CREATE TABLE, and after ADD in ALTER TABLE. */
    val definitionSql: String
        get() = "CONSTRAINT $name CHECK ($conditionSql)"


    /**
     * The [name] as the database holds it, because Postgres folds an unquoted name to lower case. A function rather than a
     * property, so that it stays out of the schema check's JSON report.
     */
    fun foldedName(): String = name.lowercase()


}
