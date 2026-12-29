package org.maiaframework.showcase.select_options

import com.hazelcast.core.HazelcastInstance
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.hazelcast.population.ControlState
import org.maiaframework.hazelcast.population.PopulationMode
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.selectable.SelectableAirportDao
import org.maiaframework.showcase.selectable.SelectableAirportEntity
import org.maiaframework.showcase.selectable.SelectableCountryDao
import org.maiaframework.showcase.selectable.SelectableCountryEntity
import org.maiaframework.showcase.selectable.SelectableCountryEntityMeta
import org.maiaframework.showcase.selectable.SelectableCountrySelectOptionsEndpoint
import org.maiaframework.showcase.selectable.SelectableCurrencyDao
import org.maiaframework.showcase.selectable.SelectableCurrencyEntity
import org.maiaframework.showcase.selectable.SelectableCurrencyEntityMeta
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryDao
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryEntity
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryEntityMeta
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionDao
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionEntity
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionSelectOptionsEndpoint
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.ApplicationContext
import org.springframework.context.event.ContextRefreshedEvent
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.MapPropertySource
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.context.support.WithAnonymousUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.util.UUID


/**
 * Black-box tests of the list of a Selectable Entity (ADR-0019): what its endpoint returns, to whom, and when the list
 * is read from the database. `SelectableCountry` has a shortcode; `SubtypeLinkCountry` has none, and is a subtype;
 * `SelectableCurrency` requires the WRITE authority and may hold at most 5 records. `SubtypeLinkRegion` is split by its
 * country (ADR-0020), and requires the WRITE authority and allows at most 5 records in each list. `SelectableAirport`
 * is split by its country too, and has a shortcode.
 *
 * Records are inserted through the DAOs, which notify no CrudListener, so only a population can add them to a list.
 * The application context starts once for the class, so a start is simulated by publishing its [ContextRefreshedEvent].
 */
class SelectOptionsIntegrationTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var applicationContext: ApplicationContext


    @Autowired
    private lateinit var hazelcastInstance: HazelcastInstance


    @Autowired
    private lateinit var jsonMapper: JsonMapper


    @Autowired
    private lateinit var airportDao: SelectableAirportDao


    @Autowired
    private lateinit var countryDao: SelectableCountryDao


    @Autowired
    private lateinit var countryEndpoint: SelectableCountrySelectOptionsEndpoint


    @Autowired
    private lateinit var currencyDao: SelectableCurrencyDao


    @Autowired
    private lateinit var subtypeCountryDao: SubtypeLinkCountryDao


    @Autowired
    private lateinit var subtypeRegionDao: SubtypeLinkRegionDao


    @Autowired
    private lateinit var regionEndpoint: SubtypeLinkRegionSelectOptionsEndpoint


    @BeforeEach
    fun resetState() {

        truncateTables()
        clearLists()

    }


    @AfterEach
    fun leaveEmptyLists() {

        clearGlobalPopulationMode()
        truncateTables()
        clearLists()
        start()

    }


    @Test
    fun `any signed-in user gets every record with its id, display name and shortcode`() {

        val france = insertCountry("France", "FRA")
        val peru = insertCountry("Peru", "PER")
        start()

        val options = fetch(COUNTRY_URL)

        assertThat(options.map { it.propertyNames().toSet() }).containsOnly(setOf("id", "displayName", "shortcode"))
        assertThat(options.map { Triple(it["id"].asString(), it["displayName"].asString(), it["shortcode"].asString()) })
            .containsExactly(
                Triple(france.id.toString(), "France", "FRA"),
                Triple(peru.id.toString(), "Peru", "PER")
            )

    }


    @Test
    fun `records are ordered by display name, with an accented initial among its base letter`() {

        listOf("Zambia", "albania", "Åland Islands", "Austria", "Afghanistan", "Belgium").forEach { insertCountry(it, "XXX") }
        start()

        assertThat(displayNames(COUNTRY_URL))
            .containsExactly("Afghanistan", "Åland Islands", "albania", "Austria", "Belgium", "Zambia")

    }


    @Test
    fun `an Entity without a shortcode has a list without one, holding only its own subtype`() {

        val country = SubtypeLinkCountryEntity.newInstance(name = "Australia").also { subtypeCountryDao.insert(it) }
        subtypeRegionDao.insert(SubtypeLinkRegionEntity.newInstance(country = country.id, name = "Tasmania"))
        start()

        val option = fetch(SUBTYPE_COUNTRY_URL).single()

        assertThat(option.propertyNames().toSet()).containsExactlyInAnyOrder("id", "displayName")
        assertThat(option["id"].asString()).isEqualTo(country.id.toString())
        assertThat(option["displayName"].asString()).isEqualTo("Australia")

    }


    @Test
    fun `an anonymous request is refused`() {

        assertThat(mockMvc.get().uri(COUNTRY_URL).exchange().response.status).isIn(401, 403)

    }


    /** Past the application's URL rules, which would refuse the request before it got here. */
    @Test
    @WithAnonymousUser
    fun `the endpoint itself refuses an anonymous caller`() {

        assertThatThrownBy { countryEndpoint.fetchAll() }.isInstanceOf(AccessDeniedException::class.java)

    }


    @Test
    fun `a user with the declared authority gets the list`() {

        insertCurrency("Euro")
        start()

        assertThat(displayNames(CURRENCY_URL, authority = "WRITE")).containsExactly("Euro")

    }


    @Test
    fun `a signed-in user without the declared authority is refused`() {

        insertCurrency("Euro")
        start()

        assertThat(get(CURRENCY_URL, authority = "SOMETHING_ELSE").status).isEqualTo(403)

    }


    @Test
    fun `a list may hold as many records as its maximum`() {

        repeat(5) { insertCurrency("Currency $it") }
        start()

        assertThat(displayNames(CURRENCY_URL, authority = "WRITE")).hasSize(5)

    }


    /** Lazy, because in eager mode the failure would come from the start instead of the request. */
    @Test
    fun `a list with more records than its maximum fails, naming the Entity and the limit`() {

        useLazyPopulation()
        repeat(6) { insertCurrency("Currency $it") }

        val response = get(CURRENCY_URL, authority = "WRITE")

        assertThat(response.status).isEqualTo(422)
        assertThat(jsonMapper.readTree(response.contentAsString)["detail"].asString())
            .contains("Selectable Entity SelectableCurrency ")
            .contains("limit of 5")
            .doesNotContain("Blotter", "Searchable DTO")

    }


    @Test
    fun `a filled list is left alone at start-up`() {

        insertCountry("France", "FRA")
        start()
        insertCountry("Peru", "PER")

        start()

        assertThat(displayNames(COUNTRY_URL)).containsExactly("France")

    }


    @Test
    fun `a list filled with another shape is rebuilt at start-up`() {

        insertCountry("France", "FRA")
        start()
        insertCountry("Peru", "PER")
        markListAsFilledWithAnotherShape()

        start()

        assertThat(displayNames(COUNTRY_URL)).containsExactly("France", "Peru")

    }


    @Test
    fun `in lazy mode the first request fills the list, and later requests and starts leave it alone`() {

        useLazyPopulation()
        insertCountry("France", "FRA")
        start()
        insertCountry("Peru", "PER")

        assertThat(displayNames(COUNTRY_URL)).containsExactly("France", "Peru")

        insertCountry("Spain", "ESP")
        start()

        assertThat(displayNames(COUNTRY_URL)).containsExactly("France", "Peru")

    }


    @Test
    fun `in lazy mode a list filled with another shape is rebuilt by the first request after start-up`() {

        useLazyPopulation()
        insertCountry("France", "FRA")
        assertThat(displayNames(COUNTRY_URL)).containsExactly("France")
        insertCountry("Peru", "PER")
        markListAsFilledWithAnotherShape()

        start()

        assertThat(displayNames(COUNTRY_URL)).containsExactly("France", "Peru")

    }


    @Test
    fun `a split list holds only the records of the given reference, ordered by display name`() {

        val finland = insertSubtypeCountry("Finland")
        val peru = insertSubtypeCountry("Peru")
        val uusimaa = insertRegion("Uusimaa", finland)
        val aland = insertRegion("Åland", finland)
        insertRegion("Cusco", peru)
        insertRegion("lapland", finland)
        start()

        val options = fetch(regionUrl(finland), authority = "WRITE")

        assertThat(options.map { it.propertyNames().toSet() }).containsOnly(setOf("id", "displayName"))
        assertThat(options.map { it["displayName"].asString() }).containsExactly("Åland", "lapland", "Uusimaa")
        assertThat(options.first()["id"].asString()).isEqualTo(aland.toString())
        assertThat(options.last()["id"].asString()).isEqualTo(uusimaa.toString())
        assertThat(regionNames(peru)).containsExactly("Cusco")

    }


    @Test
    fun `a split list holds the shortcode of each record`() {

        val france = insertCountry("France", "FRA").id
        val nice = SelectableAirportEntity.newInstance(code = "NCE", country = france, name = "Nice", note = "note").also { airportDao.insert(it) }
        start()

        val option = fetch("$AIRPORT_URL?country=$france").single()

        assertThat(option.propertyNames().toSet()).containsExactlyInAnyOrder("id", "displayName", "shortcode")
        assertThat(option["id"].asString()).isEqualTo(nice.id.toString())
        assertThat(option["displayName"].asString()).isEqualTo("Nice")
        assertThat(option["shortcode"].asString()).isEqualTo("NCE")

    }


    @Test
    fun `a split list is empty for a reference without records and for an unknown one`() {

        val finland = insertSubtypeCountry("Finland")
        val monaco = insertSubtypeCountry("Monaco")
        val uusimaa = insertRegion("Uusimaa", finland)
        start()

        assertThat(regionNames(monaco)).isEmpty()
        assertThat(regionNames(UUID.randomUUID())).isEmpty()
        assertThat(regionNames(uusimaa)).isEmpty()

    }


    @Test
    fun `a split list requires a well-formed id`() {

        assertThat(get(REGION_URL, authority = "WRITE").status).isEqualTo(400)
        assertThat(get("$REGION_URL?country=", authority = "WRITE").status).isEqualTo(400)
        assertThat(get("$REGION_URL?country=finland", authority = "WRITE").status).isEqualTo(400)

    }


    @Test
    fun `a split list is refused to an anonymous request and to a user without the declared authority`() {

        val finland = insertSubtypeCountry("Finland")
        start()

        assertThat(mockMvc.get().uri(regionUrl(finland)).exchange().response.status).isIn(401, 403)
        assertThat(get(regionUrl(finland), authority = "SOMETHING_ELSE").status).isEqualTo(403)

    }


    @Test
    @WithAnonymousUser
    fun `the endpoint of a split list itself refuses an anonymous caller`() {

        assertThatThrownBy { regionEndpoint.fetchByCountry(UUID.randomUUID()) }.isInstanceOf(AccessDeniedException::class.java)

    }


    /** The start is eager, so it would fail here if the maximum were checked when the lists are filled. */
    @Test
    fun `a split list over its maximum fails on its own, naming the Entity, the reference and the limit`() {

        val finland = insertSubtypeCountry("Finland")
        val peru = insertSubtypeCountry("Peru")
        repeat(6) { insertRegion("Region $it", finland) }
        repeat(5) { insertRegion("Region $it", peru) }
        start()

        val response = get(regionUrl(finland), authority = "WRITE")

        assertThat(response.status).isEqualTo(422)
        assertThat(jsonMapper.readTree(response.contentAsString)["detail"].asString())
            .contains("Selectable Entity SubtypeLinkRegion ")
            .contains("country $finland")
            .contains("limit of 5")
        assertThat(regionNames(peru)).hasSize(5)

    }


    @Test
    fun `filled split lists are left alone at start-up, unless they were filled with another shape`() {

        val finland = insertSubtypeCountry("Finland")
        insertRegion("Uusimaa", finland)
        start()
        insertRegion("Lapland", finland)

        start()
        assertThat(regionNames(finland)).containsExactly("Uusimaa")

        markListAsFilledWithAnotherShape("subtype_link_region")
        start()
        assertThat(regionNames(finland)).containsExactly("Lapland", "Uusimaa")

    }


    @Test
    fun `in lazy mode the first request fills every split list, and later requests leave them alone`() {

        useLazyPopulation()
        val finland = insertSubtypeCountry("Finland")
        val peru = insertSubtypeCountry("Peru")
        insertRegion("Uusimaa", finland)
        start()
        insertRegion("Lapland", finland)

        assertThat(regionNames(finland)).containsExactly("Lapland", "Uusimaa")

        insertRegion("Cusco", peru)
        assertThat(regionNames(peru)).isEmpty()

    }


    private fun insertSubtypeCountry(name: String): UUID {

        return SubtypeLinkCountryEntity.newInstance(name = name).also { subtypeCountryDao.insert(it) }.id

    }


    private fun insertRegion(name: String, country: UUID): UUID {

        return SubtypeLinkRegionEntity.newInstance(country = country, name = name).also { subtypeRegionDao.insert(it) }.id

    }


    private fun regionUrl(country: UUID) = "$REGION_URL?country=$country"


    private fun regionNames(country: UUID): List<String> = displayNames(regionUrl(country), authority = "WRITE")


    private fun insertCountry(name: String, code: String): SelectableCountryEntity {

        return SelectableCountryEntity.newInstance(code = code, name = name).also { countryDao.insert(it) }

    }


    private fun insertCurrency(name: String) {

        currencyDao.insert(SelectableCurrencyEntity.newInstance(name = name))

    }


    private fun displayNames(url: String, authority: String = "SOMETHING_ELSE"): List<String> {

        return fetch(url, authority).map { it["displayName"].asString() }

    }


    private fun fetch(url: String, authority: String = "SOMETHING_ELSE"): List<JsonNode> {

        val response = get(url, authority)

        assertThat(response.status).isEqualTo(200)

        return jsonMapper.readTree(response.getContentAsString(Charsets.UTF_8)).toList()

    }


    private fun get(url: String, authority: String): MockHttpServletResponse {

        return mockMvc.get().uri(url)
            .with(user("nigel").authorities(SimpleGrantedAuthority(authority)))
            .exchange()
            .response

    }


    /** The event the application context publishes when it has started. */
    private fun start() {

        applicationContext.publishEvent(ContextRefreshedEvent(applicationContext))

    }


    private fun truncateTables() {

        jdbcOps.update("truncate table ${SelectableCountryEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")
        jdbcOps.update("truncate table ${SelectableCurrencyEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")
        jdbcOps.update("truncate table ${SubtypeLinkCountryEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")

    }


    /** The cluster's memory of every list, which it loses when its last node stops. */
    private fun clearLists() {

        SelectOptionsTestState.clearAll(hazelcastInstance)

    }


    private fun markListAsFilledWithAnotherShape(entityName: String = "selectable_country") {

        ControlState(hazelcastInstance.getMap("${entityName}_select_options__control")).shapeStamp = "another shape"

    }


    private fun useLazyPopulation() {

        propertySources().addFirst(
            MapPropertySource(PROPERTY_SOURCE_NAME, mapOf(PopulationMode.POPULATION_MODE_PROPERTY to PopulationMode.LAZY.name))
        )

    }


    private fun clearGlobalPopulationMode() {

        propertySources().remove(PROPERTY_SOURCE_NAME)

    }


    private fun propertySources() = (applicationContext.environment as ConfigurableEnvironment).propertySources


    private companion object {

        const val AIRPORT_URL = "/api/select-options/selectable-airport"

        const val COUNTRY_URL = "/api/select-options/selectable-country"

        const val CURRENCY_URL = "/api/select-options/selectable-currency"

        const val REGION_URL = "/api/select-options/subtype-link-region"

        const val SUBTYPE_COUNTRY_URL = "/api/select-options/subtype-link-country"

        const val PROPERTY_SOURCE_NAME = "select-options-test"

    }


}
