package org.maiaframework.showcase.self_reference

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import java.util.UUID


class SelfReferenceBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var sampleRepo: SelfReferenceSampleRepo


    @BeforeEach
    fun setUp() {

        truncateTable(SelfReferenceSampleEntityMeta.SCHEMA_AND_TABLE_NAME)

    }


    @Test
    fun `a record with nothing to lie within is created and read back`() {

        val rootId = create("root", within = null)

        assertThat_fetchForEdit(rootId)
            .isLenientlyEqualTo("""{ "name": "root", "within": null }""")

    }


    @Test
    fun `a record lying within another is created and read back`() {

        val rootId = create("root", within = null)
        val childId = create("child", within = rootId)

        assertThat_fetchForEdit(childId)
            .isLenientlyEqualTo("""{ "name": "child", "within": { "id": "$rootId", "displayName": "root" } }""")

    }


    @Test
    fun `creating with an unknown target returns 422 against that field and persists nothing`() {

        assertThat_POST("/api/self-reference-sample/create", json("name" to "orphan", "within" to UUID.randomUUID()))
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "FOREIGN_KEY", "field": "within" } ] }""")

        assertThat(sampleRepo.findAllAsSequence().toList()).isEmpty()

    }


    @Test
    fun `an update sets and clears the target, and refuses an unknown one`() {

        val rootId = create("root", within = null)
        val childId = create("child", within = null)

        update(childId, "child", within = rootId).hasStatus(HttpStatus.OK)
        assertThat_fetchForEdit(childId).isLenientlyEqualTo("""{ "within": { "id": "$rootId" } }""")

        update(childId, "child", within = UUID.randomUUID())
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "FOREIGN_KEY", "field": "within" } ] }""")

        update(childId, "child", within = null).hasStatus(HttpStatus.OK)
        assertThat_fetchForEdit(childId).isLenientlyEqualTo("""{ "within": null }""")

    }


    private fun create(name: String, within: UUID?): UUID {

        assertThat_POST("/api/self-reference-sample/create", json("name" to name, "within" to within))
            .hasStatus(HttpStatus.CREATED)

        return sampleRepo.findAllAsSequence().single { it.name == name }.id

    }


    private fun update(id: UUID, name: String, within: UUID?) =
        assertThat_PUT("/api/self-reference-sample/update", json("id" to id, "name" to name, "within" to within))


    private fun assertThat_fetchForEdit(id: UUID) =
        assertThat(
            mockMvc.get()
                .uri("/api/self-reference-sample/fetch-for-edit/$id")
                .with(user("nigel").authorities(SimpleGrantedAuthority("ROLE_ADMIN")))
                .exchange()
        )
            .hasStatus(HttpStatus.OK)
            .bodyJson()


    private fun json(vararg fields: Pair<String, Any?>): String = asJson(mapOf(*fields))


}
