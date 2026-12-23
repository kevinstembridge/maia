package org.maiaframework.showcase.unique_lookup

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import java.time.Instant
import java.util.UUID


/**
 * Seam: the generated Entity validator over the generated unique-value lookups, against real Postgres, for unique
 * Database Indexes whose lookups take the same parameter types.
 */
class UniqueLookupOverloadTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var repo: UniqueLookupOverloadSampleRepo


    @Autowired
    private lateinit var lookups: UniqueLookupOverloadSampleUniqueLookups


    private val existing = sample(code = "abc", name = "Perth")


    @BeforeEach
    fun setUp() {

        truncateTable(UniqueLookupOverloadSampleEntityMeta.SCHEMA_AND_TABLE_NAME)
        repo.insert(existing)

    }


    @Test
    fun `each field is checked against its own index`() {

        assertThat(fieldsInViolation(sample(code = "abc", name = "Albany"))).containsExactly("code")
        assertThat(fieldsInViolation(sample(code = "Perth", name = "abc"))).isEmpty()

    }


    @Test
    fun `a field with a plain and a lowercased index is reported once, ignoring case`() {

        assertThat(fieldsInViolation(sample(code = "one", name = "Perth"))).containsExactly("name")
        assertThat(fieldsInViolation(sample(code = "two", name = "PERTH"))).containsExactly("name")

    }


    @Test
    fun `a row does not clash with itself`() {

        assertThat(fieldsInViolation(existing)).isEmpty()

    }


    private fun fieldsInViolation(entity: UniqueLookupOverloadSampleEntity): List<String?> =
        UniqueLookupOverloadSampleValidator(lookups, lookups, lookups).validate(entity).violations.map { it.field }


    private fun sample(code: String, name: String) = UniqueLookupOverloadSampleEntity(
        code = code,
        createdTimestamp = Instant.now(),
        id = UUID.randomUUID(),
        name = name
    )


}
