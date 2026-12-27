package org.maiaframework.showcase.select_options

import com.hazelcast.collection.ISet
import com.hazelcast.core.HazelcastInstance
import com.hazelcast.map.IMap
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.hazelcast.population.ControlState
import org.maiaframework.hazelcast.population.PopulationMode
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.selectable.SelectableCountryDao
import org.maiaframework.showcase.selectable.SelectableCountryEntity
import org.maiaframework.showcase.selectable.SelectableCountryEntityMeta
import org.maiaframework.showcase.selectable.SelectableCountrySelectOptionsEndpoint
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryDao
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryEntity
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryEntityMeta
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionDao
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionEntity
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.ApplicationContext
import org.springframework.context.event.ContextRefreshedEvent
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.MapPropertySource
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.context.support.WithAnonymousUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper


/**
 * Black-box tests of the list of a Selectable Entity (ADR-0019): what its endpoint returns, to whom, and when the list
 * is read from the database. `SelectableCountry` has a shortcode; `SubtypeLinkCountry` has none, and is a subtype.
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
    private lateinit var countryDao: SelectableCountryDao


    @Autowired
    private lateinit var countryEndpoint: SelectableCountrySelectOptionsEndpoint


    @Autowired
    private lateinit var subtypeCountryDao: SubtypeLinkCountryDao


    @Autowired
    private lateinit var subtypeRegionDao: SubtypeLinkRegionDao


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


    private fun insertCountry(name: String, code: String): SelectableCountryEntity {

        return SelectableCountryEntity.newInstance(code = code, name = name).also { countryDao.insert(it) }

    }


    private fun displayNames(url: String): List<String> = fetch(url).map { it["displayName"].asString() }


    private fun fetch(url: String): List<JsonNode> {

        val result = mockMvc.get().uri(url)
            .with(user("nigel").authorities(SimpleGrantedAuthority("SOMETHING_ELSE")))
            .exchange()

        assertThat(result.response.status).isEqualTo(200)

        return jsonMapper.readTree(result.response.getContentAsString(Charsets.UTF_8)).toList()

    }


    /** The event the application context publishes when it has started. */
    private fun start() {

        applicationContext.publishEvent(ContextRefreshedEvent(applicationContext))

    }


    private fun truncateTables() {

        jdbcOps.update("truncate table ${SelectableCountryEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")
        jdbcOps.update("truncate table ${SubtypeLinkCountryEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")

    }


    /** The cluster's memory of every list, which it loses when its last node stops. */
    private fun clearLists() {

        hazelcastInstance.distributedObjects
            .filter { it.name.contains("_select_options") }
            .forEach { obj ->
                when (obj) {
                    is IMap<*, *> -> obj.clear()
                    is ISet<*> -> obj.clear()
                }
            }

    }


    private fun markListAsFilledWithAnotherShape() {

        ControlState(hazelcastInstance.getMap("selectable_country_select_options__control")).shapeStamp = "another shape"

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

        const val COUNTRY_URL = "/api/select-options/selectable-country"

        const val SUBTYPE_COUNTRY_URL = "/api/select-options/subtype-link-country"

        const val PROPERTY_SOURCE_NAME = "select-options-test"

    }


}
