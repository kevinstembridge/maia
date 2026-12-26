package org.maiaframework.showcase.subtype_link

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DuplicateKeyException
import org.springframework.http.HttpStatus
import java.util.UUID


/**
 * Seam: the generated endpoints and repos against real Postgres. A unique Database Index limited to its own subtype keeps
 * that subtype's rows unique, and leaves its siblings alone. A country's name is unique among countries, and a region's
 * name, ignoring case, is unique among the regions of its country. Two cities of a country may have the same name.
 */
class SubtypeLimitedIndexBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var placeRepo: SubtypeLinkPlaceRepo


    @Autowired
    private lateinit var countryRepo: SubtypeLinkCountryRepo


    @Autowired
    private lateinit var regionRepo: SubtypeLinkRegionRepo


    @Autowired
    private lateinit var cityRepo: SubtypeLinkCityRepo


    private lateinit var australia: SubtypeLinkCountryEntity


    @BeforeEach
    fun setUp() {

        truncateTable(SubtypeLinkCountryEntityMeta.SCHEMA_AND_TABLE_NAME)

        this.australia = SubtypeLinkCountryEntity.newInstance(name = "Australia")
        this.countryRepo.insert(this.australia)

    }


    @Test
    fun `the database rejects a clash within the subtype`() {

        regionRepo.insert(region("Victoria"))

        assertThatThrownBy { regionRepo.insert(region("VICTORIA")) }
            .isInstanceOf(DuplicateKeyException::class.java)
            .hasMessageContaining("subtype_link_region_country_name_key")

        assertThatThrownBy { countryRepo.insert(SubtypeLinkCountryEntity.newInstance(name = "Australia")) }
            .isInstanceOf(DuplicateKeyException::class.java)
            .hasMessageContaining("subtype_link_country_name_key")

    }


    @Test
    fun `two rows of a sibling subtype may hold the same values as each other`() {

        val victoria = region("Victoria")
        val tasmania = region("Tasmania")
        regionRepo.insert(victoria)
        regionRepo.insert(tasmania)

        cityRepo.insert(city("Richmond"))
        cityRepo.insert(city("Richmond", victoria.id))
        create("city", "name" to "Richmond", "country" to australia.id, "region" to tasmania.id).hasStatus(HttpStatus.CREATED)

        assertThat(cityRepo.findAllAsSequence().toList()).hasSize(3)

    }


    @Test
    fun `a row may hold the same values as a row of a sibling subtype`() {

        cityRepo.insert(city("Victoria"))
        cityRepo.insert(city("Australia"))

        create("region", "name" to "Victoria", "country" to australia.id).hasStatus(HttpStatus.CREATED)
        create("region", "name" to "Australia", "country" to australia.id).hasStatus(HttpStatus.CREATED)
        create("country", "name" to "Victoria").hasStatus(HttpStatus.CREATED)

    }


    @Test
    fun `the Entity validator reports a clash within the subtype`() {

        regionRepo.insert(region("Victoria"))

        create("region", "name" to "vICTORIA", "country" to australia.id)
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "UNIQUE" } ] }""")

        create("country", "name" to "Australia")
            .hasStatus(422)
            .bodyJson()
            .isLenientlyEqualTo("""{ "violations": [ { "code": "UNIQUE", "field": "name" } ] }""")

        assertThat(placeRepo.findAllAsSequence().toList()).hasSize(2)

    }


    @Test
    fun `the exists checks see only rows of the subtype`() {

        cityRepo.insert(city("Victoria"))

        assertExists("subtype_link_region/exists_by_country_and_name_ignore_case", false, "country" to australia.id, "name" to "Victoria")
        assertExists("subtype_link_country/exists_by_name", false, "name" to "Victoria")

        regionRepo.insert(region("Victoria"))

        assertExists("subtype_link_region/exists_by_country_and_name_ignore_case", true, "country" to australia.id, "name" to "VICTORIA")
        assertExists("subtype_link_country/exists_by_name", false, "name" to "Victoria")
        assertExists("subtype_link_country/exists_by_name", true, "name" to "Australia")

    }


    @Test
    fun `the finder finds only a row of the subtype`() {

        cityRepo.insert(city("Victoria"))

        assertThat(regionRepo.findOneOrNullByCountryAndNameIgnoreCase(australia.id, "Victoria")).isNull()
        assertThat(countryRepo.findOneOrNullByName("Victoria")).isNull()

        val victoria = region("Victoria")
        regionRepo.insert(victoria)

        assertThat(regionRepo.findOneByCountryAndNameIgnoreCase(australia.id, "victoria").id).isEqualTo(victoria.id)
        assertThat(countryRepo.findOneByName("Australia").id).isEqualTo(australia.id)

    }


    @Test
    fun `upsert inserts beside a sibling's row, then updates its own`() {

        val city = city("Victoria")
        cityRepo.insert(city)

        val inserted = regionRepo.upsertByCountryAndNameIgnoreCase(region("Victoria"))
        val updated = regionRepo.upsertByCountryAndNameIgnoreCase(region("VICTORIA"))

        assertThat(inserted.id).isNotEqualTo(city.id)
        assertThat(updated.id).isEqualTo(inserted.id)
        assertThat(regionRepo.findByPrimaryKey(inserted.id).name).isEqualTo("VICTORIA")
        assertThat(cityRepo.findByPrimaryKey(city.id).name).isEqualTo("Victoria")

    }


    @Test
    fun `upsert works without a lowercased field`() {

        regionRepo.insert(region("New Zealand"))

        val inserted = countryRepo.upsertByName(SubtypeLinkCountryEntity.newInstance(name = "New Zealand"))
        val updated = countryRepo.upsertByName(SubtypeLinkCountryEntity.newInstance(name = "New Zealand"))

        assertThat(updated.id).isEqualTo(inserted.id)
        assertThat(placeRepo.findAllAsSequence().toList()).hasSize(3)

    }


    @Test
    fun `delete removes only the row of the subtype`() {

        val city = city("Victoria")
        cityRepo.insert(city)

        assertThat(regionRepo.deleteByCountryAndNameIgnoreCase(australia.id, "Victoria")).isFalse()
        assertThat(countryRepo.deleteByName("Victoria")).isFalse()

        regionRepo.insert(region("Victoria"))

        assertThat(regionRepo.deleteByCountryAndNameIgnoreCase(australia.id, "VICTORIA")).isTrue()
        assertThat(placeRepo.findAllAsSequence().map { it.id }.toList()).containsExactlyInAnyOrder(australia.id, city.id)

    }


    private fun region(name: String) = SubtypeLinkRegionEntity.newInstance(country = australia.id, name = name)


    private fun city(name: String, region: UUID? = null) =
        SubtypeLinkCityEntity.newInstance(country = australia.id, name = name, region = region)


    private fun create(subtype: String, vararg fields: Pair<String, Any?>) =
        assertThat_POST("/api/subtype-link-$subtype/create", asJson(mapOf(*fields)))


    private fun assertExists(path: String, expected: Boolean, vararg fields: Pair<String, Any>) {

        assertThat_POST("/api/$path", asJson(mapOf(*fields)))
            .hasStatus(HttpStatus.OK)
            .bodyJson()
            .isLenientlyEqualTo("""{ "invalid": $expected }""")

    }


}
