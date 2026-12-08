package org.maiaframework.showcase.validation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus


/**
 * Seam: the generated REST endpoints of an opted-in Entity with a composite primary key. The unique-value check must
 * exclude the whole composite key of the row being updated.
 */
class ValidationCompositeBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var compositeRepo: ValidationCompositeRepo


    @BeforeEach
    fun setUp() {

        truncateTable(ValidationCompositeEntityMeta.SCHEMA_AND_TABLE_NAME)

    }


    @Test
    fun `creating with a unique value held by another row returns 422 against that field`() {

        create("a", 1, "taken")

        assertThat_POST("/api/validation-composite/create", createJson("a", 2, "taken"))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "UNIQUE", "field": "uniqueCode" } ] }""")

        assertThat(compositeRepo.findAllAsSequence().toList()).hasSize(1)

    }


    @Test
    fun `updating without changing the unique value succeeds because the whole composite key is excluded`() {

        create("a", 1, "mine")
        create("a", 2, "other")   // shares part of the key with the row under update; must not confuse the exclusion
        create("b", 1, "another") // shares the other part of the key

        assertThat_PUT("/api/validation-composite/update", updateJson("a", 1, "mine", version = 1))
            .hasStatus(HttpStatus.OK)

    }


    @Test
    fun `updating to a unique value held by a different row returns 422`() {

        create("a", 1, "first")
        create("a", 2, "second")

        assertThat_PUT("/api/validation-composite/update", updateJson("a", 2, "first", version = 1))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "UNIQUE", "field": "uniqueCode" } ] }""")

    }


    @Test
    fun `the exists endpoint agrees with the validator`() {

        create("a", 1, "taken")

        assertThat_POST("/api/validation_composite/exists_by_unique_code", asJson(mapOf("uniqueCode" to "taken")))
            .hasStatus(HttpStatus.OK)
            .bodyJson()
            .isLenientlyEqualTo("""{ "invalid": true }""")

        assertThat_POST("/api/validation_composite/exists_by_unique_code", asJson(mapOf("uniqueCode" to "free")))
            .hasStatus(HttpStatus.OK)
            .bodyJson()
            .isLenientlyEqualTo("""{ "invalid": false }""")

    }


    private fun create(keyPart: String, keyNumber: Int, uniqueCode: String) {

        assertThat_POST("/api/validation-composite/create", createJson(keyPart, keyNumber, uniqueCode)).hasStatus(HttpStatus.CREATED)

    }


    private fun createJson(keyPart: String, keyNumber: Int, uniqueCode: String) =
        asJson(mapOf("keyPart" to keyPart, "keyNumber" to keyNumber, "uniqueCode" to uniqueCode))


    private fun updateJson(keyPart: String, keyNumber: Int, uniqueCode: String, version: Long) =
        asJson(mapOf("keyPart" to keyPart, "keyNumber" to keyNumber, "uniqueCode" to uniqueCode, "version" to version))


}
