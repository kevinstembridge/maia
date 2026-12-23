package org.maiaframework.showcase.partial_index

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DuplicateKeyException
import java.util.UUID


/**
 * Seam: the generated DAOs and repos against real Postgres. The finder, upsert and delete of a partial unique Database
 * Database Index work only inside its condition, and the database rejects clashes only there.
 */
class PartialIndexLookupDaoTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var boundaryRepo: PartialIndexBoundaryRepo


    @Autowired
    private lateinit var boundaryDao: PartialIndexBoundaryDao


    @Autowired
    private lateinit var sampleRepo: PartialIndexSampleRepo


    private lateinit var country: PartialIndexBoundaryEntity


    @BeforeEach
    fun setUp() {

        truncateTable(PartialIndexBoundaryEntityMeta.SCHEMA_AND_TABLE_NAME)
        truncateTable(PartialIndexSampleEntityMeta.SCHEMA_AND_TABLE_NAME)

        this.country = boundary(within = null, type = PartialIndexType.COUNTRY, name = "Australia")
        this.boundaryRepo.insert(this.country)

    }


    @Test
    fun `the database rejects a clash inside the condition only`() {

        boundaryRepo.insert(boundary(name = "Perth"))

        assertThatThrownBy { boundaryRepo.insert(boundary(name = "PERTH")) }.isInstanceOf(DuplicateKeyException::class.java)

        sampleRepo.insert(sample("a", PartialIndexType.CITY))
        assertThatThrownBy { sampleRepo.insert(sample("a", PartialIndexType.CITY)) }.isInstanceOf(DuplicateKeyException::class.java)

        sampleRepo.insert(sample("a", PartialIndexType.REGION))
        sampleRepo.insert(sample("a", PartialIndexType.REGION))
        sampleRepo.insert(sample("a", null))
        sampleRepo.insert(sample("a", null))

    }


    @Test
    fun `a null indexed field clashes with nothing`() {

        boundaryRepo.insert(boundary(within = null, name = "Perth"))
        boundaryRepo.insert(boundary(within = null, name = "Perth"))

        assertThat(boundaryRepo.findAllAsSequence().toList()).hasSize(3)

    }


    @Test
    fun `the finder finds the row inside the condition, ignoring case`() {

        val perth = boundary(name = "Perth")
        boundaryRepo.insert(perth)

        assertThat(boundaryRepo.findOneByWithinAndTypeAndNameIgnoreCase(country.id, PartialIndexType.CITY, "pERTH").id)
            .isEqualTo(perth.id)

    }


    @Test
    fun `the finder, upsert and delete refuse a value outside the condition`() {

        val outside = boundary(type = PartialIndexType.REGION, name = "Perth")

        assertOutsideCondition { boundaryRepo.findOneOrNullByWithinAndTypeAndNameIgnoreCase(country.id, PartialIndexType.REGION, "Perth") }
        assertOutsideCondition { boundaryRepo.upsertByWithinAndTypeAndNameIgnoreCase(outside) }
        assertOutsideCondition { boundaryRepo.deleteByWithinAndTypeAndNameIgnoreCase(country.id, PartialIndexType.REGION, "Perth") }

        assertOutsideCondition { sampleRepo.findOneByKeyAndType("a", PartialIndexType.REGION) }
        assertOutsideCondition { sampleRepo.upsertByKeyAndType(sample("a", null)) }
        assertOutsideCondition { sampleRepo.deleteByKeyAndType("a", PartialIndexType.REGION) }

        assertThat(boundaryRepo.findAllAsSequence().toList()).hasSize(1)

    }


    @Test
    fun `upsert updates the existing row inside the condition`() {

        val perth = boundary(name = "Perth", shortcode = "PER")
        boundaryRepo.insert(perth)

        val upserted = boundaryRepo.upsertByWithinAndTypeAndNameIgnoreCase(boundary(name = "PERTH", shortcode = "PTH"))

        assertThat(upserted.id).isEqualTo(perth.id)
        assertThat(upserted.name).isEqualTo("PERTH")
        assertThat(upserted.shortcode).isEqualTo("PTH")
        assertThat(boundaryRepo.findAllAsSequence().toList()).hasSize(2)

    }


    @Test
    fun `upsert of an unmodifiable entity returns the existing row inside the condition`() {

        val first = sample("a", PartialIndexType.CITY)

        assertThat(sampleRepo.upsertByKeyAndType(first)).isEqualTo(first.id)
        assertThat(sampleRepo.upsertByKeyAndType(sample("a", PartialIndexType.CITY))).isEqualTo(first.id)

    }


    @Test
    fun `delete removes only the row inside the condition`() {

        boundaryRepo.insert(boundary(name = "Perth"))
        boundaryRepo.insert(boundary(type = PartialIndexType.REGION, name = "Perth", shortcode = "other"))

        assertThat(boundaryDao.deleteByWithinAndTypeAndNameIgnoreCase(country.id, PartialIndexType.CITY, "perth")).isTrue()
        assertThat(boundaryRepo.findAllAsSequence().toList()).hasSize(2)

    }


    private fun assertOutsideCondition(lookup: () -> Unit) {

        assertThatThrownBy { lookup() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("type must be one of")

    }


    private fun boundary(
        within: UUID? = country.id,
        type: PartialIndexType = PartialIndexType.CITY,
        name: String,
        shortcode: String = UUID.randomUUID().toString().take(10)
    ) = PartialIndexBoundaryEntity.newInstance(name = name, shortcode = shortcode, type = type, within = within)


    private fun sample(key: String, type: PartialIndexType?) = PartialIndexSampleEntity.newInstance(key = key, type = type)


}
