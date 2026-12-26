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
 * Seam: the generated endpoints and repos against real Postgres. A city's name, ignoring case, is unique among the cities
 * of its country and region, and having no region counts as a region of its own. The Database Index combines a lowercased
 * field, the limit to its own subtype, and nulls treated as equal.
 */
class SubtypeNullsEqualIndexBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var placeRepo: SubtypeLinkPlaceRepo


    @Autowired
    private lateinit var countryRepo: SubtypeLinkCountryRepo


    @Autowired
    private lateinit var regionRepo: SubtypeLinkRegionRepo


    @Autowired
    private lateinit var cityRepo: SubtypeLinkCityRepo


    private lateinit var australia: SubtypeLinkCountryEntity


    private lateinit var canada: SubtypeLinkCountryEntity


    private lateinit var victoria: SubtypeLinkRegionEntity


    private lateinit var tasmania: SubtypeLinkRegionEntity


    @BeforeEach
    fun setUp() {

        truncateTable(SubtypeLinkCityEntityMeta.SCHEMA_AND_TABLE_NAME)

        this.australia = SubtypeLinkCountryEntity.newInstance(name = "Australia").also { countryRepo.insert(it) }
        this.canada = SubtypeLinkCountryEntity.newInstance(name = "Canada").also { countryRepo.insert(it) }
        this.victoria = SubtypeLinkRegionEntity.newInstance(country = australia.id, name = "Victoria").also { regionRepo.insert(it) }
        this.tasmania = SubtypeLinkRegionEntity.newInstance(country = australia.id, name = "Tasmania").also { regionRepo.insert(it) }

    }


    @Test
    fun `cities with the same name in two regions are accepted`() {

        createCity("Richmond", victoria.id).hasStatus(HttpStatus.CREATED)
        createCity("Richmond", tasmania.id).hasStatus(HttpStatus.CREATED)

    }


    @Test
    fun `cities with the same name, one with a region and one without, are accepted`() {

        createCity("Richmond", victoria.id).hasStatus(HttpStatus.CREATED)
        createCity("Richmond", region = null).hasStatus(HttpStatus.CREATED)

    }


    @Test
    fun `cities with the same name and no region in two countries are accepted`() {

        createCity("Richmond", region = null, country = australia.id).hasStatus(HttpStatus.CREATED)
        createCity("Richmond", region = null, country = canada.id).hasStatus(HttpStatus.CREATED)

    }


    @Test
    fun `a city without a region may have the name of a region`() {

        createCity("Victoria", region = null).hasStatus(HttpStatus.CREATED)

    }


    @Test
    fun `the database rejects the same name twice, with no region or in the same region`() {

        cityRepo.insert(city("Richmond", region = null))
        cityRepo.insert(city("Richmond", victoria.id))

        assertClash { cityRepo.insert(city("Richmond", region = null)) }
        assertClash { cityRepo.insert(city("RICHMOND", region = null)) }
        assertClash { cityRepo.insert(city("RICHMOND", victoria.id)) }

    }


    @Test
    fun `the Entity validator reports the same name twice, with no region or in the same region`() {

        cityRepo.insert(city("Richmond", region = null))
        cityRepo.insert(city("Richmond", victoria.id))

        listOf(null, victoria.id).forEach { region ->
            createCity("RICHMOND", region)
                .hasStatus(422)
                .bodyJson()
                .isLenientlyEqualTo("""{ "violations": [ { "code": "UNIQUE" } ] }""")
        }

    }


    @Test
    fun `a city without a region can be saved unchanged, but not renamed to another city without one`() {

        val richmond = city("Richmond", region = null)
        val hobart = city("Hobart", region = null)
        cityRepo.insert(richmond)
        cityRepo.insert(hobart)

        updateCity(richmond.id, "Richmond", region = null).hasStatus(HttpStatus.OK)
        updateCity(hobart.id, "richmond", region = null).hasStatus(422)
        updateCity(hobart.id, "richmond", tasmania.id).hasStatus(HttpStatus.OK)

    }


    @Test
    fun `the exists check matches a missing region only with a missing region`() {

        cityRepo.insert(city("Richmond", region = null))
        cityRepo.insert(city("Geelong", victoria.id))

        assertExists(true, "name" to "RICHMOND", "region" to null)
        assertExists(true, "name" to "RICHMOND")
        assertExists(false, "name" to "Richmond", "region" to victoria.id)
        assertExists(false, "name" to "Geelong", "region" to null)
        assertExists(true, "name" to "geelong", "region" to victoria.id)
        assertExists(false, "name" to "Victoria", "region" to null)

    }


    @Test
    fun `the finder matches a missing region only with a missing region`() {

        val withoutRegion = city("Richmond", region = null)
        val inVictoria = city("Richmond", victoria.id)
        cityRepo.insert(withoutRegion)
        cityRepo.insert(inVictoria)

        assertThat(cityRepo.findOneByCountryAndRegionAndNameIgnoreCase(australia.id, null, "richmond").id).isEqualTo(withoutRegion.id)
        assertThat(cityRepo.findOneByCountryAndRegionAndNameIgnoreCase(australia.id, victoria.id, "richmond").id).isEqualTo(inVictoria.id)
        assertThat(cityRepo.findOneOrNullByCountryAndRegionAndNameIgnoreCase(australia.id, tasmania.id, "richmond")).isNull()
        assertThat(cityRepo.findOneOrNullByCountryAndRegionAndNameIgnoreCase(australia.id, null, "Victoria")).isNull()

    }


    @Test
    fun `a second upsert without a region updates the row`() {

        val inVictoria = city("Richmond", victoria.id)
        cityRepo.insert(inVictoria)

        val inserted = cityRepo.upsertByCountryAndRegionAndNameIgnoreCase(city("Richmond", region = null))
        val updated = cityRepo.upsertByCountryAndRegionAndNameIgnoreCase(city("RICHMOND", region = null))

        assertThat(inserted.id).isNotEqualTo(inVictoria.id)
        assertThat(updated.id).isEqualTo(inserted.id)
        assertThat(cityRepo.findByPrimaryKey(inserted.id).name).isEqualTo("RICHMOND")
        assertThat(cityRepo.findByPrimaryKey(inVictoria.id).name).isEqualTo("Richmond")
        assertThat(cityRepo.findAllAsSequence().toList()).hasSize(2)

    }


    @Test
    fun `delete without a region removes only the row without one`() {

        val inVictoria = city("Victoria", victoria.id)
        cityRepo.insert(inVictoria)

        assertThat(cityRepo.deleteByCountryAndRegionAndNameIgnoreCase(australia.id, null, "Victoria")).isFalse()

        cityRepo.insert(city("Victoria", region = null))

        assertThat(cityRepo.deleteByCountryAndRegionAndNameIgnoreCase(australia.id, null, "VICTORIA")).isTrue()
        assertThat(placeRepo.findAllAsSequence().map { it.id }.toList())
            .containsExactlyInAnyOrder(australia.id, canada.id, victoria.id, tasmania.id, inVictoria.id)

    }


    private fun assertClash(insert: () -> Unit) {

        assertThatThrownBy { insert() }
            .isInstanceOf(DuplicateKeyException::class.java)
            .hasMessageContaining("subtype_link_city_country_region_name_key")

    }


    private fun city(name: String, region: UUID?) =
        SubtypeLinkCityEntity.newInstance(country = australia.id, name = name, region = region)


    private fun createCity(name: String, region: UUID?, country: UUID = australia.id) =
        assertThat_POST("/api/subtype-link-city/create", asJson(mapOf("name" to name, "country" to country, "region" to region)))


    private fun updateCity(id: UUID, name: String, region: UUID?) =
        assertThat_PUT("/api/subtype-link-city/update", asJson(mapOf("id" to id, "name" to name, "region" to region)))


    private fun assertExists(expected: Boolean, vararg fields: Pair<String, Any?>) {

        assertThat_POST(
            "/api/subtype_link_city/exists_by_country_and_region_and_name_ignore_case",
            asJson(mapOf("country" to australia.id, *fields))
        )
            .hasStatus(HttpStatus.OK)
            .bodyJson()
            .isLenientlyEqualTo("""{ "invalid": $expected }""")

    }


}
