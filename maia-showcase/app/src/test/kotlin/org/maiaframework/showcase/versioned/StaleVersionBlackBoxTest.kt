package org.maiaframework.showcase.versioned

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.http.HttpStatus
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.util.concurrent.atomic.AtomicInteger

class StaleVersionBlackBoxTest : AbstractBlackBoxTest() {


    private val reader = JsonMapper()


    @Test
    fun `update with the current version succeeds and advances the stored version`() {

        val id = createSomeVersioned()

        assertThat_PUT("/api/some-versioned/update", update(id, someString = "changed", version = 1L))
            .hasStatus(HttpStatus.OK)

        val stored = fetchForEdit(id)
        assertThat(stored["someString"].asString()).isEqualTo("changed")
        assertThat(stored["version"].asLong()).isEqualTo(2L)

    }


    @Test
    fun `update with a stale version returns 409 naming the record and the stale version and leaves the row unchanged`() {

        val id = createSomeVersioned()
        assertThat_PUT("/api/some-versioned/update", update(id, someString = "first", version = 1L))
            .hasStatus(HttpStatus.OK)

        assertThat_PUT("/api/some-versioned/update", update(id, someString = "stale", version = 1L))
            .hasStatus(HttpStatus.CONFLICT)
            .bodyJson()
            .isLenientlyEqualTo("""
                {
                    "status": 409,
                    "primaryKey": {"id": "$id"},
                    "staleVersion": 1
                }
            """.trimIndent())

        val stored = fetchForEdit(id)
        assertThat(stored["someString"].asString()).isEqualTo("first")
        assertThat(stored["version"].asLong()).isEqualTo(2L)

    }


    @Test
    fun `single field update with a stale version returns 409`() {

        val id = createSomeVersioned()
        assertThat_PUT("/api/some-versioned/update", update(id, someString = "first", version = 1L))
            .hasStatus(HttpStatus.OK)

        assertThat_PUT(
            "/api/some-versioned/inline/some-string",
            """{"id": "$id", "someString": "stale", "version": 1}"""
        )
            .hasStatus(HttpStatus.CONFLICT)

        assertThat(fetchForEdit(id)["someString"].asString()).isEqualTo("first")

    }


    @Test
    fun `single field update with the current version succeeds and advances the stored version`() {

        val id = createSomeVersioned()

        assertThat_PUT(
            "/api/some-versioned/inline/some-string",
            """{"id": "$id", "someString": "inline", "version": 1}"""
        )
            .hasStatus(HttpStatus.OK)

        val stored = fetchForEdit(id)
        assertThat(stored["someString"].asString()).isEqualTo("inline")
        assertThat(stored["version"].asLong()).isEqualTo(2L)

    }


    @Test
    fun `single field update with a stale version returns 409 naming the stale version and leaves the row unchanged`() {

        val id = createSomeVersioned()
        assertThat_PUT("/api/some-versioned/update", update(id, someString = "first", version = 1L))
            .hasStatus(HttpStatus.OK)

        assertThat_PUT(
            "/api/some-versioned/inline/some-string",
            """{"id": "$id", "someString": "stale", "version": 1}"""
        )
            .hasStatus(HttpStatus.CONFLICT)
            .bodyJson()
            .isLenientlyEqualTo("""{"status": 409, "primaryKey": {"id": "$id"}, "staleVersion": 1}""")

        val stored = fetchForEdit(id)
        assertThat(stored["someString"].asString()).isEqualTo("first")
        assertThat(stored["version"].asLong()).isEqualTo(2L)

    }


    @Test
    fun `single field update of a missing row returns 404`() {

        assertThat_PUT(
            "/api/some-versioned/inline/some-string",
            """{"id": "${java.util.UUID.randomUUID()}", "someString": "x", "version": 1}"""
        )
            .hasStatus(HttpStatus.NOT_FOUND)

    }


    @Test
    fun `structurally invalid single field update returns 422 even when the version is stale`() {

        val id = createSomeVersioned()
        assertThat_PUT("/api/some-versioned/update", update(id, someString = "first", version = 1L))
            .hasStatus(HttpStatus.OK)

        assertThat_PUT(
            "/api/some-versioned/inline/some-string",
            """{"id": "$id", "someString": "", "version": 1}"""
        )
            .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)

    }


    @Test
    fun `stale update that would also fail entity validation returns 409 not 422`() {

        val id = createSomeVersioned()
        assertThat_PUT("/api/some-versioned/update", update(id, someString = "first", version = 1L))
            .hasStatus(HttpStatus.OK)

        val takenSomeInt = fetchForEdit(createSomeVersioned())["someInt"].asInt()
        assertThat_PUT("/api/some-versioned/update", update(id, someString = "first", version = 1L, someInt = takenSomeInt))
            .hasStatus(HttpStatus.CONFLICT)

        assertThat(fetchForEdit(id)["someString"].asString()).isEqualTo("first")

    }


    @Test
    fun `stale single field update that would also fail entity validation returns 409 not 422`() {

        val id = createSomeVersioned()
        assertThat_PUT("/api/some-versioned/update", update(id, someString = "first", version = 1L))
            .hasStatus(HttpStatus.OK)

        val takenSomeInt = fetchForEdit(createSomeVersioned())["someInt"].asInt()
        assertThat_PUT(
            "/api/some-versioned/inline/some-int",
            """{"id": "$id", "someInt": $takenSomeInt, "version": 1}"""
        )
            .hasStatus(HttpStatus.CONFLICT)

    }


    @Test
    fun `structurally invalid update returns 422 even when the version is stale`() {

        val id = createSomeVersioned()
        assertThat_PUT("/api/some-versioned/update", update(id, someString = "first", version = 1L))
            .hasStatus(HttpStatus.OK)

        assertThat_PUT("/api/some-versioned/update", """{"id": "$id", "someInt": 1, "version": 1}""")
            .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)

    }


    @Test
    fun `update to a missing row returns 404`() {

        val missing = java.util.UUID.randomUUID()

        assertThat_PUT(
            "/api/some-versioned/update",
            """{"id": "$missing", "someInt": 1, "someString": "x", "version": 1}"""
        )
            .hasStatus(HttpStatus.NOT_FOUND)

    }


    private fun createSomeVersioned(): String {

        val body = """{"someInt": ${nextSomeInt.incrementAndGet()}, "someString": "original"}"""

        val result = assertThat_POST("/api/some-versioned/create", body)
            .hasStatus(HttpStatus.CREATED)
            .also { }
            .actual()

        return reader.readTree(result.response.contentAsString)["id"].asString()

    }


    private fun update(id: String, someString: String, version: Long, someInt: Int = fetchForEdit(id)["someInt"].asInt()): String {

        return """{"id": "$id", "someInt": $someInt, "someString": "$someString", "version": $version}"""

    }


    private fun fetchForEdit(id: String): JsonNode {

        val result = mockMvc.get().uri("/api/some-versioned/fetch-for-edit/$id")
            .with(user("nigel").authorities(SimpleGrantedAuthority("ROLE_ADMIN"), SimpleGrantedAuthority("WRITE")))
            .exchange()

        return reader.readTree(result.response.contentAsString)

    }


    private companion object {

        val nextSomeInt = AtomicInteger(900_000 + (System.nanoTime() % 50_000).toInt())

    }


}
