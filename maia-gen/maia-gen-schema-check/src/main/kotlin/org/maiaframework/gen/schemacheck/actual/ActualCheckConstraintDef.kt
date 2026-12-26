package org.maiaframework.gen.schemacheck.actual

data class ActualCheckConstraintDef(
    val name: String,
    /** As Postgres stores it, e.g. `CHECK ((version > 0))`. */
    val storedDefinition: String,
)
