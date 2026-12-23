package org.maiaframework.showcase.lowercased_index

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.jdbc.EntityNotFoundException
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import java.time.Instant
import java.util.UUID


/**
 * Seam: the generated DAOs and repos against real Postgres. The finder, upsert and delete of a unique Database Index
 * with a lowercased field judge sameness as the database does.
 */
class LowercasedIndexLookupDaoTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var sampleDao: LowercasedIndexSampleDao


    @Autowired
    private lateinit var editableDao: LowercasedIndexEditableDao


    @Autowired
    private lateinit var sampleRepo: LowercasedIndexSampleRepo


    @Autowired
    private lateinit var editableRepo: LowercasedIndexEditableRepo


    @Autowired
    private lateinit var subDao: LowercasedIndexSubDao


    @BeforeEach
    fun setUp() {

        truncateTable(LowercasedIndexSampleEntityMeta.SCHEMA_AND_TABLE_NAME)
        truncateTable(LowercasedIndexEditableEntityMeta.SCHEMA_AND_TABLE_NAME)
        truncateTable(LowercasedIndexSubEntityMeta.SCHEMA_AND_TABLE_NAME)

    }


    @Test
    fun `the finder matches regardless of case, only on the lowercased field`() {

        val perth = sample(category = "city", name = "Perth", code = "AbC")
        sampleRepo.insert(perth)

        assertThat(sampleRepo.findOneByCategoryAndNameIgnoreCase("city", "pERTH").id).isEqualTo(perth.id)
        assertThat(sampleRepo.findOneOrNullByCodeIgnoreCase("aBc")?.id).isEqualTo(perth.id)
        assertThat(sampleRepo.findOneOrNullByCategoryAndNameIgnoreCase("City", "Perth")).isNull()
        assertThatThrownBy { sampleRepo.findOneByCategoryAndNameIgnoreCase("city", "Albany") }
            .isInstanceOf(EntityNotFoundException::class.java)

    }


    @Test
    fun `delete removes the row the finder would return`() {

        sampleRepo.insert(sample(category = "city", name = "Perth", code = "one"))
        sampleRepo.insert(sample(category = "suburb", name = "Perth", code = "two"))

        assertThat(sampleRepo.deleteByCategoryAndNameIgnoreCase("city", "PERTH")).isTrue()
        assertThat(sampleRepo.findOneOrNullByCodeIgnoreCase("one")).isNull()
        assertThat(sampleRepo.findOneOrNullByCodeIgnoreCase("two")).isNotNull()
        assertThat(sampleRepo.deleteByCategoryAndNameIgnoreCase("city", "Perth")).isFalse()
        assertThat(sampleRepo.deleteByCodeIgnoreCase("TWO")).isTrue()
        assertThat(sampleDao.count()).isZero()

    }


    @Test
    fun `upsert of an unmodifiable Entity returns the existing row when the value differs only in case`() {

        val original = sample(category = "city", name = "Perth", code = "one")

        assertThat(sampleRepo.upsertByCategoryAndNameIgnoreCase(original)).isEqualTo(original.id)
        assertThat(sampleRepo.upsertByCategoryAndNameIgnoreCase(sample(category = "city", name = "PERTH", code = "two")))
            .isEqualTo(original.id)
        assertThat(sampleDao.count()).isEqualTo(1)
        assertThat(sampleRepo.findByPrimaryKey(original.id).name).isEqualTo("Perth")

    }


    @Test
    fun `upsert updates the existing row, replacing the casing of modifiable fields only`() {

        val original = editable(key = "Perth", label = "first")
        editableRepo.upsertByKeyIgnoreCase(original)

        val upserted = editableRepo.upsertByKeyIgnoreCase(editable(key = "PERTH", label = "Second"))

        assertThat(upserted.id).isEqualTo(original.id)
        assertThat(upserted.key).isEqualTo("Perth")
        assertThat(upserted.label).isEqualTo("Second")
        assertThat(upserted.version).isEqualTo(2)
        assertThat(editableDao.count()).isEqualTo(1)

    }


    @Test
    fun `a null indexed field matches nothing`() {

        val first = editable(key = "one", alias = null)
        editableRepo.upsertByAliasIgnoreCase(first)
        editableRepo.upsertByAliasIgnoreCase(editable(key = "two", alias = null))

        assertThat(editableDao.count()).isEqualTo(2)
        assertThat(editableRepo.findOneOrNullByAliasIgnoreCase("null")).isNull()
        assertThat(editableRepo.deleteByAliasIgnoreCase("")).isFalse()
        assertThat(editableDao.count()).isEqualTo(2)

    }


    @Test
    fun `in a subclass hierarchy the finder and delete ignore case`() {

        val perth = LowercasedIndexSubEntity(Instant.now(), UUID.randomUUID(), "Perth")
        subDao.insert(perth)

        assertThat(subDao.findOneByNameIgnoreCase("PERTH").id).isEqualTo(perth.id)
        assertThat(subDao.deleteByNameIgnoreCase("perth")).isTrue()
        assertThat(subDao.findOneOrNullByNameIgnoreCase("Perth")).isNull()

    }


    @Test
    fun `in a subclass hierarchy upsert inserts a new row, then returns it for a value differing only in case`() {

        val perth = LowercasedIndexSubEntity(Instant.now(), UUID.randomUUID(), "Perth")

        assertThat(subDao.upsertByNameIgnoreCase(perth)).isEqualTo(perth.id)
        assertThat(subDao.upsertByNameIgnoreCase(LowercasedIndexSubEntity(Instant.now(), UUID.randomUUID(), "PERTH")))
            .isEqualTo(perth.id)
        assertThat(subDao.findOneByNameIgnoreCase("perth").name).isEqualTo("Perth")

    }


    private fun sample(category: String, name: String, code: String) = LowercasedIndexSampleEntity(
        category = category,
        code = code,
        createdTimestamp = Instant.now(),
        id = UUID.randomUUID(),
        name = name,
        version = 1L
    )


    private fun editable(key: String, label: String = "label", alias: String? = null) = LowercasedIndexEditableEntity(
        alias = alias,
        createdTimestamp = Instant.now(),
        id = UUID.randomUUID(),
        key = key,
        label = label,
        version = 1L
    )


}
