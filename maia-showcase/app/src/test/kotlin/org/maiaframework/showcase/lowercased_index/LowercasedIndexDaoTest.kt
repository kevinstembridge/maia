package org.maiaframework.showcase.lowercased_index

import org.assertj.core.api.Assertions.assertThatNoException
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DuplicateKeyException
import java.time.Instant
import java.util.UUID


/**
 * Seam: the generated DAOs against real Postgres. A unique Database Index with a lowercased field rejects rows whose
 * values differ only in letter case.
 */
class LowercasedIndexDaoTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var sampleDao: LowercasedIndexSampleDao


    @Autowired
    private lateinit var subDao: LowercasedIndexSubDao


    @BeforeEach
    fun setUp() {

        truncateTable(LowercasedIndexSampleEntityMeta.SCHEMA_AND_TABLE_NAME)
        truncateTable(LowercasedIndexSubEntityMeta.SCHEMA_AND_TABLE_NAME)

    }


    @Test
    fun `a name differing only in case is rejected within the same category`() {

        insertSample(category = "city", name = "Perth", code = "one")

        assertThatThrownBy { insertSample(category = "city", name = "PERTH", code = "two") }
            .isInstanceOf(DuplicateKeyException::class.java)
            .hasMessageContaining("lowercased_index_sample_category_name_key")

    }


    @Test
    fun `the same name in another category is accepted, and the field that is not lowercased stays case-sensitive`() {

        insertSample(category = "city", name = "Perth", code = "one")

        assertThatNoException().isThrownBy {
            insertSample(category = "suburb", name = "perth", code = "two")
            insertSample(category = "City", name = "Perth", code = "three")
        }

    }


    @Test
    fun `an index over only a lowercased field rejects a value differing only in case`() {

        insertSample(category = "city", name = "Perth", code = "AbC")

        assertThatThrownBy { insertSample(category = "suburb", name = "Subiaco", code = "aBc") }
            .isInstanceOf(DuplicateKeyException::class.java)
            .hasMessageContaining("lowercased_index_sample_code_key")

    }


    @Test
    fun `a lowercased index in a subclass hierarchy rejects a value differing only in case`() {

        subDao.insert(LowercasedIndexSubEntity(Instant.now(), UUID.randomUUID(), "Perth"))

        assertThatThrownBy { subDao.insert(LowercasedIndexSubEntity(Instant.now(), UUID.randomUUID(), "perth")) }
            .isInstanceOf(DuplicateKeyException::class.java)
            .hasMessageContaining("lowercased_index_sub_name_key")

    }


    private fun insertSample(category: String, name: String, code: String) {

        sampleDao.insert(
            LowercasedIndexSampleEntity(
                category = category,
                code = code,
                createdTimestamp = Instant.now(),
                id = UUID.randomUUID(),
                name = name,
                version = 1L
            )
        )

    }


}
