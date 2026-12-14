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


    private fun createSomeVersioned(): String {

        val body = """{"someInt": ${nextSomeInt.incrementAndGet()}, "someString": "original"}"""

        val result = assertThat_POST("/api/some-versioned/create", body)
            .hasStatus(HttpStatus.CREATED)
            .also { }
            .actual()

        return reader.readTree(result.response.contentAsString)["id"].asString()

    }


    private fun update(id: String, someString: String, version: Long): String {

        val someInt = fetchForEdit(id)["someInt"].asInt()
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
