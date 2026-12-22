package org.maiaframework.showcase.self_reference

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.tuple
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.assertj.MvcTestResultAssert
import java.util.UUID


class SelfReferenceBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var sampleRepo: SelfReferenceSampleRepo


    @Autowired
    private lateinit var historyDao: SelfReferenceSampleHistoryDao


    @BeforeEach
    fun setUp() {

        truncateTable(SelfReferenceSampleEntityMeta.SCHEMA_AND_TABLE_NAME)
        truncateTable(SelfReferenceSampleHistoryEntityMeta.SCHEMA_AND_TABLE_NAME)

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


    @Test
    fun `deleting a record that another lies within is refused, and the other can be deleted`() {

        val rootId = create("root", within = null)
        val childId = create("child", within = rootId)

        assertThat_isReferenced(rootId, true)
        assertThat_delete(rootId)
            .hasStatus(HttpStatus.CONFLICT)
            .bodyJson()
            .isLenientlyEqualTo("""{ "detail": "Foreign key reference exists to entity SelfReferenceSample" }""")

        assertThat_isReferenced(childId, false)
        assertThat_delete(childId).hasStatus(HttpStatus.OK)

        assertThat(sampleRepo.findAllAsSequence().map { it.id }.toList()).containsExactly(rootId)

    }


    @Test
    fun `a record lying within itself counts as referenced until the field is cleared`() {

        val id = create("loop", within = null)
        update(id, "loop", within = id).hasStatus(HttpStatus.OK)

        assertThat_isReferenced(id, true)
        assertThat_delete(id).hasStatus(HttpStatus.CONFLICT)

        update(id, "loop", within = null).hasStatus(HttpStatus.OK)

        assertThat_isReferenced(id, false)
        assertThat_delete(id).hasStatus(HttpStatus.OK)

    }


    @Test
    fun `every Self-reference counts in the delete check`() {

        val oldId = create("old", within = null)
        val newId = create("new", within = null)
        update(newId, "new", within = null, replaces = oldId).hasStatus(HttpStatus.OK)

        assertThat_isReferenced(oldId, true)
        assertThat_delete(oldId).hasStatus(HttpStatus.CONFLICT)

        assertThat_delete(newId).hasStatus(HttpStatus.OK)
        assertThat_delete(oldId).hasStatus(HttpStatus.OK)

    }


    @Test
    fun `history records the version of each target at the time of the change`() {

        val rootId = create("root", within = null)
        update(rootId, "root renamed", within = null).hasStatus(HttpStatus.OK)
        val childId = create("child", within = rootId)
        update(childId, "child", within = rootId, replaces = rootId).hasStatus(HttpStatus.OK)

        assertThat(historyOf(childId))
            .extracting({ it.version }, { it.withinVersion }, { it.replacesVersion })
            .containsExactly(
                tuple(1L, 2L, null),
                tuple(2L, 2L, 2L)
            )

    }


    @Test
    fun `history of a record lying within itself points at its own version, including after it is deleted`() {

        val id = create("loop", within = null)
        update(id, "loop", within = id).hasStatus(HttpStatus.OK)

        // The delete check refuses this over HTTP, but the database allows it.
        sampleRepo.deleteByPrimaryKey(id)

        assertThat(historyOf(id))
            .extracting({ it.version }, { it.withinVersion })
            .containsExactly(
                tuple(1L, null),
                tuple(2L, 2L),
                tuple(3L, 3L)
            )

    }


    private fun historyOf(id: UUID) =
        historyDao.findAllAsSequence().filter { it.id == id }.sortedBy { it.version }.toList()


    private fun create(name: String, within: UUID?): UUID {

        assertThat_POST("/api/self-reference-sample/create", json("name" to name, "within" to within))
            .hasStatus(HttpStatus.CREATED)

        return sampleRepo.findAllAsSequence().single { it.name == name }.id

    }


    private fun update(id: UUID, name: String, within: UUID?, replaces: UUID? = null) =
        assertThat_PUT(
            "/api/self-reference-sample/update",
            json(
                "id" to id,
                "name" to name,
                "within" to within,
                "replaces" to replaces,
                "version" to sampleRepo.findByPrimaryKey(id).version
            )
        )


    private fun assertThat_delete(id: UUID): MvcTestResultAssert {

        // Not csrf(): it swaps the token repository, which breaks the requests that follow.
        val csrfCookie = `fetch CSRF cookie`()

        return assertThat(
            mockMvc.delete()
                .uri("/api/self-reference-sample/$id")
                .header("X-XSRF-TOKEN", csrfCookie.value)
                .cookie(csrfCookie)
                .with(user("nigel").authorities(SimpleGrantedAuthority("WRITE")))
                .exchange()
        )

    }


    private fun assertThat_isReferenced(id: UUID, expected: Boolean) {

        assertThat(
            mockMvc.get()
                .uri("/api/self-reference-sample/check_foreign_references/$id")
                .with(user("nigel").authorities(SimpleGrantedAuthority("WRITE")))
                .exchange()
        )
            .hasStatus(HttpStatus.OK)
            .bodyJson()
            .isLenientlyEqualTo("""{ "exists": $expected }""")

    }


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
