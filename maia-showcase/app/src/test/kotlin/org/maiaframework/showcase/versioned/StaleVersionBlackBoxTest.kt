package org.maiaframework.showcase.versioned

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.http.HttpStatus
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.util.UUID
import kotlin.random.Random

/**
 * Seam: the generated REST endpoints of a versioned, opted-in Entity. Each case runs for the full update and for a
 * single-field update.
 */
class StaleVersionBlackBoxTest : AbstractBlackBoxTest() {


    private val reader = JsonMapper()


    // ---- full update ----


    @Test
    fun `update with the current version succeeds and advances the stored version`() {

        val id = createSomeVersioned()

        assertThat_PUT(UPDATE, fullUpdate(id, someString = "changed", version = 1L))
            .hasStatus(HttpStatus.OK)

        val stored = fetchForEdit(id)
        assertThat(stored["someString"].asString()).isEqualTo("changed")
        assertThat(stored["version"].asLong()).isEqualTo(2L)

    }


    @Test
    fun `update with a stale version returns 409 naming the record and the stale version and leaves the row unchanged`() {

        val id = createStaleSomeVersioned()

        assertThat_PUT(UPDATE, fullUpdate(id, someString = "stale", version = 1L))
            .hasStatus(HttpStatus.CONFLICT)
            .bodyJson()
            .isLenientlyEqualTo("""{"status": 409, "primaryKey": {"id": "$id"}, "staleVersion": 1}""")

        assertRowUnchanged(id)

    }


    @Test
    fun `stale update that would also fail entity validation returns 409 not 422`() {

        val id = createStaleSomeVersioned()
        val takenSomeInt = fetchForEdit(createSomeVersioned())["someInt"].asInt()

        assertThat_PUT(UPDATE, fullUpdate(id, someString = "stale", version = 1L, someInt = takenSomeInt))
            .hasStatus(HttpStatus.CONFLICT)

        assertRowUnchanged(id)

    }


    @Test
    fun `structurally invalid update returns 422 even when the version is stale`() {

        val id = createStaleSomeVersioned()

        assertThat_PUT(UPDATE, json("id" to id, "someInt" to 1, "version" to 1))
            .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)

    }


    @Test
    fun `update to a missing row returns 404`() {

        assertThat_PUT(UPDATE, json("id" to UUID.randomUUID(), "someInt" to 1, "someString" to "x", "version" to 1))
            .hasStatus(HttpStatus.NOT_FOUND)

    }


    // ---- single-field update ----


    @Test
    fun `single field update with the current version succeeds and advances the stored version`() {

        val id = createSomeVersioned()

        assertThat_PUT(INLINE_SOME_STRING, singleFieldUpdate(id, "someString", "inline", version = 1))
            .hasStatus(HttpStatus.OK)

        val stored = fetchForEdit(id)
        assertThat(stored["someString"].asString()).isEqualTo("inline")
        assertThat(stored["version"].asLong()).isEqualTo(2L)

    }


    @Test
    fun `single field update with a stale version returns 409 naming the record and the stale version and leaves the row unchanged`() {

        val id = createStaleSomeVersioned()

        assertThat_PUT(INLINE_SOME_STRING, singleFieldUpdate(id, "someString", "stale", version = 1))
            .hasStatus(HttpStatus.CONFLICT)
            .bodyJson()
            .isLenientlyEqualTo("""{"status": 409, "primaryKey": {"id": "$id"}, "staleVersion": 1}""")

        assertRowUnchanged(id)

    }


    @Test
    fun `stale single field update that would also fail entity validation returns 409 not 422`() {

        val id = createStaleSomeVersioned()
        val takenSomeInt = fetchForEdit(createSomeVersioned())["someInt"].asInt()

        assertThat_PUT("/api/some-versioned/inline/some-int", singleFieldUpdate(id, "someInt", takenSomeInt, version = 1))
            .hasStatus(HttpStatus.CONFLICT)

        assertRowUnchanged(id)

    }


    @Test
    fun `structurally invalid single field update returns 422 even when the version is stale`() {

        val id = createStaleSomeVersioned()

        assertThat_PUT(INLINE_SOME_STRING, singleFieldUpdate(id, "someString", "", version = 1))
            .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)

    }


    @Test
    fun `single field update of a missing row returns 404`() {

        assertThat_PUT(INLINE_SOME_STRING, singleFieldUpdate(UUID.randomUUID(), "someString", "x", version = 1))
            .hasStatus(HttpStatus.NOT_FOUND)

    }


    // ---- helpers ----


    /** A row whose stored version is 2, so a request carrying version 1 is stale. */
    private fun createStaleSomeVersioned(): String {

        val id = createSomeVersioned()
        assertThat_PUT(UPDATE, fullUpdate(id, someString = "first", version = 1L))
            .hasStatus(HttpStatus.OK)

        return id

    }


    private fun assertRowUnchanged(id: String) {

        val stored = fetchForEdit(id)
        assertThat(stored["someString"].asString()).isEqualTo("first")
        assertThat(stored["version"].asLong()).isEqualTo(2L)

    }


    private fun createSomeVersioned(): String {

        val body = json("someInt" to uniqueSomeInt(), "someString" to "original")

        val result = assertThat_POST("/api/some-versioned/create", body)
            .hasStatus(HttpStatus.CREATED)
            .actual()

        return reader.readTree(result.response.contentAsString)["id"].asString()

    }


    private fun fullUpdate(id: String, someString: String, version: Long, someInt: Int = fetchForEdit(id)["someInt"].asInt()): String =
        json("id" to id, "someInt" to someInt, "someString" to someString, "version" to version)


    private fun singleFieldUpdate(id: Any, field: String, value: Any, version: Long): String =
        json("id" to id, field to value, "version" to version)


    private fun json(vararg fields: Pair<String, Any>): String = reader.writeValueAsString(mapOf(*fields))


    private fun fetchForEdit(id: String): JsonNode {

        val result = mockMvc.get().uri("/api/some-versioned/fetch-for-edit/$id")
            .with(user("nigel").authorities(SimpleGrantedAuthority("ROLE_ADMIN"), SimpleGrantedAuthority("WRITE")))
            .exchange()

        return reader.readTree(result.response.contentAsString)

    }


    /** someInt is unique and the table is not truncated between tests, so each row draws a random value. */
    private fun uniqueSomeInt(): Int = Random.nextInt(1, 1_000_000_000)


    private companion object {

        const val UPDATE = "/api/some-versioned/update"

        const val INLINE_SOME_STRING = "/api/some-versioned/inline/some-string"

    }


}
