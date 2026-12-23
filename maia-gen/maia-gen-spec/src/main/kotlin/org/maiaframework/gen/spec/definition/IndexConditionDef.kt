package org.maiaframework.gen.spec.definition


/** Restricts an index to the rows where the enum field [entityFieldDef] has one of [enumValueNames]. */
class IndexConditionDef(
    val entityFieldDef: EntityFieldDef,
    val enumValueNames: List<String>
)
