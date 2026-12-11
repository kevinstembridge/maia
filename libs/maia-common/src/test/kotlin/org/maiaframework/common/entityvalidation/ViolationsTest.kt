package org.maiaframework.common.entityvalidation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test


class ViolationsTest {


    @Test
    fun `an empty accumulator gives a valid result`() {

        val violations = Violations()

        assertThat(violations.isEmpty).isTrue()
        assertThat(violations.toResult().isValid).isTrue()

    }


    @Test
    fun `added violations come out in order in the result`() {

        val violations = Violations()
        val first = Violation(ConstraintKind.NOT_BLANK, "name", emptyMap(), "Name must not be blank")
        violations.add(first)
        violations.add(ConstraintKind.UNIQUE, null, mapOf("fields" to listOf("a", "b")), "Clash")

        val result = violations.toResult()

        assertThat(violations.size).isEqualTo(2)
        assertThat(result.violations).hasSize(2)
        assertThat(result.violations[0]).isEqualTo(first)
        assertThat(result.objectViolations).hasSize(1)

    }


    @Test
    fun `a result is not affected by later additions`() {

        val violations = Violations()
        violations.add(ConstraintKind.MIN, "count", mapOf("value" to 1L), "Count must be at least 1")
        val result = violations.toResult()

        violations.add(ConstraintKind.MAX, "count", mapOf("value" to 5L), "Count must be at most 5")

        assertThat(result.violations).hasSize(1)

    }


}
