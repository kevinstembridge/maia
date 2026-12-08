package org.maiaframework.props

import org.maiaframework.common.entityvalidation.ConstraintKind
import org.maiaframework.common.entityvalidation.ValidationResult
import org.maiaframework.common.entityvalidation.Violation
import java.time.LocalDate

data class SetPropertyRequestDto(
    val propertyValue: String,
    val comment: String?,
    val reviewDate: LocalDate?
) {


    /** Reports every broken rule at once; the endpoint turns a failing result into a 422. */
    fun validate(): ValidationResult {

        val violations = mutableListOf<Violation>()

        if (this.propertyValue.isBlank()) {
            violations.add(Violation(ConstraintKind.NOT_BLANK, "propertyValue", emptyMap(), "Property value must not be blank"))
        }

        if (this.propertyValue.length > PROPERTY_VALUE_MAX_LENGTH) {
            violations.add(lengthViolation("propertyValue", "Property value", PROPERTY_VALUE_MAX_LENGTH))
        }

        if (this.comment != null && this.comment.length > COMMENT_MAX_LENGTH) {
            violations.add(lengthViolation("comment", "Comment", COMMENT_MAX_LENGTH))
        }

        return ValidationResult.of(violations)

    }


    private fun lengthViolation(field: String, label: String, max: Long) =
        Violation(ConstraintKind.LENGTH, field, mapOf("max" to max), "$label length must be at most $max")


    private companion object {

        const val PROPERTY_VALUE_MAX_LENGTH = 2000L

        const val COMMENT_MAX_LENGTH = 200L

    }


}
