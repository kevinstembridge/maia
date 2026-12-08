package org.maiaframework.problem

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.common.entityvalidation.ConstraintKind
import org.maiaframework.common.entityvalidation.ValidationResult
import org.maiaframework.common.entityvalidation.Violation


class ProblemDetailFactoryTest {


    private val factory = ProblemDetailFactory()


    @Test
    fun `field violations are grouped by field with sorted messages and the status is 422`() {

        val result = ValidationResult.of(listOf(
            Violation(ConstraintKind.LENGTH, "name", mapOf("max" to 5L), "Name length must be at most 5"),
            Violation(ConstraintKind.NOT_BLANK, "name", emptyMap(), "Name must not be blank"),
            Violation(ConstraintKind.EMAIL, "email", emptyMap(), "Email must be a valid email address")
        ))

        val problem = factory.validationFailure(result)

        assertThat(problem.status).isEqualTo(422)
        assertThat(problem.properties!!["fieldErrors"]).isEqualTo(mapOf(
            "email" to listOf("Email must be a valid email address"),
            "name" to listOf("Name length must be at most 5", "Name must not be blank")
        ))
        assertThat(problem.properties!!["globalErrors"]).isEqualTo(emptyList<String>())

    }


    @Test
    fun `object violations become global errors and are not field errors`() {

        val result = ValidationResult.of(listOf(
            Violation(ConstraintKind.UNIQUE, null, mapOf("fields" to listOf("a", "b")), "A record already exists")
        ))

        val problem = factory.validationFailure(result)

        assertThat(problem.properties!!["fieldErrors"]).isEqualTo(emptyMap<String, List<String>>())
        assertThat(problem.properties!!["globalErrors"]).isEqualTo(listOf("A record already exists"))

    }


    @Test
    fun `every violation is listed with its code, field, parameters and message`() {

        val result = ValidationResult.of(listOf(
            Violation(ConstraintKind.MIN, "count", mapOf("value" to 1L), "Count must be at least 1"),
            Violation(ConstraintKind.UNIQUE, null, emptyMap(), "Clash")
        ))

        val problem = factory.validationFailure(result)

        assertThat(problem.properties!!["violations"]).isEqualTo(listOf(
            mapOf("code" to "MIN", "field" to "count", "parameters" to mapOf("value" to 1L), "message" to "Count must be at least 1"),
            mapOf("code" to "UNIQUE", "field" to null, "parameters" to emptyMap<String, Any?>(), "message" to "Clash")
        ))

    }


}
