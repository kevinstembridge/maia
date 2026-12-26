package org.maiaframework.gen.schemacheck

import org.maiaframework.gen.schema.expected.ExpectedCheckConstraintDef


data class CheckConstraintMismatch(
    val expected: ExpectedCheckConstraintDef,
    /** What Postgres stores when given [expected]. */
    val expectedStoredDefinition: String,
    val actualStoredDefinition: String,
)
