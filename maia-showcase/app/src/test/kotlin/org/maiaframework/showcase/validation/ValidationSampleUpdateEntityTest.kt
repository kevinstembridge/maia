package org.maiaframework.showcase.validation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.common.entityvalidation.EntityValidationException
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.enums.SomeEnum
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.ErrorResponseException
import java.time.Instant
import java.time.Period
import java.util.UUID

/**
 * Seam: the generated CRUD service's `update(entity)` for an UNVERSIONED Entity that opts in to the Entity validator,
 * called with a hand-built Entity.
 */
class ValidationSampleUpdateEntityTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var refCrudService: ValidationRefCrudService


    @Autowired
    private lateinit var sampleCrudService: ValidationSampleCrudService


    @Autowired
    private lateinit var sampleRepo: ValidationSampleRepo


    private lateinit var refId: UUID


    @BeforeEach
    fun setUp() {

        truncateTable(ValidationSampleEntityMeta.SCHEMA_AND_TABLE_NAME)
        this.refId = refCrudService.create(ValidationRefEntity.newInstance("a ref")).id

    }


    @Test
    fun `valid update changes the modifiable fields and leaves the create-only fields unchanged`() {

        val id = UUID.randomUUID()
        sampleCrudService.create(entity(id, notBlankText = "original", createdTimestamp = Instant.parse("2024-03-01T10:00:00Z")))

        sampleCrudService.update(entity(id, notBlankText = "changed", createdTimestamp = Instant.parse("2020-01-01T00:00:00Z")))

        val stored = sampleRepo.findByPrimaryKeyOrNull(id)!!
        assertThat(stored.notBlankText).isEqualTo("changed")
        assertThat(stored.createdTimestamp).isEqualTo(Instant.parse("2024-03-01T10:00:00Z"))

    }


    @Test
    fun `invalid update throws EntityValidationException and persists nothing`() {

        val id = UUID.randomUUID()
        sampleCrudService.create(entity(id, notBlankText = "original"))

        assertThatThrownBy { sampleCrudService.update(entity(id, notBlankText = "changed", lengthText = "ab")) }
            .isInstanceOf(EntityValidationException::class.java)

        val stored = sampleRepo.findByPrimaryKeyOrNull(id)!!
        assertThat(stored.notBlankText).isEqualTo("original")
        assertThat(stored.lengthText).isEqualTo("abcd")

    }


    @Test
    fun `update of a missing id throws the record not found problem`() {

        assertThatThrownBy { sampleCrudService.update(entity(UUID.randomUUID(), notBlankText = "x")) }
            .isInstanceOfSatisfying(ErrorResponseException::class.java) { problem ->
                assertThat(problem.statusCode.value()).isEqualTo(404)
                assertThat(problem.body.detail).isEqualTo("No ValidationSample record exists with the given identity")
            }

    }


    private fun entity(
        id: UUID,
        notBlankText: String,
        lengthText: String = "abcd",
        createdTimestamp: Instant = Instant.parse("2020-01-01T00:00:00Z")
    ) = ValidationSampleEntity(
        baseCode = "BC",
        baseName = "base name",
        createdTimestamp = createdTimestamp,
        email = "a@example.com",
        emailNullable = null,
        groupCode = "g-$id",
        id = id,
        itemCode = "i",
        lengthText = lengthText,
        lengthTextNullable = null,
        maxCount = 100,
        maxCountNullable = null,
        minCount = 1,
        minCountNullable = null,
        notBlankText = notBlankText,
        notBlankTextNullable = "x",
        notEmptyText = "x",
        notEmptyTextNullable = "x",
        optionalNote = "note",
        optionalRef = null,
        ref = refId,
        requiredNote = "note",
        sampleEnum = SomeEnum.OK,
        sampleEnumNullable = null,
        samplePeriod = Period.ofYears(1),
        samplePeriodNullable = null,
        uniqueCode = "u-$id",
        website = "https://example.com",
        websiteNullable = null
    )


}
