package org.maiaframework.showcase.subtype_link

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.assertj.MvcTestResultAssert
import java.util.UUID


/**
 * Seam: the generated endpoints and repos against real Postgres. Sibling subtypes share a foreign key to another
 * subtype of their own hierarchy, and one of them also has an optional foreign key to a sibling.
 */
class SubtypeLinkBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var placeRepo: SubtypeLinkPlaceRepo


    @Autowired
    private lateinit var countryRepo: SubtypeLinkCountryRepo


    @Autowired
    private lateinit var regionRepo: SubtypeLinkRegionRepo


    @Autowired
    private lateinit var cityRepo: SubtypeLinkCityRepo


    @Autowired
    private lateinit var landmarkCrudService: SubtypeLinkLandmarkCrudService


    @BeforeEach
    fun setUp() {

        truncateTable(SubtypeLinkCountryEntityMeta.SCHEMA_AND_TABLE_NAME)

    }


    @Test
    fun `each subtype is created and read back with its links`() {

        val countryId = createCountry("Australia")
        val regionId = createRegion("Western Australia", countryId)
        val cityId = createCity("Perth", countryId, regionId)

        assertThat(countryRepo.findByPrimaryKey(countryId).name).isEqualTo("Australia")

        val region = regionRepo.findByPrimaryKey(regionId)
        assertThat(region.name).isEqualTo("Western Australia")
        assertThat(region.country).isEqualTo(countryId)

        val city = cityRepo.findByPrimaryKey(cityId)
        assertThat(city.name).isEqualTo("Perth")
        assertThat(city.country).isEqualTo(countryId)
        assertThat(city.region).isEqualTo(regionId)

    }


    @Test
    fun `each row is read back through the parent as its own subtype, with its links`() {

        val countryId = createCountry("Australia")
        val regionId = createRegion("Western Australia", countryId)
        val cityId = createCity("Perth", countryId, regionId)

        assertThat(placeRepo.findByPrimaryKey(countryId)).isInstanceOf(SubtypeLinkCountryEntity::class.java)

        val region = placeRepo.findByPrimaryKey(regionId) as SubtypeLinkRegionEntity
        assertThat(region.country).isEqualTo(countryId)

        val city = placeRepo.findByPrimaryKey(cityId) as SubtypeLinkCityEntity
        assertThat(city.country).isEqualTo(countryId)
        assertThat(city.region).isEqualTo(regionId)

    }


    @Test
    fun `the optional link may be left out`() {

        val countryId = createCountry("Singapore")
        val cityId = createCity("Jurong", countryId, region = null)

        assertThat(cityRepo.findByPrimaryKey(cityId).region).isNull()
        assertThat((placeRepo.findByPrimaryKey(cityId) as SubtypeLinkCityEntity).region).isNull()

    }


    @Test
    fun `each subtype is updated, and keeps its shared link`() {

        val countryId = createCountry("Australia")
        val regionId = createRegion("Western Australia", countryId)
        val cityId = createCity("Perth", countryId, region = null)

        update("country", "id" to countryId, "name" to "Commonwealth of Australia").hasStatus(HttpStatus.OK)
        update("region", "id" to regionId, "name" to "WA").hasStatus(HttpStatus.OK)
        update("city", "id" to cityId, "name" to "Fremantle", "region" to regionId).hasStatus(HttpStatus.OK)

        assertThat(countryRepo.findByPrimaryKey(countryId).name).isEqualTo("Commonwealth of Australia")

        val region = regionRepo.findByPrimaryKey(regionId)
        assertThat(region.name).isEqualTo("WA")
        assertThat(region.country).isEqualTo(countryId)

        val city = cityRepo.findByPrimaryKey(cityId)
        assertThat(city.name).isEqualTo("Fremantle")
        assertThat(city.country).isEqualTo(countryId)
        assertThat(city.region).isEqualTo(regionId)

        update("city", "id" to cityId, "name" to "Fremantle", "region" to null).hasStatus(HttpStatus.OK)
        assertThat(cityRepo.findByPrimaryKey(cityId).region).isNull()

    }


    @Test
    fun `a subtype is found by its link, without its siblings that share the link`() {

        val australiaId = createCountry("Australia")
        val canadaId = createCountry("Canada")
        val westernAustraliaId = createRegion("Western Australia", australiaId)
        createRegion("Ontario", canadaId)
        val perthId = createCity("Perth", australiaId, westernAustraliaId)
        val canberraId = createCity("Canberra", australiaId, region = null)
        createCity("Ottawa", canadaId, region = null)

        val regionFilters = SubtypeLinkRegionEntityFilters()
        val cityFilters = SubtypeLinkCityEntityFilters()

        assertThat(regionRepo.findAllBy(regionFilters.country eq australiaId).map { it.id })
            .containsExactly(westernAustraliaId)
        assertThat(cityRepo.findAllBy(cityFilters.country eq australiaId).map { it.id })
            .containsExactlyInAnyOrder(perthId, canberraId)
        assertThat(cityRepo.findAllBy(cityFilters.region eq westernAustraliaId).map { it.id })
            .containsExactly(perthId)

    }


    @Test
    fun `a subtype's repo lists and finds only its own rows`() {

        val countryId = createCountry("Australia")
        val regionId = createRegion("Western Australia", countryId)
        val cityId = createCity("Perth", countryId, regionId)

        assertThat(countryRepo.findAllAsSequence().map { it.id }.toList()).containsExactly(countryId)
        assertThat(cityRepo.findAllAsSequence().map { it.id }.toList()).containsExactly(cityId)
        assertThat(regionRepo.findByPrimaryKeyOrNull(cityId)).isNull()

    }


    @Test
    fun `the exists check for a shared link answers for its own subtype only`() {

        val countryId = createCountry("Australia")
        createRegion("Western Australia", countryId)

        assertThat(regionRepo.existsByCountry(countryId)).isTrue()
        assertThat(cityRepo.existsByCountry(countryId)).isFalse()

    }


    @Test
    fun `fetching for edit names the linked record, not the record itself`() {

        val countryId = createCountry("Australia")
        val regionId = createRegion("Western Australia", countryId)
        val cityId = createCity("Perth", countryId, regionId)

        assertThat_fetchForEdit("city", cityId)
            .isLenientlyEqualTo(
                """{ "name": "Perth", "country": { "id": "$countryId", "displayName": "Australia" }, "region": { "id": "$regionId", "displayName": "Western Australia" } }"""
            )

    }


    @Test
    fun `a region, whose only link is to its own table, is fetched for edit`() {

        val countryId = createCountry("Australia")
        val regionId = createRegion("Western Australia", countryId)

        assertThat_fetchForEdit("region", regionId).isLenientlyEqualTo(
            """{ "name": "Western Australia", "country": { "id": "$countryId", "displayName": "Australia" } }"""
        )

    }


    @Test
    fun `a city without the optional link is fetched for edit`() {

        val countryId = createCountry("Singapore")
        val cityId = createCity("Jurong", countryId, region = null)

        assertThat_fetchForEdit("city", cityId).isLenientlyEqualTo("""{ "name": "Jurong", "region": null }""")

    }


    @Test
    fun `a link to a row that does not exist is a Violation against that link, and persists nothing`() {

        val countryId = createCountry("Australia")
        val missingId = UUID.randomUUID()

        create("region", "name" to "Nowhere", "country" to missingId)
            .hasForeignKeyViolationsAgainst("country")
        create("city", "name" to "Nowhere", "country" to missingId, "region" to null)
            .hasForeignKeyViolationsAgainst("country")
        create("city", "name" to "Nowhere", "country" to countryId, "region" to missingId)
            .hasForeignKeyViolationsAgainst("region")

        assertThat(placeRepo.findAllAsSequence().map { it.id }.toList()).containsExactly(countryId)

    }


    @Test
    fun `a link to a row of another subtype is a Violation against that link`() {

        val countryId = createCountry("Australia")
        val cityId = createCity("Perth", countryId, region = null)

        create("region", "name" to "Nowhere", "country" to cityId)
            .hasForeignKeyViolationsAgainst("country")
        create("city", "name" to "Nowhere", "country" to countryId, "region" to cityId)
            .hasForeignKeyViolationsAgainst("region")

    }


    @Test
    fun `the endpoints of a subtype treat the id of another subtype as missing`() {

        val countryId = createCountry("Australia")
        val regionId = createRegion("Western Australia", countryId)

        update("country", "id" to regionId, "name" to "Changed").hasStatus(HttpStatus.NOT_FOUND)
        delete("city", regionId)

        assertThat(regionRepo.findByPrimaryKey(regionId).name).isEqualTo("Western Australia")

    }


    @Test
    fun `an update to a link that does not exist is a Violation against that link`() {

        val countryId = createCountry("Australia")
        val cityId = createCity("Perth", countryId, region = null)

        update("city", "id" to cityId, "name" to "Perth", "region" to UUID.randomUUID())
            .hasForeignKeyViolationsAgainst("region")

        assertThat(cityRepo.findByPrimaryKey(cityId).region).isNull()

    }


    @Test
    fun `a city whose region is in another country is refused, and persists nothing`() {

        val australiaId = createCountry("Australia")
        val canadaId = createCountry("Canada")
        val ontarioId = createRegion("Ontario", canadaId)

        create("city", "name" to "Perth", "country" to australiaId, "region" to ontarioId)
            .hasRegionInAnotherCountryViolation()

        assertThat(cityRepo.findAllAsSequence().toList()).isEmpty()

    }


    @Test
    fun `moving a city to a region in another country is refused, and saves nothing`() {

        val australiaId = createCountry("Australia")
        val canadaId = createCountry("Canada")
        val westernAustraliaId = createRegion("Western Australia", australiaId)
        val ontarioId = createRegion("Ontario", canadaId)
        val cityId = createCity("Perth", australiaId, westernAustraliaId)

        update("city", "id" to cityId, "name" to "Changed", "region" to ontarioId)
            .hasRegionInAnotherCountryViolation()

        val city = cityRepo.findByPrimaryKey(cityId)
        assertThat(city.name).isEqualTo("Perth")
        assertThat(city.region).isEqualTo(westernAustraliaId)

    }


    @Test
    fun `a country that is missing or of another subtype is not also reported as disagreeing with the region`() {

        val countryId = createCountry("Australia")
        val regionId = createRegion("Western Australia", countryId)

        listOf(UUID.randomUUID(), regionId).forEach { country ->
            create("city", "name" to "Nowhere", "country" to country, "region" to regionId)
                .hasForeignKeyViolationsAgainst("country")
        }

    }


    @Test
    fun `a region that is a city of another country is reported only as a broken link`() {

        val australiaId = createCountry("Australia")
        val canadaId = createCountry("Canada")
        val ottawaId = createCity("Ottawa", canadaId, region = null)

        create("city", "name" to "Nowhere", "country" to australiaId, "region" to ottawaId)
            .hasForeignKeyViolationsAgainst("region")

    }


    @Test
    fun `a rule on inherited links is checked against the stored records, and does not apply without a country`() {

        val australiaId = createCountry("Australia")
        val canadaId = createCountry("Canada")
        val ontarioId = createRegion("Ontario", canadaId)

        assertThatThrownBy {
            landmarkCrudService.create(SubtypeLinkLandmarkEntity.newInstance(country = australiaId, name = "CN Tower", region = ontarioId))
        }.hasMessageContaining("Region must have the same Country")

        val landmark = landmarkCrudService.create(SubtypeLinkLandmarkEntity.newInstance(country = null, name = "CN Tower", region = ontarioId))

        val stored = placeRepo.findByPrimaryKey(landmark.id) as SubtypeLinkLandmarkEntity
        assertThat(stored.country).isNull()
        assertThat(stored.region).isEqualTo(ontarioId)

    }


    @Test
    fun `deleting a record that another subtype links to is refused until nothing links to it`() {

        val countryId = createCountry("Australia")
        val regionId = createRegion("Western Australia", countryId)
        val cityId = createCity("Perth", countryId, regionId)

        delete("region", regionId).hasStatus(HttpStatus.CONFLICT)
        delete("city", cityId).hasStatus(HttpStatus.OK)
        delete("country", countryId).hasStatus(HttpStatus.CONFLICT)
        delete("region", regionId).hasStatus(HttpStatus.OK)
        delete("country", countryId).hasStatus(HttpStatus.OK)

        assertThat(placeRepo.findAllAsSequence().toList()).isEmpty()

    }


    private fun createCountry(name: String): UUID {

        create("country", "name" to name).hasStatus(HttpStatus.CREATED)
        return idOf(name)

    }


    private fun createRegion(name: String, country: UUID): UUID {

        create("region", "name" to name, "country" to country).hasStatus(HttpStatus.CREATED)
        return idOf(name)

    }


    private fun createCity(name: String, country: UUID, region: UUID?): UUID {

        create("city", "name" to name, "country" to country, "region" to region).hasStatus(HttpStatus.CREATED)
        return idOf(name)

    }


    /** Through the parent, which reads each row as its own subtype. */
    private fun idOf(name: String): UUID =
        placeRepo.findAllAsSequence().single { it.name == name }.id


    private fun create(subtype: String, vararg fields: Pair<String, Any?>) =
        assertThat_POST("/api/subtype-link-$subtype/create", asJson(mapOf(*fields)))


    private fun update(subtype: String, vararg fields: Pair<String, Any?>) =
        assertThat_PUT("/api/subtype-link-$subtype/update", asJson(mapOf(*fields)))


    private fun assertThat_fetchForEdit(subtype: String, id: UUID) =
        assertThat(
            mockMvc.get()
                .uri("/api/subtype-link-$subtype/fetch-for-edit/$id")
                .with(user("nigel").authorities(SimpleGrantedAuthority("WRITE")))
                .exchange()
        )
            .hasStatus(HttpStatus.OK)
            .bodyJson()


    private fun delete(subtype: String, id: UUID): MvcTestResultAssert {

        // Not csrf(): it swaps the token repository, which breaks the requests that follow.
        val csrfCookie = `fetch CSRF cookie`()

        return assertThat(
            mockMvc.delete()
                .uri("/api/subtype-link-$subtype/$id")
                .header("X-XSRF-TOKEN", csrfCookie.value)
                .cookie(csrfCookie)
                .with(user("nigel").authorities(SimpleGrantedAuthority("WRITE")))
                .exchange()
        )

    }


    private fun MvcTestResultAssert.hasRegionInAnotherCountryViolation() {

        hasStatus(422)
            .bodyJson()
            .extractingPath("$.violations").asList()
            .containsExactly(
                mapOf(
                    "code" to "SAME_REFERENCE",
                    "field" to "region",
                    "parameters" to mapOf("sharedField" to "country"),
                    "message" to "Region must have the same Country"
                )
            )

    }


    private fun MvcTestResultAssert.hasForeignKeyViolationsAgainst(field: String) {

        hasStatus(422)
            .bodyJson()
            .extractingPath("$.violations[*]['code','field']").asList()
            .containsExactly(mapOf("code" to "FOREIGN_KEY", "field" to field))

    }


}
