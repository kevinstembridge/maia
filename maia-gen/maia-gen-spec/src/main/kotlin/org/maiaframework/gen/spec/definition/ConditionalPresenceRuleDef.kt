package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.definition.lang.EnumFieldType


/**
 * Which way a Conditional presence rule turns on the value of its enum field. The enum constant's name is also the
 * name of the Violation's constraint kind.
 */
enum class ConditionalPresenceKind(
    /** The Entity builder function that declares the rule. */
    val functionName: String,
    /** What the rule's default message says about the field, ahead of the other field's name. */
    val messagePhrase: String
) {

    /** The field must be present unless the enum field has one of the values. */
    REQUIRED_UNLESS("requiredUnless", "is required unless"),

    /** The field must be absent when the enum field has one of the values. */
    FORBIDDEN_WHEN("forbiddenWhen", "must be empty when")

}


/**
 * A Conditional presence rule: the presence of the nullable [dependentFieldDef] depends on the value of the enum
 * field [whenFieldDef] being one of [values].
 */
class ConditionalPresenceRuleDef(
    val kind: ConditionalPresenceKind,
    val dependentFieldDef: EntityFieldDef,
    val whenFieldDef: EntityFieldDef,
    val values: List<String>
) {


    /** The name of the nullable field whose presence the rule governs. */
    val dependentFieldName: String
        get() = dependentFieldDef.classFieldName.value


    /** The name of the enum field whose value the rule turns on. */
    val whenFieldName: String
        get() = whenFieldDef.classFieldName.value


    /** The enum of the field whose value the rule turns on. */
    val whenEnumDef: EnumDef
        get() = (whenFieldDef.classFieldDef.fieldType as EnumFieldType).enumDef

}
