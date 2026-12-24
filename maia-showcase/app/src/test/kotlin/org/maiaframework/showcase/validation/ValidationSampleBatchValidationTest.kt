package org.maiaframework.showcase.validation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.common.entityvalidation.ConstraintKind
import org.maiaframework.common.entityvalidation.ValidationResult
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.enums.SomeEnum
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import java.time.Period
import java.util.UUID


/**
 * Seam: the generated [ValidationSampleValidator] built with different lookups (repo-backed, caching batch) against a
 * real database, and a batch caller that validates many rows. The REST create endpoint is the reference for what the
 * Violations of a row should be.
 */
class ValidationSampleBatchValidationTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var refCrudService: ValidationRefCrudService


    @Autowired
    private lateinit var sampleCrudService: ValidationSampleCrudService


    @Autowired
    private lateinit var uniqueLookups: ValidationSampleUniqueLookups


    @Autowired
    private lateinit var foreignKeyLookups: ValidationSampleForeignKeyLookups


    @Autowired
    private lateinit var batchValidation: ValidationSampleBatchValidation


    private lateinit var refId: UUID


    @BeforeEach
    fun setUp() {

        truncateTable(ValidationSampleEntityMeta.SCHEMA_AND_TABLE_NAME)
        this.refId = refCrudService.create(ValidationRefEntity.newInstance("a ref")).id

    }


    private inner class Row(
        val lengthText: String = "abcd",
        val uniqueCode: String = "u-${UUID.randomUUID()}",
        val ref: UUID = refId,
        val groupCode: String = "g-${UUID.randomUUID()}",
        val optionalNote: String? = "note",
        val sampleEnumNullable: SomeEnum? = null
    ) {

        fun toEntity() = ValidationSampleEntity.newInstance(
            baseCode = "BC", baseName = "base name", email = "a@example.com", emailNullable = null,
            groupCode = groupCode, itemCode = "i", lengthText = lengthText, lengthTextNullable = null,
            maxCount = 100, maxCountNullable = null, minCount = 1, minCountNullable = null,
            notBlankText = "x", notBlankTextNullable = "x", notEmptyText = "x", notEmptyTextNullable = "x",
            optionalNote = optionalNote, optionalRef = null, ref = ref, requiredNote = "note",
            sampleEnum = SomeEnum.OK, sampleEnumNullable = sampleEnumNullable,
            samplePeriod = Period.ofYears(1), samplePeriodNullable = null,
            uniqueCode = uniqueCode, website = "https://example.com", websiteNullable = null
        )

        fun toJson(): String = asJson(mapOf(
            "baseCode" to "BC", "baseName" to "base name", "email" to "a@example.com", "emailNullable" to null,
            "groupCode" to groupCode, "itemCode" to "i", "lengthText" to lengthText, "lengthTextNullable" to null,
            "maxCount" to 100, "maxCountNullable" to null, "minCount" to 1, "minCountNullable" to null,
            "notBlankText" to "x", "notBlankTextNullable" to "x", "notEmptyText" to "x", "notEmptyTextNullable" to "x",
            "optionalNote" to optionalNote, "optionalRef" to null, "ref" to ref, "requiredNote" to "note",
            "sampleEnum" to "OK", "sampleEnumNullable" to sampleEnumNullable?.name, "samplePeriod" to "P1Y", "samplePeriodNullable" to null,
            "uniqueCode" to uniqueCode, "website" to "https://example.com", "websiteNullable" to null
        ))

    }


    private fun ValidationResult.shape() = this.violations.map { it.code to it.field }


    private fun repoBackedValidator() = ValidationSampleValidator(
        groupCodeAndItemCodeLookup = uniqueLookups,
        uniqueCodeLookup = uniqueLookups,
        refExistsLookup = foreignKeyLookups,
        optionalRefExistsLookup = foreignKeyLookups
    )


    private fun cachingValidator(counter: CountingForeignKeyLookups): ValidationSampleValidator {
        val caching = CachingValidationSampleForeignKeyLookups(counter, counter)
        return ValidationSampleValidator(uniqueLookups, caching, caching, uniqueLookups)
    }


    private class CountingForeignKeyLookups(private val delegate: ValidationSampleForeignKeyLookups) :
        ValidationSampleRefExistsLookup, ValidationSampleOptionalRefExistsLookup {

        var queries = 0

        override fun refExists(ref: UUID): Boolean { queries++; return delegate.refExists(ref) }

        override fun optionalRefExists(optionalRef: UUID): Boolean { queries++; return delegate.optionalRefExists(optionalRef) }

    }


    @Test
    fun `the same validator class gives the same answers with repo-backed and caching lookups`() {

        sampleCrudService.create(Row(uniqueCode = "taken").toEntity())
        val rows = listOf(Row(), Row(lengthText = "ab"), Row(uniqueCode = "taken"), Row(ref = UUID.randomUUID()))

        val viaRepo = rows.map { repoBackedValidator().validate(it.toEntity()) }
        val viaCache = rows.map { cachingValidator(CountingForeignKeyLookups(foreignKeyLookups)).validate(it.toEntity()) }

        assertThat(viaRepo.map { it.shape() }).containsExactly(
            emptyList(),
            listOf(ConstraintKind.LENGTH to "lengthText"),
            listOf(ConstraintKind.UNIQUE to "uniqueCode"),
            listOf(ConstraintKind.FOREIGN_KEY to "ref")
        )
        assertThat(viaCache.map { it.shape() }).isEqualTo(viaRepo.map { it.shape() })

    }


    @Test
    fun `a caching lookup queries a repeated reference once however many rows use it`() {

        val counter = CountingForeignKeyLookups(foreignKeyLookups)
        val validator = cachingValidator(counter)

        repeat(50) { assertThat(validator.validate(Row().toEntity()).isValid).isTrue() }

        assertThat(counter.queries).isEqualTo(1)

    }


    @Test
    fun `a batch validates every row, records each result and carries on past failures`() {

        sampleCrudService.create(Row(uniqueCode = "taken").toEntity())
        val missingRef = UUID.randomUUID()
        val rows = listOf(
            Row(), Row(lengthText = "ab"), Row(), Row(uniqueCode = "taken"),
            Row(ref = missingRef), Row(ref = missingRef), Row()
        )

        val outcomes = batchValidation.validateAll(rows.map { it.toEntity() })

        assertThat(outcomes.map { it.rowNumber }).containsExactly(1, 2, 3, 4, 5, 6, 7)
        assertThat(outcomes.map { it.result.isValid }).containsExactly(true, false, true, false, false, false, true)
        assertThat(outcomes[1].result.shape()).containsExactly(ConstraintKind.LENGTH to "lengthText")
        assertThat(outcomes[3].result.shape()).containsExactly(ConstraintKind.UNIQUE to "uniqueCode")
        assertThat(outcomes[5].result.shape()).containsExactly(ConstraintKind.FOREIGN_KEY to "ref")

    }


    @Test
    fun `a batch records the conditional presence Violations of a row and carries on`() {

        val rows = listOf(
            Row(),
            Row(sampleEnumNullable = null, optionalNote = null),
            Row(sampleEnumNullable = SomeEnum.OK, optionalNote = "note"),
            Row(sampleEnumNullable = SomeEnum.NOT_OK, optionalNote = "note")
        )

        val outcomes = batchValidation.validateAll(rows.map { it.toEntity() })

        assertThat(outcomes.map { it.result.isValid }).containsExactly(true, false, false, true)
        assertThat(outcomes[1].result.shape()).containsExactly(ConstraintKind.REQUIRED_UNLESS to "optionalNote")
        assertThat(outcomes[2].result.shape()).containsExactly(ConstraintKind.FORBIDDEN_WHEN to "optionalNote")

    }


    @Test
    fun `the batch path gives the same Violations as the REST path for the same data`() {

        assertThat_POST("/api/validation-sample/create", Row(uniqueCode = "taken").toJson()).hasStatus(HttpStatus.CREATED)

        val rows = listOf(
            Row(lengthText = "ab"),
            Row(uniqueCode = "taken"),
            Row(ref = UUID.randomUUID()),
            Row(lengthText = "ab", ref = UUID.randomUUID())
        )

        val batchShapes = batchValidation.validateAll(rows.map { it.toEntity() })
            .map { outcome -> outcome.result.violations.map { "${it.code}:${it.field}" } }

        val restShapes = rows.map { row ->
            val violations = mutableListOf<String>()
            assertThat_POST("/api/validation-sample/create", row.toJson())
                .hasStatus(422)
                .bodyJson()
                .extractingPath("$.violations").asList()
                .allSatisfy { v -> v as Map<*, *>; violations.add("${v["code"]}:${v["field"]}") }
            violations.toList()
        }

        assertThat(batchShapes.flatten()).isNotEmpty()
        batchShapes.zip(restShapes).forEach { (batch, rest) ->
            assertThat(batch).containsExactlyInAnyOrderElementsOf(rest)
        }

    }


}
