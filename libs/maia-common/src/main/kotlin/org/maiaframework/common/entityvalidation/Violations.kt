package org.maiaframework.common.entityvalidation


/**
 * Accumulates the [Violation]s found while validating one object, then turns them into a [ValidationResult].
 * Not thread-safe: make one per validation run.
 */
class Violations {


    private val violations = mutableListOf<Violation>()


    val isEmpty: Boolean
        get() = violations.isEmpty()


    val size: Int
        get() = violations.size


    fun add(violation: Violation) {
        violations.add(violation)
    }


    fun add(
        code: ConstraintKind,
        field: String?,
        parameters: Map<String, Any?>,
        message: String
    ) {

        add(Violation(code, field, parameters, message))

    }


    fun toList(): List<Violation> = violations.toList()


    fun toResult(): ValidationResult = ValidationResult.of(violations)


    override fun toString() = "Violations($violations)"


}
