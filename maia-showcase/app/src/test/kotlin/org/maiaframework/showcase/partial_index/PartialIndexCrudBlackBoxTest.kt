package org.maiaframework.showcase.partial_index

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import java.util.UUID


/**
 * Seam: the generated REST endpoints of an Entity with partial unique Database Indexes, against real Postgres. The
 * Entity validator and the exists endpoints report a clash only inside the Database Index condition.
 */
class PartialIndexCrudBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var repo: PartialIndexBoundaryRepo


    private lateinit var parent: PartialIndexBoundaryEntity


    @BeforeEach
    fun setUp() {

        truncateTable(PartialIndexBoundaryEntityMeta.SCHEMA_AND_TABLE_NAME)

        this.parent = PartialIndexBoundaryEntity.newInstance(name = "parent", shortcode = "p", type = PartialIndexType.POSTAL_CODE, within = null)
        this.repo.insert(this.parent)

    }


    @Test
    fun `creating a clashing row inside the condition returns a UNIQUE violation`() {

        create(name = "Perth", shortcode = "one")

        assertThat_POST("/api/partial-index-boundary/create", createJson(name = "pERTH", shortcode = "two"))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "UNIQUE" } ] }""")

    }


    @Test
    fun `creating a row outside the condition with the same values succeeds`() {

        repo.insert(PartialIndexBoundaryEntity.newInstance(name = "Perth", shortcode = "one", type = PartialIndexType.REGION, within = parent.id))

        create(name = "Perth", shortcode = "two")

        assertThat(repo.findAllAsSequence().toList()).hasSize(3)

    }


    @Test
    fun `the single-field partial index reports a second country but not a second city`() {

        create(name = "first", type = PartialIndexType.COUNTRY, shortcode = "one")
        create(name = "Perth", shortcode = "one")
        create(name = "Albany", shortcode = "two")

        assertThat_POST("/api/partial-index-boundary/create", createJson(name = "second", type = PartialIndexType.COUNTRY, shortcode = "two"))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "UNIQUE", "field": "type" } ] }""")

    }


    @Test
    fun `a row can be updated without clashing with itself`() {

        val id = create(name = "Perth", shortcode = "one")

        assertThat_PUT("/api/partial-index-boundary/update", updateJson(id, name = "PERTH", shortcode = "one"))
            .hasStatus(HttpStatus.OK)

    }


    @Test
    fun `the exists endpoints report no clash outside the condition`() {

        create(name = "Perth", shortcode = "one")
        repo.insert(PartialIndexBoundaryEntity.newInstance(name = "Perth", shortcode = "two", type = PartialIndexType.REGION, within = parent.id))

        assertExists("exists_by_within_and_type_and_name_ignore_case", typedName("PERTH", PartialIndexType.CITY), true)
        assertExists("exists_by_within_and_type_and_name_ignore_case", typedName("Perth", PartialIndexType.REGION), false)
        create(name = "land", type = PartialIndexType.COUNTRY, shortcode = "c")
        assertExists("exists_by_type", mapOf("type" to "COUNTRY"), true)
        assertExists("exists_by_type", mapOf("type" to "CITY"), false)

    }


    private fun typedName(name: String, type: PartialIndexType) =
        mapOf("within" to parent.id.toString(), "type" to type.name, "name" to name)


    private fun assertExists(function: String, request: Map<String, String>, expected: Boolean) {

        assertThat_POST("/api/partial_index_boundary/$function", asJson(request))
            .hasStatus(HttpStatus.OK)
            .bodyJson()
            .isLenientlyEqualTo("""{ "invalid": $expected }""")

    }


    private fun create(name: String, type: PartialIndexType = PartialIndexType.CITY, shortcode: String): UUID {

        assertThat_POST("/api/partial-index-boundary/create", createJson(name, type, shortcode))
            .hasStatus(HttpStatus.CREATED)

        return repo.findOneByTypeAndShortcode(type, shortcode).id

    }


    private fun createJson(name: String, type: PartialIndexType = PartialIndexType.CITY, shortcode: String) =
        asJson(mapOf("name" to name, "type" to type.name, "shortcode" to shortcode, "within" to parent.id.toString()))


    private fun updateJson(id: UUID, name: String, shortcode: String) =
        asJson(mapOf("id" to id.toString(), "name" to name, "type" to "CITY", "shortcode" to shortcode, "within" to parent.id.toString()))


}
