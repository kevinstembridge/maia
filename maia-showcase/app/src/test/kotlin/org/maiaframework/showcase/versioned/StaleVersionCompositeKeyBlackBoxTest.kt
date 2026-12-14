package org.maiaframework.showcase.versioned

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.composite_pk.CompositePrimaryKeyEntityPk
import org.maiaframework.showcase.composite_pk.CompositePrimaryKeyRepo
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import tools.jackson.databind.json.JsonMapper
import kotlin.random.Random

/**
 * Seam: the generated REST endpoints of a versioned, opted-in Entity with a composite primary key. Each case runs for
 * the full update and for a single-field update. The 409 problem body names the primary key as a map of key field
 * name to value, the same shape as for a single-field key.
 */
class StaleVersionCompositeKeyBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var repo: CompositePrimaryKeyRepo


    private val mapper = JsonMapper()


    /** The repo is cacheable and truncating would leave stale cache entries, so each test draws its own random key. */
    private var someInt = 0


    @BeforeEach
    fun setUp() {

        someInt = Random.nextInt(1, 1_000_000_000)

    }


    // ---- full update ----


    @Test
    fun `update with the current version succeeds and advances the stored version`() {

        create()

        assertThat_PUT(UPDATE, body("changed", version = 1))
            .hasStatus(HttpStatus.OK)

        assertThat(stored().someModifiableString).isEqualTo("changed")
        assertThat(stored().version).isEqualTo(2L)

    }


    @Test
    fun `update with a stale version returns 409 with the primary key as a map and leaves the row unchanged`() {

        createStale()

        assertThat_PUT(UPDATE, body("stale", version = 1))
            .hasStatus(HttpStatus.CONFLICT)
            .bodyJson()
            .isLenientlyEqualTo(CONFLICT_BODY)

        assertRowUnchanged()

    }


    @Test
    fun `stale update that would also fail entity validation returns 409 not 422`() {

        createStale()

        assertThat_PUT(UPDATE, body("x".repeat(101), version = 1))
            .hasStatus(HttpStatus.CONFLICT)

        assertRowUnchanged()

    }


    @Test
    fun `structurally invalid update returns 422 even when the version is stale`() {

        createStale()

        assertThat_PUT(UPDATE, body(someModifiableString = null, version = 1))
            .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)

    }


    @Test
    fun `update to a missing row returns 404`() {

        assertThat_PUT(UPDATE, body("x", version = 1))
            .hasStatus(HttpStatus.NOT_FOUND)

    }


    // ---- single-field update ----


    @Test
    fun `single field update with the current version succeeds and advances the stored version`() {

        create()

        assertThat_PUT(INLINE, body("inline", version = 1))
            .hasStatus(HttpStatus.OK)

        assertThat(stored().someModifiableString).isEqualTo("inline")
        assertThat(stored().version).isEqualTo(2L)

    }


    @Test
    fun `single field update with a stale version returns 409 with the primary key as a map and leaves the row unchanged`() {

        createStale()

        assertThat_PUT(INLINE, body("stale", version = 1))
            .hasStatus(HttpStatus.CONFLICT)
            .bodyJson()
            .isLenientlyEqualTo(CONFLICT_BODY)

        assertRowUnchanged()

    }


    @Test
    fun `stale single field update that would also fail entity validation returns 409 not 422`() {

        createStale()

        assertThat_PUT(INLINE, body("x".repeat(101), version = 1))
            .hasStatus(HttpStatus.CONFLICT)

        assertRowUnchanged()

    }


    @Test
    fun `structurally invalid single field update returns 422 even when the version is stale`() {

        createStale()

        assertThat_PUT(INLINE, body(someModifiableString = null, version = 1))
            .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)

    }


    @Test
    fun `single field update of a missing row returns 404`() {

        assertThat_PUT(INLINE, body("x", version = 1))
            .hasStatus(HttpStatus.NOT_FOUND)

    }


    // ---- helpers ----


    private val CONFLICT_BODY: String
        get() = """{"status": 409, "primaryKey": {"someString": "k", "someInt": "$someInt"}, "staleVersion": 1}"""


    private fun create() {

        assertThat_POST("/api/composite-primary-key/create", mapper.writeValueAsString(
            mapOf("someString" to "k", "someInt" to someInt, "someModifiableString" to "original")
        ))
            .hasStatus(HttpStatus.CREATED)

    }


    /** A row whose stored version is 2, so a request carrying version 1 is stale. */
    private fun createStale() {

        create()
        assertThat_PUT(UPDATE, body("first", version = 1)).hasStatus(HttpStatus.OK)

    }


    private fun assertRowUnchanged() {

        assertThat(stored().someModifiableString).isEqualTo("first")
        assertThat(stored().version).isEqualTo(2L)

    }


    /** A null [someModifiableString] is omitted, making the request structurally invalid. */
    private fun body(someModifiableString: String?, version: Long): String {

        val fields = mutableMapOf<String, Any>("someString" to "k", "someInt" to someInt, "version" to version)
        someModifiableString?.let { fields["someModifiableString"] = it }
        return mapper.writeValueAsString(fields)

    }


    private fun stored() = repo.findByPrimaryKey(CompositePrimaryKeyEntityPk(someInt, "k"))


    private companion object {

        const val UPDATE = "/api/composite-primary-key/update"

        const val INLINE = "/api/composite-primary-key/inline/some-modifiable-string"

    }


}
