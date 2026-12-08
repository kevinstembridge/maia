package org.maiaframework.showcase.validation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.common.entityvalidation.ConstraintKind


/**
 * Seam: the generated validator of an Entity with no lookups, constructed directly, asserted through the returned
 * ValidationResult.
 */
class ValidationRefValidatorTest {


    private val validator = ValidationRefValidator()


    @Test
    fun `a name within the limit is valid`() {

        val result = validator.validate(ValidationRefEntity.newInstance("a ref"))

        assertThat(result.isValid).isTrue()

    }


    @Test
    fun `a blank name is reported as NOT_BLANK against the name field`() {

        val result = validator.validate(ValidationRefEntity.newInstance("  "))

        assertThat(result.violations).extracting<ConstraintKind> { it.code }.containsExactly(ConstraintKind.NOT_BLANK)
        assertThat(result.violations.single().field).isEqualTo("name")

    }


    @Test
    fun `a name over 100 characters is reported as LENGTH`() {

        val result = validator.validate(ValidationRefEntity.newInstance("x".repeat(101)))

        assertThat(result.violations).extracting<ConstraintKind> { it.code }.containsExactly(ConstraintKind.LENGTH)

    }


}
