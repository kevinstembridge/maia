package org.maiaframework.props

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.common.entityvalidation.ConstraintKind


class SetPropertyRequestDtoTest {


    @Test
    fun `a value within the limits is valid`() {

        val result = SetPropertyRequestDto("x".repeat(2000), "y".repeat(200), null).validate()

        assertThat(result.isValid).isTrue()

    }


    @Test
    fun `a blank value is a NOT_BLANK violation on propertyValue`() {

        val result = SetPropertyRequestDto("  ", null, null).validate()

        val violation = result.violations.single()
        assertThat(violation.code).isEqualTo(ConstraintKind.NOT_BLANK)
        assertThat(violation.field).isEqualTo("propertyValue")

    }


    @Test
    fun `every violation is reported, not just the first`() {

        val result = SetPropertyRequestDto("x".repeat(2001), "y".repeat(201), null).validate()

        assertThat(result.violations.map { it.field to it.code }).containsExactlyInAnyOrder(
            "propertyValue" to ConstraintKind.LENGTH,
            "comment" to ConstraintKind.LENGTH
        )

    }


    @Test
    fun `a length violation carries the maximum as a parameter`() {

        val result = SetPropertyRequestDto("ok", "y".repeat(201), null).validate()

        assertThat(result.violations.single().parameters).containsEntry("max", 200L)

    }


}
