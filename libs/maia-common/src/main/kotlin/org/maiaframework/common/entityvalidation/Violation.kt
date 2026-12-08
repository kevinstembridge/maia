package org.maiaframework.common.entityvalidation

/**
 * One broken rule. [field] is null for an object-level Violation.
 */
data class Violation(
    val code: ConstraintKind,
    val field: String?,
    val parameters: Map<String, Any?>,
    val message: String
) {


    val isFieldLevel: Boolean = this.field != null


}
