package org.maiaframework.showcase.entity_ref

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.jdbc.EntityNotFoundException
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.selectable.SelectableCountryDao
import org.maiaframework.showcase.selectable.SelectableCountryEntity
import org.maiaframework.showcase.selectable.SelectableCountryRepo
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryDao
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryEntity
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryRepo
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionDao
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionEntity
import org.springframework.beans.factory.annotation.Autowired
import java.util.UUID


/**
 * Black-box tests of `entityRefFor(id)` on the generated Entity repos. `SelectableCountry` has a shortcode;
 * `SubtypeLinkCountry` has none, and is a subtype; `CachedCountry` is cacheable.
 *
 * Each test inserts its own records, under names no other test uses, so nothing has to be truncated.
 */
class EntityRefForTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var countryDao: SelectableCountryDao


    @Autowired
    private lateinit var countryRepo: SelectableCountryRepo


    @Autowired
    private lateinit var subtypeCountryDao: SubtypeLinkCountryDao


    @Autowired
    private lateinit var subtypeCountryRepo: SubtypeLinkCountryRepo


    @Autowired
    private lateinit var subtypeRegionDao: SubtypeLinkRegionDao


    @Autowired
    private lateinit var cachedCountryDao: CachedCountryDao


    @Autowired
    private lateinit var cachedCountryRepo: CachedCountryRepo


    @Test
    fun `the ref of a record has its id, display name and shortcode`() {

        val country = SelectableCountryEntity.newInstance(code = "NOR", name = uniqueName("Norway"))
        countryDao.insert(country)

        val entityRef = countryRepo.entityRefFor(country.id)

        assertThat(entityRef.id).isEqualTo(country.id)
        assertThat(entityRef.displayName).isEqualTo(country.name)
        assertThat(entityRef.shortcode).isEqualTo("NOR")

    }


    @Test
    fun `the ref of an Entity without a shortcode has its id and display name`() {

        val country = SubtypeLinkCountryEntity.newInstance(name = uniqueName("Chile"))
        subtypeCountryDao.insert(country)

        val entityRef = subtypeCountryRepo.entityRefFor(country.id)

        assertThat(entityRef.id).isEqualTo(country.id)
        assertThat(entityRef.displayName).isEqualTo(country.name)

    }


    @Test
    fun `a missing id throws EntityNotFoundException`() {

        assertThatThrownBy { countryRepo.entityRefFor(UUID.randomUUID()) }.isInstanceOf(EntityNotFoundException::class.java)

    }


    @Test
    fun `a subtype does not return the record of a sibling`() {

        val country = SubtypeLinkCountryEntity.newInstance(name = uniqueName("Kenya"))
        subtypeCountryDao.insert(country)
        val region = SubtypeLinkRegionEntity.newInstance(country = country.id, name = uniqueName("Nyanza"))
        subtypeRegionDao.insert(region)

        assertThatThrownBy { subtypeCountryRepo.entityRefFor(region.id) }.isInstanceOf(EntityNotFoundException::class.java)

    }


    @Test
    fun `the ref of a cacheable Entity has its id, display name and shortcode, and is read through the cache`() {

        val country = CachedCountryEntity.newInstance(code = "GHA", name = uniqueName("Ghana"))
        cachedCountryDao.insert(country)

        val entityRef = cachedCountryRepo.entityRefFor(country.id)

        assertThat(entityRef.id).isEqualTo(country.id)
        assertThat(entityRef.displayName).isEqualTo(country.name)
        assertThat(entityRef.shortcode).isEqualTo("GHA")

        // Deleted past the repo, so only the cache still has it.
        cachedCountryDao.deleteByPrimaryKey(country.id)

        assertThat(cachedCountryRepo.entityRefFor(country.id)).isEqualTo(entityRef)

    }


    private fun uniqueName(name: String): String = "$name ${UUID.randomUUID()}"


}
