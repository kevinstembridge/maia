package org.maiaframework.showcase.versioned

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.composite_pk.CompositePrimaryKeyEntityPk
import org.maiaframework.showcase.composite_pk.CompositePrimaryKeyRepo
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import java.util.concurrent.atomic.AtomicInteger

/**
 * Seam: the generated REST endpoints of a versioned, opted-in Entity with a composite primary key. A Stale version is
 * refused with 409 on the full update and on the single-field update, and nothing is written.
 */
class StaleVersionCompositeKeyBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var repo: CompositePrimaryKeyRepo


    /** The repo is cacheable and truncating would leave stale cache entries, so each test gets its own key. */
    private var someInt = 0


    @BeforeEach
    fun setUp() {

        someInt = nextSomeInt.incrementAndGet()

    }


    @Test
    fun `update with the current version succeeds and advances the stored version`() {

        create()

        assertThat_PUT("/api/composite-primary-key/update", update("changed", version = 1))
            .hasStatus(HttpStatus.OK)

        assertThat(stored().someModifiableString).isEqualTo("changed")
        assertThat(stored().version).isEqualTo(2L)

    }


    @Test
    fun `update with a stale version returns 409 and leaves the row unchanged`() {

        create()
        assertThat_PUT("/api/composite-primary-key/update", update("first", version = 1)).hasStatus(HttpStatus.OK)

        assertThat_PUT("/api/composite-primary-key/update", update("stale", version = 1))
            .hasStatus(HttpStatus.CONFLICT)
            .bodyJson()
            .isLenientlyEqualTo("""{"status": 409, "staleVersion": 1}""")

        assertThat(stored().someModifiableString).isEqualTo("first")
        assertThat(stored().version).isEqualTo(2L)

    }


    @Test
    fun `single field update with a stale version returns 409 and leaves the row unchanged`() {

        create()
        assertThat_PUT("/api/composite-primary-key/update", update("first", version = 1)).hasStatus(HttpStatus.OK)

        assertThat_PUT("/api/composite-primary-key/inline/some-modifiable-string", update("stale", version = 1))
            .hasStatus(HttpStatus.CONFLICT)

        assertThat(stored().someModifiableString).isEqualTo("first")
        assertThat(stored().version).isEqualTo(2L)

    }


    @Test
    fun `single field update with the current version succeeds`() {

        create()

        assertThat_PUT("/api/composite-primary-key/inline/some-modifiable-string", update("inline", version = 1))
            .hasStatus(HttpStatus.OK)

        assertThat(stored().someModifiableString).isEqualTo("inline")
        assertThat(stored().version).isEqualTo(2L)

    }


    private fun create() {

        assertThat_POST("/api/composite-primary-key/create", """{"someString": "k", "someInt": $someInt, "someModifiableString": "original"}""")
            .hasStatus(HttpStatus.CREATED)

    }


    private fun update(someModifiableString: String, version: Long) =
        """{"someString": "k", "someInt": $someInt, "someModifiableString": "$someModifiableString", "version": $version}"""


    private fun stored() = repo.findByPrimaryKey(CompositePrimaryKeyEntityPk(someInt, "k"))


    private companion object {

        val nextSomeInt = AtomicInteger(700_000 + (System.nanoTime() % 50_000).toInt())

    }


}
