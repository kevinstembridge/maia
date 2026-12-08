package org.maiaframework.showcase.validation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.common.entityvalidation.ConstraintKind
import org.maiaframework.common.entityvalidation.ValidationResult
import org.maiaframework.showcase.enums.SomeEnum
import java.util.UUID


/**
 * Seam: the generated Entity validator, constructed directly (no Spring, no database), asserted through the
 * returned [ValidationResult].
 */
class ValidationSampleValidatorTest {


    private val validator = ValidationSampleValidator()


    private fun sample(
        baseCode: String? = "BC",
        baseName: String = "base name",
        email: String = "a@example.com",
        emailNullable: String? = null,
        lengthText: String = "abcd",
        lengthTextNullable: String? = null,
        maxCount: Long = 100,
        maxCountNullable: Long? = null,
        minCount: Int = 1,
        minCountNullable: Int? = null,
        notBlankText: String = "x",
        notBlankTextNullable: String? = "x",
        notEmptyText: String = "x",
        notEmptyTextNullable: String? = "x",
        requiredNote: String? = "note",
        website: String = "https://example.com",
        websiteNullable: String? = null
    ) = ValidationSampleEntity.newInstance(
        baseCode = baseCode,
        baseName = baseName,
        email = email,
        emailNullable = emailNullable,
        groupCode = "g",
        itemCode = "i",
        lengthText = lengthText,
        lengthTextNullable = lengthTextNullable,
        maxCount = maxCount,
        maxCountNullable = maxCountNullable,
        minCount = minCount,
        minCountNullable = minCountNullable,
        notBlankText = notBlankText,
        notBlankTextNullable = notBlankTextNullable,
        notEmptyText = notEmptyText,
        notEmptyTextNullable = notEmptyTextNullable,
        optionalNote = null,
        ref = UUID.randomUUID(),
        requiredNote = requiredNote,
        sampleEnum = SomeEnum.OK,
        sampleEnumNullable = null,
        samplePeriod = java.time.Period.ofYears(1),
        samplePeriodNullable = null,
        uniqueCode = "u",
        website = website,
        websiteNullable = websiteNullable
    )


    private fun ValidationResult.codesFor(field: String) = this.violations.filter { it.field == field }.map { it.code }


    @Test
    fun `a valid entity has no violations`() {

        assertThat(validator.validate(sample()).isValid).isTrue()

    }


    @Test
    fun `nullable optional fields may be null`() {

        val result = validator.validate(sample(baseCode = null, emailNullable = null, websiteNullable = null, lengthTextNullable = null, minCountNullable = null, maxCountNullable = null, notEmptyTextNullable = "x"))

        assertThat(result.isValid).isTrue()

    }


    @Test
    fun `a nullable field the spec marks required is checked for null`() {

        val result = validator.validate(sample(requiredNote = null))

        assertThat(result.violations).hasSize(1)
        val violation = result.violations.single()
        assertThat(violation.code).isEqualTo(ConstraintKind.NOT_NULL)
        assertThat(violation.field).isEqualTo("requiredNote")
        assertThat(violation.message).isEqualTo("Required Note must not be null")

    }


    @Test
    fun `not blank rejects blank on non-null and null or blank on nullable`() {

        assertThat(validator.validate(sample(notBlankText = " ")).codesFor("notBlankText")).containsExactly(ConstraintKind.NOT_BLANK)
        assertThat(validator.validate(sample(notBlankTextNullable = null)).codesFor("notBlankTextNullable")).containsExactly(ConstraintKind.NOT_BLANK)
        assertThat(validator.validate(sample(notBlankTextNullable = "")).codesFor("notBlankTextNullable")).containsExactly(ConstraintKind.NOT_BLANK)
        assertThat(validator.validate(sample(notBlankText = "a", notBlankTextNullable = "a")).isValid).isTrue()

    }


