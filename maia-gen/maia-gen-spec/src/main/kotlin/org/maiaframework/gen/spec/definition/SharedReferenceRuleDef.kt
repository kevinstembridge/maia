package org.maiaframework.gen.spec.definition


/**
 * A Shared reference rule: the record that the foreign key [fieldDef] refers to must have the same value for its own
 * foreign key named [sharedFieldDef] as the Entity does.
 */
class SharedReferenceRuleDef(
    val fieldDef: EntityFieldDef,
    val sharedFieldDef: EntityFieldDef
) {


    /**
     * The name of the lookup function answering "which shared record does the record this key points at refer to?",
     * such as `countryOfRegion`.
     */
    val lookupFunctionName: String =
        "${sharedFieldDef.classFieldName.value}Of${fieldDef.classFieldName.value.replaceFirstChar { it.uppercase() }}"


}
