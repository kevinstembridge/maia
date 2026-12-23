package org.maiaframework.showcase.lowercased_index

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus


/**
 * Seam: the generated REST endpoints of an Entity with lowercased unique Database Indexes, against real Postgres. The
 * Entity validator and the exists endpoints judge a clash as the database does.
 */
class LowercasedIndexCrudBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var crudRepo: LowercasedIndexCrudRepo


    @BeforeEach
    fun setUp() {

        truncateTable(LowercasedIndexCrudEntityMeta.SCHEMA_AND_TABLE_NAME)

    }


    @Test
    fun `creating with a value that differs only in case returns a UNIQUE violation`() {

        create(name = "Perth", code = "one")

        assertThat_POST("/api/lowercased-index-crud/create", createJson(name = "pERTH", code = "two"))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "UNIQUE", "field": "name" } ] }""")

        assertThat(crudRepo.findAllAsSequence().toList()).hasSize(1)

    }


    @Test
    fun `a clash on a multi-field index ignores case only on the lowercased field`() {

        create(name = "first", category = "city", code = "AbC")

        assertThat_POST("/api/lowercased-index-crud/create", createJson(name = "second", category = "city", code = "aBc"))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "UNIQUE" } ] }""")

        create(name = "third", category = "City", code = "abc")

    }


    @Test
    fun `a row can be saved unchanged, or with only its casing changed, without clashing with itself`() {

        val id = create(name = "Perth", code = "one")

        assertThat_PUT("/api/lowercased-index-crud/update", updateJson(id, name = "Perth", code = "one", version = 1))
            .hasStatus(HttpStatus.OK)

        assertThat_PUT("/api/lowercased-index-crud/update", updateJson(id, name = "PERTH", code = "ONE", version = 2))
            .hasStatus(HttpStatus.OK)

    }


    @Test
    fun `updating to a value another row holds in a different case returns a UNIQUE violation`() {

        create(name = "Perth", code = "one")
        val id = create(name = "Albany", code = "two")

        assertThat_PUT("/api/lowercased-index-crud/update", updateJson(id, name = "perth", code = "two", version = 1))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "UNIQUE", "field": "name" } ] }""")

    }


    @Test
    fun `a null indexed field never clashes`() {

        create(name = "first", category = null, code = "one")
        create(name = "second", category = null, code = "ONE")

        assertThat(crudRepo.findAllAsSequence().toList()).hasSize(2)

    }


    @Test
    fun `the exists endpoints ignore case on lowercased fields`() {

        create(name = "Perth", category = "city", code = "AbC")

        assertExists("exists_by_name_ignore_case", mapOf("name" to "PERTH"), true)
        assertExists("exists_by_name_ignore_case", mapOf("name" to "Albany"), false)
        assertExists("exists_by_category_and_code_ignore_case", mapOf("category" to "city", "code" to "abc"), true)
        assertExists("exists_by_category_and_code_ignore_case", mapOf("category" to "CITY", "code" to "AbC"), false)

    }


    private fun assertExists(function: String, request: Map<String, String>, expected: Boolean) {

        assertThat_POST("/api/lowercased_index_crud/$function", asJson(request))
            .hasStatus(HttpStatus.OK)
            .bodyJson()
            .isLenientlyEqualTo("""{ "invalid": $expected }""")

    }


    private fun create(name: String, category: String? = "city", code: String): String {

        assertThat_POST("/api/lowercased-index-crud/create", createJson(name, category, code))
            .hasStatus(HttpStatus.CREATED)

        return crudRepo.findOneByNameIgnoreCase(name).id.toString()

    }


    private fun createJson(name: String, category: String? = "city", code: String) =
        asJson(mapOf("name" to name, "category" to category, "code" to code))


    private fun updateJson(id: String, name: String, category: String? = "city", code: String, version: Long) =
        asJson(mapOf("id" to id, "name" to name, "category" to category, "code" to code, "version" to version))


}
