package org.maiaframework.showcase.validation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import java.util.UUID


/**
 * Seam: the generated REST endpoints of an Entity that has opted in to an Entity validator. Asserts HTTP status and
 * body, plus that nothing invalid is persisted.
 */
class ValidationSampleBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var refCrudService: ValidationRefCrudService


    @Autowired
    private lateinit var sampleRepo: ValidationSampleRepo


    private lateinit var refId: UUID


    @BeforeEach
    fun setUp() {

        truncateTable(ValidationSampleEntityMeta.SCHEMA_AND_TABLE_NAME)
        this.refId = refCrudService.create(ValidationRefEntity.newInstance("a ref")).id

    }


    @Test
    fun `a valid create succeeds and is persisted`() {

        assertThat_POST("/api/validation-sample/create", createJson())
            .hasStatus(HttpStatus.CREATED)

        assertThat(sampleRepo.findAllAsSequence().toList()).hasSize(1)

    }


    @Test
    fun `an invalid create returns 422 naming every broken field and persists nothing`() {

        val body = createJson(
            "baseName" to "x",                // inherited field: too short
            "lengthText" to "ab",             // own field: too short
            "email" to "not-an-email",
            "minCount" to 0,
            "notBlankTextNullable" to "   "   // trimmed to null by the JSON mapper, which the validator rejects
        )

        assertThat_POST("/api/validation-sample/create", body)
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""
                {
                    "status": 422,
                    "fieldErrors": {
                        "baseName": ["Base Name length must be between 2 and 20"],
                        "lengthText": ["Length Text length must be between 3 and 8"],
                        "email": ["Email must be a valid email address"],
                        "minCount": ["Min Count must be at least 1"],
                        "notBlankTextNullable": ["Not Blank Text Nullable must not be blank"]
                    },
                    "globalErrors": [],
                    "violations": [
                        { "code": "LENGTH", "field": "baseName", "parameters": { "min": 2, "max": 20 }, "message": "Base Name length must be between 2 and 20" },
                        { "code": "EMAIL", "field": "email", "parameters": {} },
                        { "code": "LENGTH", "field": "lengthText", "parameters": { "min": 3, "max": 8 } },
                        { "code": "MIN", "field": "minCount", "parameters": { "value": 1 } },
                        { "code": "NOT_BLANK", "field": "notBlankTextNullable", "parameters": {} }
                    ]
                }
            """.trimIndent())

        assertThat(sampleRepo.findAllAsSequence().toList()).isEmpty()

    }


    @Test
    fun `an invalid update returns 422 and leaves the stored row unchanged`() {

        assertThat_POST("/api/validation-sample/create", createJson()).hasStatus(HttpStatus.CREATED)
        val id = sampleRepo.findAllAsSequence().single().id

        assertThat_PUT("/api/validation-sample/update", updateJson(id, "baseName" to "x", "maxCount" to 101))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""
                {
                    "status": 422,
                    "fieldErrors": {
                        "baseName": ["Base Name length must be between 2 and 20"],
                        "maxCount": ["Max Count must be at most 100"]
                    },
                    "violations": [
                        { "code": "LENGTH", "field": "baseName", "parameters": { "min": 2, "max": 20 } },
                        { "code": "MAX", "field": "maxCount", "parameters": { "value": 100 } }
                    ]
                }
            """.trimIndent())

        val stored = sampleRepo.findByPrimaryKey(id)
        assertThat(stored.baseName).isEqualTo("base name")
        assertThat(stored.maxCount).isEqualTo(100L)

    }


    @Test
    fun `a valid update succeeds`() {

        assertThat_POST("/api/validation-sample/create", createJson()).hasStatus(HttpStatus.CREATED)
        val id = sampleRepo.findAllAsSequence().single().id

        assertThat_PUT("/api/validation-sample/update", updateJson(id, "baseName" to "renamed"))
            .hasStatus(HttpStatus.OK)

        assertThat(sampleRepo.findByPrimaryKey(id).baseName).isEqualTo("renamed")

    }


    @Test
    fun `creating with a unique value that already exists returns 422 against that field and persists nothing`() {

        assertThat_POST("/api/validation-sample/create", createJson("uniqueCode" to "taken")).hasStatus(HttpStatus.CREATED)

        assertThat_POST("/api/validation-sample/create", createJson("uniqueCode" to "taken", "groupCode" to "other"))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""
                {
                    "status": 422,
                    "fieldErrors": { "uniqueCode": ["Unique Code is already in use"] },
                    "violations": [
                        { "code": "UNIQUE", "field": "uniqueCode", "parameters": {} }
                    ]
                }
            """.trimIndent())

        assertThat(sampleRepo.findAllAsSequence().toList()).hasSize(1)

    }


    @Test
    fun `updating without changing the unique value succeeds because the row excludes itself`() {

        assertThat_POST("/api/validation-sample/create", createJson("uniqueCode" to "mine")).hasStatus(HttpStatus.CREATED)
        val id = sampleRepo.findAllAsSequence().single().id

        assertThat_PUT("/api/validation-sample/update", updateJson(id, "uniqueCode" to "mine", "baseName" to "renamed"))
            .hasStatus(HttpStatus.OK)

        assertThat(sampleRepo.findByPrimaryKey(id).baseName).isEqualTo("renamed")

    }


    @Test
    fun `updating to a unique value held by a different row returns 422`() {

        assertThat_POST("/api/validation-sample/create", createJson("uniqueCode" to "first")).hasStatus(HttpStatus.CREATED)
        assertThat_POST("/api/validation-sample/create", createJson("uniqueCode" to "second", "groupCode" to "other")).hasStatus(HttpStatus.CREATED)
        val second = sampleRepo.findAllAsSequence().single { it.uniqueCode == "second" }

        assertThat_PUT("/api/validation-sample/update", updateJson(second.id, "uniqueCode" to "first", "groupCode" to "other"))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""
                {
                    "fieldErrors": { "uniqueCode": ["Unique Code is already in use"] },
                    "violations": [ { "code": "UNIQUE", "field": "uniqueCode" } ]
                }
            """.trimIndent())

        assertThat(sampleRepo.findByPrimaryKey(second.id).uniqueCode).isEqualTo("second")

    }


    @Test
    fun `creating with a tuple of values that already exists returns 422 as an object-level error`() {

        assertThat_POST("/api/validation-sample/create", createJson("groupCode" to "g", "itemCode" to "i")).hasStatus(HttpStatus.CREATED)

        assertThat_POST("/api/validation-sample/create", createJson("groupCode" to "g", "itemCode" to "i"))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""
                {
                    "status": 422,
                    "fieldErrors": {},
                    "globalErrors": ["Group Code and Item Code combination is already in use"],
                    "violations": [
                        { "code": "UNIQUE", "parameters": { "fields": ["groupCode", "itemCode"] } }
                    ]
                }
            """.trimIndent())

        assertThat(sampleRepo.findAllAsSequence().toList()).hasSize(1)

    }


    @Test
    fun `updating without changing the tuple succeeds because the row excludes itself`() {

        assertThat_POST("/api/validation-sample/create", createJson("groupCode" to "g", "itemCode" to "i")).hasStatus(HttpStatus.CREATED)
        val id = sampleRepo.findAllAsSequence().single().id

        assertThat_PUT("/api/validation-sample/update", updateJson(id, "groupCode" to "g", "itemCode" to "i", "baseName" to "renamed"))
            .hasStatus(HttpStatus.OK)

    }


    @Test
    fun `updating to a tuple held by a different row returns 422`() {

        assertThat_POST("/api/validation-sample/create", createJson("groupCode" to "g", "itemCode" to "first")).hasStatus(HttpStatus.CREATED)
        assertThat_POST("/api/validation-sample/create", createJson("groupCode" to "g", "itemCode" to "second")).hasStatus(HttpStatus.CREATED)
        val second = sampleRepo.findAllAsSequence().single { it.itemCode == "second" }

        assertThat_PUT("/api/validation-sample/update", updateJson(second.id, "groupCode" to "g", "itemCode" to "first"))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""
                {
                    "globalErrors": ["Group Code and Item Code combination is already in use"],
                    "violations": [ { "code": "UNIQUE" } ]
                }
            """.trimIndent())

        assertThat(sampleRepo.findByPrimaryKey(second.id).itemCode).isEqualTo("second")

    }


    @Test
    fun `the exists endpoint agrees with the validator for the same value`() {

        assertThat_POST("/api/validation-sample/create", createJson("uniqueCode" to "taken")).hasStatus(HttpStatus.CREATED)

        assertThat_POST("/api/validation_sample/exists_by_unique_code", asJson(mapOf("uniqueCode" to "taken")))
            .hasStatus(HttpStatus.OK)
            .bodyJson()
            .isLenientlyEqualTo("""{ "invalid": true }""")

        assertThat_POST("/api/validation_sample/exists_by_unique_code", asJson(mapOf("uniqueCode" to "free")))
            .hasStatus(HttpStatus.OK)
            .bodyJson()
            .isLenientlyEqualTo("""{ "invalid": false }""")

    }


    private fun validFields(): MutableMap<String, Any?> = mutableMapOf(
        "baseCode" to "BC",
        "baseName" to "base name",
        "email" to "a@example.com",
        "emailNullable" to null,
        "groupCode" to "g",
        "itemCode" to "i",
        "lengthText" to "abcd",
        "lengthTextNullable" to null,
        "maxCount" to 100,
        "maxCountNullable" to null,
        "minCount" to 1,
        "minCountNullable" to null,
        "notBlankText" to "x",
        "notBlankTextNullable" to "x",
        "notEmptyText" to "x",
        "notEmptyTextNullable" to "x",
        "optionalNote" to null,
        "ref" to refId,
        "requiredNote" to "note",
        "uniqueCode" to "u-${UUID.randomUUID()}",
        "website" to "https://example.com",
        "websiteNullable" to null
    )


    private fun createJson(vararg overrides: Pair<String, Any?>): String =
        asJson(validFields().apply { putAll(overrides) })


    private fun updateJson(id: UUID, vararg overrides: Pair<String, Any?>): String =
        asJson(validFields().apply { put("id", id); putAll(overrides) })


}
