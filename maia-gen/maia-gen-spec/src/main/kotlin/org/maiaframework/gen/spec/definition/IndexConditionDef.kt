package org.maiaframework.gen.spec.definition


/** Restricts a Database Index to the rows where the enum field [entityFieldDef] has one of [enumValueNames]. */
class IndexConditionDef(
    val entityFieldDef: EntityFieldDef,
    val enumValueNames: List<String>
)