    @Test
    fun `not empty rejects empty on non-null and null or empty on nullable but allows blank`() {

        assertThat(validator.validate(sample(notEmptyText = "")).codesFor("notEmptyText")).contains(ConstraintKind.NOT_EMPTY)
        assertThat(validator.validate(sample(notEmptyTextNullable = null)).codesFor("notEmptyTextNullable")).containsExactly(ConstraintKind.NOT_EMPTY)
        assertThat(validator.validate(sample(notEmptyTextNullable = "")).codesFor("notEmptyTextNullable")).containsExactly(ConstraintKind.NOT_EMPTY)
        assertThat(validator.validate(sample(notEmptyText = "a", notEmptyTextNullable = "a")).isValid).isTrue()

    }


    @Test
    fun `length is checked against both bounds and null is allowed on nullable`() {

        val tooShort = validator.validate(sample(lengthText = "ab")).violations.single()
        assertThat(tooShort.code).isEqualTo(ConstraintKind.LENGTH)
        assertThat(tooShort.field).isEqualTo("lengthText")
        assertThat(tooShort.parameters).containsEntry("min", 3L).containsEntry("max", 8L)
        assertThat(tooShort.message).isEqualTo("Length Text length must be between 3 and 8")

        assertThat(validator.validate(sample(lengthText = "abcdefghi")).codesFor("lengthText")).containsExactly(ConstraintKind.LENGTH)
        assertThat(validator.validate(sample(lengthTextNullable = "ab")).codesFor("lengthTextNullable")).containsExactly(ConstraintKind.LENGTH)
        assertThat(validator.validate(sample(lengthText = "abc", lengthTextNullable = "abcdefgh")).isValid).isTrue()

    }


    @Test
    fun `min and max are inclusive and apply to non-null and nullable`() {

        val belowMin = validator.validate(sample(minCount = 0)).violations.single()
        assertThat(belowMin.code).isEqualTo(ConstraintKind.MIN)
        assertThat(belowMin.field).isEqualTo("minCount")
        assertThat(belowMin.parameters).containsEntry("value", 1L)
        assertThat(validator.validate(sample(minCountNullable = 0)).codesFor("minCountNullable")).containsExactly(ConstraintKind.MIN)

        val aboveMax = validator.validate(sample(maxCount = 101)).violations.single()
        assertThat(aboveMax.code).isEqualTo(ConstraintKind.MAX)
        assertThat(aboveMax.parameters).containsEntry("value", 100L)
        assertThat(validator.validate(sample(maxCountNullable = 101)).codesFor("maxCountNullable")).containsExactly(ConstraintKind.MAX)

        assertThat(validator.validate(sample(minCount = 1, minCountNullable = 1, maxCount = 100, maxCountNullable = 100)).isValid).isTrue()

    }


    @Test
    fun `email is checked on non-null and nullable fields`() {

        assertThat(validator.validate(sample(email = "not-an-email")).codesFor("email")).containsExactly(ConstraintKind.EMAIL)
        assertThat(validator.validate(sample(emailNullable = "a@b")).codesFor("emailNullable")).contains(ConstraintKind.EMAIL)
        assertThat(validator.validate(sample(emailNullable = "ok@example.org")).isValid).isTrue()

    }


    @Test
    fun `url is checked on non-null and nullable fields`() {

        assertThat(validator.validate(sample(website = "not a url")).codesFor("website")).containsExactly(ConstraintKind.URL)
        assertThat(validator.validate(sample(websiteNullable = "::bad::")).codesFor("websiteNullable")).containsExactly(ConstraintKind.URL)
        assertThat(validator.validate(sample(websiteNullable = "http://example.com/x")).isValid).isTrue()

    }


    @Test
    fun `inherited fields are checked`() {

        val result = validator.validate(sample(baseName = "x", baseCode = "this code is too long"))

        assertThat(result.codesFor("baseName")).containsExactly(ConstraintKind.LENGTH)
        assertThat(result.codesFor("baseCode")).containsExactly(ConstraintKind.LENGTH)

    }


    @Test
    fun `every broken rule is reported in one result`() {

        val result = validator.validate(sample(requiredNote = null, notBlankText = "", lengthText = "a", minCount = -5, email = "bad", website = "bad url", baseName = ""))

        assertThat(result.violations.map { it.field }).contains(
            "requiredNote", "notBlankText", "lengthText", "minCount", "email", "website", "baseName"
        )
        assertThat(result.objectViolations).isEmpty()
        assertThat(result.violations).allMatch { it.isFieldLevel }

    }


}
