package org.maiaframework.common.entityvalidation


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


