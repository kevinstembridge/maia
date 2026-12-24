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


    private val takenCodes = mutableMapOf<String, UUID>()


    private val uniqueCodeLookup = object : ValidationSampleUniqueCodeLookup {
        override fun isTaken(uniqueCode: String, excludingPrimaryKey: UUID?): Boolean {
            val holder = takenCodes[uniqueCode]
            return holder != null && holder != excludingPrimaryKey
        }
    }


    private val takenTuples = mutableMapOf<Pair<String, String>, UUID>()


    private val groupCodeAndItemCodeLookup = object : ValidationSampleGroupCodeAndItemCodeLookup {
        override fun isTaken(groupCode: String, itemCode: String, excludingPrimaryKey: UUID?): Boolean {
            val holder = takenTuples[groupCode to itemCode]
            return holder != null && holder != excludingPrimaryKey
        }
    }


    private val existingRefs = mutableSetOf<UUID>()


    private val lookedUpRefs = mutableListOf<UUID>()


    private val refExistsLookup = object : ValidationSampleRefExistsLookup {
        override fun refExists(ref: UUID): Boolean {
            lookedUpRefs.add(ref)
            return ref in existingRefs
        }
    }


    private val optionalRefExistsLookup = object : ValidationSampleOptionalRefExistsLookup {
        override fun optionalRefExists(optionalRef: UUID): Boolean {
            lookedUpRefs.add(optionalRef)
            return optionalRef in existingRefs
        }
    }


    private val knownRef = UUID.randomUUID().also { existingRefs.add(it) }


    private val validator = ValidationSampleValidator(
        groupCodeAndItemCodeLookup = groupCodeAndItemCodeLookup,
        uniqueCodeLookup = uniqueCodeLookup,
        refExistsLookup = refExistsLookup,
        optionalRefExistsLookup = optionalRefExistsLookup
    )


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
        websiteNullable: String? = null,
        uniqueCode: String = "u",
        groupCode: String = "g",
        itemCode: String = "i",
        ref: UUID = knownRef,
        optionalRef: UUID? = null,
        optionalNote: String? = "note",
        sampleEnumNullable: SomeEnum? = null
    ) = ValidationSampleEntity.newInstance(
        baseCode = baseCode,
        baseName = baseName,
        email = email,
        emailNullable = emailNullable,
        groupCode = groupCode,
        itemCode = itemCode,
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
        optionalNote = optionalNote,
        optionalRef = optionalRef,
        ref = ref,
        requiredNote = requiredNote,
        sampleEnum = SomeEnum.OK,
        sampleEnumNullable = sampleEnumNullable,
        samplePeriod = java.time.Period.ofYears(1),
        samplePeriodNullable = null,
        uniqueCode = uniqueCode,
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


    @Test
    fun `a unique value held by another row is a field-level UNIQUE violation`() {

        takenCodes["dup"] = UUID.randomUUID()

        val result = validator.validate(sample(uniqueCode = "dup"))

        val violation = result.violations.single()
        assertThat(violation.code).isEqualTo(ConstraintKind.UNIQUE)
        assertThat(violation.field).isEqualTo("uniqueCode")
        assertThat(violation.message).isEqualTo("Unique Code is already in use")

    }


    @Test
    fun `a unique value held only by the entity's own row is not a violation`() {

        val entity = sample(uniqueCode = "mine")
        takenCodes["mine"] = entity.id

        assertThat(validator.validate(entity).isValid).isTrue()

    }


    @Test
    fun `a multi-field unique clash is one object-level UNIQUE violation carrying the field names`() {

        takenTuples["g1" to "i1"] = UUID.randomUUID()

        val result = validator.validate(sample(groupCode = "g1", itemCode = "i1"))

        val violation = result.violations.single()
        assertThat(violation.code).isEqualTo(ConstraintKind.UNIQUE)
        assertThat(violation.field).isNull()
        assertThat(violation.parameters).isEqualTo(mapOf("fields" to listOf("groupCode", "itemCode")))
        assertThat(violation.message).isEqualTo("Group Code and Item Code combination is already in use")

    }


    @Test
    fun `a foreign key whose target is missing is a field-level FOREIGN_KEY violation`() {

        val result = validator.validate(sample(ref = UUID.randomUUID()))

        val violation = result.violations.single()
        assertThat(violation.code).isEqualTo(ConstraintKind.FOREIGN_KEY)
        assertThat(violation.field).isEqualTo("ref")
        assertThat(violation.isFieldLevel).isTrue()

    }


    @Test
    fun `a multi-field tuple held only by the entity's own row is not a violation`() {

        val entity = sample(groupCode = "g1", itemCode = "i1")
        takenTuples["g1" to "i1"] = entity.id

        assertThat(validator.validate(entity).isValid).isTrue()

    }


    @Test
    fun `a foreign key whose target exists is valid`() {

        assertThat(validator.validate(sample(ref = knownRef)).isValid).isTrue()

    }


    @Test
    fun `a multi-field tuple that differs in one field is not a violation`() {

        takenTuples["g1" to "i1"] = UUID.randomUUID()

        assertThat(validator.validate(sample(groupCode = "g1", itemCode = "i2")).isValid).isTrue()

    }


    @Test
    fun `a null nullable foreign key is not looked up and is not an error`() {

        val result = validator.validate(sample(optionalRef = null))

        assertThat(result.isValid).isTrue()
        assertThat(lookedUpRefs).containsExactly(knownRef)

    }


    @Test
    fun `a non-null nullable foreign key with a missing target is a violation on that field`() {

        val result = validator.validate(sample(optionalRef = UUID.randomUUID()))

        assertThat(result.violations.single().field).isEqualTo("optionalRef")
        assertThat(result.codesFor("optionalRef")).containsExactly(ConstraintKind.FOREIGN_KEY)

    }



    @Test
    fun `a field required unless another is OK is a violation when that is not OK and the field is absent`() {

        val result = validator.validate(sample(sampleEnumNullable = SomeEnum.NOT_OK, optionalNote = null))

        val violation = result.violations.single { it.code == ConstraintKind.REQUIRED_UNLESS }
        assertThat(violation.field).isEqualTo("optionalNote")
        assertThat(violation.parameters).isEqualTo(mapOf("whenField" to "sampleEnumNullable", "values" to listOf("OK")))
        assertThat(violation.message).isEqualTo("Optional Note is required unless Sample Enum Nullable is OK")

    }


    @Test
    fun `a field required unless another is OK is not a violation when that is OK, or when the field is present`() {

        assertThat(validator.validate(sample(sampleEnumNullable = SomeEnum.OK, optionalNote = null)).isValid).isTrue()
        assertThat(validator.validate(sample(sampleEnumNullable = SomeEnum.NOT_OK, optionalNote = "note")).isValid).isTrue()

    }


    @Test
    fun `when the other field is null the condition is not met, so the field is required`() {

        val absent = validator.validate(sample(sampleEnumNullable = null, optionalNote = null))
        val present = validator.validate(sample(sampleEnumNullable = null, optionalNote = "note"))

        assertThat(absent.codesFor("optionalNote")).containsExactly(ConstraintKind.REQUIRED_UNLESS)
        assertThat(present.isValid).isTrue()

    }


    @Test
    fun `a field forbidden when another is OK is a violation when that is OK and the field is present`() {

        val result = validator.validate(sample(sampleEnumNullable = SomeEnum.OK, optionalNote = "note"))

        val violation = result.violations.single { it.code == ConstraintKind.FORBIDDEN_WHEN }
        assertThat(violation.field).isEqualTo("optionalNote")
        assertThat(violation.parameters).isEqualTo(mapOf("whenField" to "sampleEnumNullable", "values" to listOf("OK")))
        assertThat(violation.message).isEqualTo("Optional Note must be empty when Sample Enum Nullable is OK")

    }


    @Test
    fun `a field forbidden when another is OK is not a violation when that is not OK, or the field is absent`() {

        assertThat(validator.validate(sample(sampleEnumNullable = SomeEnum.OK, optionalNote = null)).isValid).isTrue()
        assertThat(validator.validate(sample(sampleEnumNullable = SomeEnum.NOT_OK, optionalNote = "note")).isValid).isTrue()

    }


    @Test
    fun `when the other field is null a forbiddenWhen rule does not apply`() {

        assertThat(validator.validate(sample(sampleEnumNullable = null, optionalNote = "note")).codesFor("optionalNote")).isEmpty()

    }


    @Test
    fun `both rules on one field make it present exactly when the other field is not OK`() {

        fun codes(enum: SomeEnum?, note: String?) = validator.validate(sample(sampleEnumNullable = enum, optionalNote = note)).codesFor("optionalNote")

        assertThat(codes(SomeEnum.OK, null)).isEmpty()
        assertThat(codes(SomeEnum.OK, "note")).containsExactly(ConstraintKind.FORBIDDEN_WHEN)
        assertThat(codes(SomeEnum.NOT_OK, "note")).isEmpty()
        assertThat(codes(SomeEnum.NOT_OK, null)).containsExactly(ConstraintKind.REQUIRED_UNLESS)

    }


}
