package org.maiaframework.common.entityvalidation


/**
 * The stable, machine-readable kind of a broken rule. The code (the enum name) and its
 * parameters are a contract; messages may change.
 */
enum class ConstraintKind {
    REQUIRED,
    NOT_NULL,
    NOT_BLANK,
    NOT_EMPTY,
    LENGTH,
    MIN,
    MAX,
    EMAIL,
    URL,
    ENUM,
    PERIOD,
    UNIQUE,
    FOREIGN_KEY
}


/**
 * One broken rule. [field] is null for an object-level Violation.
 */
data class Violation(
    val code: ConstraintKind,
    val field: String?,
    val parameters: Map<String, Any?>,
    val message: String
) {

    val isFieldLevel: Boolean
        get() = this.field != null

}


/**
 * Every Violation found when validating one object, or none. A value, not an exception.
 */
class ValidationResult private constructor(val violations: List<Violation>) {


    val isValid: Boolean
        get() = violations.isEmpty()

    val fieldViolations: List<Violation>
        get() = violations.filter { it.field != null }

    val objectViolations: List<Violation>
        get() = violations.filter { it.field == null }


    /** Throws [EntityValidationException] if this result has any Violation; otherwise does nothing. */
    fun throwIfInvalid() {

        if (!isValid) {
            throw EntityValidationException(this)
        }

    }


    override fun toString() = "ValidationResult(violations=$violations)"


    companion object {

        private val VALID = ValidationResult(emptyList())

        fun valid(): ValidationResult = VALID

        fun of(violations: List<Violation>): ValidationResult =
            if (violations.isEmpty()) VALID else ValidationResult(violations.toList())

    }


}


class EntityValidationException(val result: ValidationResult) : RuntimeException(messageOf(result)) {


    init {
        require(!result.isValid) { "EntityValidationException requires a failing ValidationResult" }
    }


    private companion object {

        fun messageOf(result: ValidationResult) = result.violations.joinToString("; ") { v ->
            if (v.field != null) "${v.field}: ${v.message}" else v.message
        }

    }


}
