package org.maiaframework.common.entityvalidation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class ValidationResultTest {


    private val fieldViolation = Violation(ConstraintKind.LENGTH, "name", mapOf("max" to 10), "Name must be at most 10 characters")
    private val objectViolation = Violation(ConstraintKind.UNIQUE, null, mapOf("fields" to listOf("a", "b")), "a and b must be unique together")


    @Test
    fun `a result with no violations is valid`() {

        val result = ValidationResult.valid()

        assertThat(result.isValid).isTrue()
        assertThat(result.violations).isEmpty()

    }


    @Test
    fun `a result reports every violation it was given`() {

        val result = ValidationResult.of(listOf(fieldViolation, objectViolation))

        assertThat(result.isValid).isFalse()
        assertThat(result.violations).containsExactly(fieldViolation, objectViolation)

    }


    @Test
    fun `a result separates field-level from object-level violations`() {

        val result = ValidationResult.of(listOf(fieldViolation, objectViolation))

        assertThat(result.fieldViolations).containsExactly(fieldViolation)
        assertThat(result.objectViolations).containsExactly(objectViolation)

    }


    @Test
    fun `a violation carries code, optional field, parameters and message`() {

        assertThat(fieldViolation.code).isEqualTo(ConstraintKind.LENGTH)
        assertThat(fieldViolation.field).isEqualTo("name")
        assertThat(fieldViolation.parameters).containsEntry("max", 10)
        assertThat(fieldViolation.message).isEqualTo("Name must be at most 10 characters")
        assertThat(objectViolation.field).isNull()

    }


    @Test
    fun `a failing result throws EntityValidationException carrying the result`() {

        val result = ValidationResult.of(listOf(fieldViolation))

        assertThatThrownBy { result.throwIfInvalid() }
            .isInstanceOfSatisfying(EntityValidationException::class.java) {
                assertThat(it.result).isSameAs(result)
            }

    }


    @Test
    fun `a passing result does not throw`() {

        assertThatCode { ValidationResult.valid().throwIfInvalid() }.doesNotThrowAnyException()

    }


    @Test
    fun `an EntityValidationException cannot be built from a passing result`() {

        assertThatThrownBy { EntityValidationException(ValidationResult.valid()) }
            .isInstanceOf(IllegalArgumentException::class.java)

    }


}
