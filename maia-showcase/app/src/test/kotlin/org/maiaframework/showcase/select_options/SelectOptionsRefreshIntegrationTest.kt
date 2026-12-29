package org.maiaframework.showcase.select_options

import com.hazelcast.core.HazelcastInstance
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.props.Props
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.selectable.SelectableAirportCreateRequestDto
import org.maiaframework.showcase.selectable.SelectableAirportCrudService
import org.maiaframework.showcase.selectable.SelectableAirportDao
import org.maiaframework.showcase.selectable.SelectableAirportEntity
import org.maiaframework.showcase.selectable.SelectableAirportSelectOptionsRepo
import org.maiaframework.showcase.selectable.SelectableAirportUpdate_codeRequestDto
import org.maiaframework.showcase.selectable.SelectableAirportUpdate_countryRequestDto
import org.maiaframework.showcase.selectable.SelectableAirportUpdate_nameRequestDto
import org.maiaframework.showcase.selectable.SelectableAirportUpdate_noteRequestDto
import org.maiaframework.showcase.selectable.SelectableCountryCreateRequestDto
import org.maiaframework.showcase.selectable.SelectableCountryCrudService
import org.maiaframework.showcase.selectable.SelectableCountryEntity
import org.maiaframework.showcase.selectable.SelectableCountryEntityMeta
import org.maiaframework.showcase.selectable.SelectableCountryUpdate_codeRequestDto
import org.maiaframework.showcase.selectable.SelectableCountryUpdate_nameRequestDto
import org.maiaframework.showcase.selectable.SelectableCurrencyCreateRequestDto
import org.maiaframework.showcase.selectable.SelectableCurrencyCrudService
import org.maiaframework.showcase.selectable.SelectableCurrencyEntityMeta
import org.maiaframework.showcase.subtype_link.SubtypeLinkCityCreateRequestDto
import org.maiaframework.showcase.subtype_link.SubtypeLinkCityCrudService
import org.maiaframework.showcase.subtype_link.SubtypeLinkCityUpdate_nameRequestDto
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryCreateRequestDto
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryCrudService
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryEntityMeta
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryUpdate_nameRequestDto
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionCreateRequestDto
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionCrudService
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionUpdate_nameRequestDto
import org.maiaframework.showcase.upsert_hierarchy.UpsertModifiableLeafCrudService
import org.maiaframework.showcase.upsert_hierarchy.UpsertModifiableLeafEntity
import org.maiaframework.showcase.upsert_hierarchy.UpsertModifiableLeafEntityUpdater
import org.maiaframework.showcase.upsert_hierarchy.UpsertModifiableSubCrudService
import org.maiaframework.showcase.upsert_hierarchy.UpsertModifiableSubEntity
import org.maiaframework.showcase.upsert_hierarchy.UpsertModifiableSubEntityMeta
import org.maiaframework.showcase.upsert_hierarchy.UpsertModifiableSubEntityUpdater
import org.mockito.AdditionalAnswers
import org.mockito.Mockito
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.ApplicationContext
import org.springframework.context.event.ContextRefreshedEvent
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.test.context.TestSecurityContextHolder
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import tools.jackson.databind.json.JsonMapper
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit


/**
 * Black-box tests of how the list of a Selectable Entity follows writes made through the generated CrudServices
 * (ADR-0019). Each test starts with every list filled, and empty. `SelectableAirport` and `SubtypeLinkRegion` are split
 * by their country (ADR-0020); that of an airport can be edited.
 */
@WithMockUser(authorities = ["WRITE"])
class SelectOptionsRefreshIntegrationTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var applicationContext: ApplicationContext


    @Autowired
    private lateinit var hazelcastInstance: HazelcastInstance


    @Autowired
    private lateinit var jsonMapper: JsonMapper


    @Autowired
    private lateinit var transactionManager: PlatformTransactionManager


    @Autowired
    private lateinit var props: Props


    @Autowired
    private lateinit var airportDao: SelectableAirportDao


    @Autowired
    private lateinit var airportCrudService: SelectableAirportCrudService


    @Autowired
    private lateinit var countryCrudService: SelectableCountryCrudService


    @Autowired
    private lateinit var currencyCrudService: SelectableCurrencyCrudService


    @Autowired
    private lateinit var subtypeCountryCrudService: SubtypeLinkCountryCrudService


    @Autowired
    private lateinit var subtypeRegionCrudService: SubtypeLinkRegionCrudService


    @Autowired
    private lateinit var subtypeCityCrudService: SubtypeLinkCityCrudService


    @Autowired
    private lateinit var parentCrudService: UpsertModifiableSubCrudService


    @Autowired
    private lateinit var childCrudService: UpsertModifiableLeafCrudService


    @BeforeEach
    fun startWithEmptyLists() {

        resetLists()

    }


    @AfterEach
    fun leaveEmptyLists() {

        resetLists()

    }


    @Test
    fun `a created record appears in the list`() {

        createCountry("Peru", "PER")
        createCountry("France", "FRA")

        assertThat(fetch(COUNTRY_URL)).containsExactly("France FRA", "Peru PER")

    }


    @Test
    fun `a changed display name or shortcode appears in the list`() {

        val country = createCountry("Swaziland", "SWZ")

        countryCrudService.updateName(SelectableCountryUpdate_nameRequestDto(id_raw = country.id, name_raw = "Eswatini"))
        assertThat(fetch(COUNTRY_URL)).containsExactly("Eswatini SWZ")

        countryCrudService.updateCode(SelectableCountryUpdate_codeRequestDto(id_raw = country.id, code_raw = "ESW"))
        assertThat(fetch(COUNTRY_URL)).containsExactly("Eswatini ESW")

    }


    @Test
    fun `a deleted record leaves the list`() {

        createCountry("France", "FRA")
        val yugoslavia = createCountry("Yugoslavia", "YUG")

        countryCrudService.delete(yugoslavia.id)

        assertThat(fetch(COUNTRY_URL)).containsExactly("France FRA")

    }


    @Test
    fun `changes that are rolled back do not alter the list`() {

        val france = createCountry("France", "FRA")
        val peru = createCountry("Peru", "PER")

        TransactionTemplate(transactionManager).executeWithoutResult { status ->
            createCountry("Spain", "ESP")
            countryCrudService.updateName(SelectableCountryUpdate_nameRequestDto(id_raw = france.id, name_raw = "Gaul"))
            countryCrudService.delete(peru.id)
            status.setRollbackOnly()
        }

        assertThat(fetch(COUNTRY_URL)).containsExactly("France FRA", "Peru PER")

    }


    @Test
    fun `the list of a subtype follows changes to its own records`() {

        val country = subtypeCountryCrudService.create(SubtypeLinkCountryCreateRequestDto(name_raw = "Ceylon"))
        assertThat(fetch(SUBTYPE_COUNTRY_URL)).containsExactly("Ceylon")

        subtypeCountryCrudService.updateName(SubtypeLinkCountryUpdate_nameRequestDto(id_raw = country.id, name_raw = "Sri Lanka"))
        assertThat(fetch(SUBTYPE_COUNTRY_URL)).containsExactly("Sri Lanka")

        subtypeCountryCrudService.delete(country.id)
        assertThat(fetch(SUBTYPE_COUNTRY_URL)).isEmpty()

    }


    @Test
    fun `changes to a sibling subtype do not add it to the list`() {

        val country = subtypeCountryCrudService.create(SubtypeLinkCountryCreateRequestDto(name_raw = "Australia"))

        val region = subtypeRegionCrudService.create(SubtypeLinkRegionCreateRequestDto(country_raw = country.id, name_raw = "Van Diemen's Land"))
        assertThat(fetch(SUBTYPE_COUNTRY_URL)).containsExactly("Australia")

        subtypeRegionCrudService.updateName(SubtypeLinkRegionUpdate_nameRequestDto(id_raw = region.id, name_raw = "Tasmania"))
        assertThat(fetch(SUBTYPE_COUNTRY_URL)).containsExactly("Australia")

    }


    /** `UpsertModifiableSub` declares no create or delete operation, but its CrudService has both functions. */
    @Test
    fun `the list of an Entity without CRUD operations follows changes made through its CrudService`() {

        val entity = parentCrudService.create(UpsertModifiableSubEntity.newInstance(code = "a", label = "Before", note = "note"))
        assertThat(fetch(PARENT_URL)).containsExactly("Before")

        parentCrudService.setFields(UpsertModifiableSubEntityUpdater.forPrimaryKey(entity.id) { label("After") })
        assertThat(fetch(PARENT_URL)).containsExactly("After")

        parentCrudService.delete(entity.id)
        assertThat(fetch(PARENT_URL)).isEmpty()

    }


    @Test
    fun `the list of an Entity with a subtype follows changes to the subtype's records`() {

        val entity = childCrudService.create(UpsertModifiableLeafEntity.newInstance(code = "b", extra = "extra", label = "Before", note = "note"))
        assertThat(fetch(PARENT_URL)).containsExactly("Before")

        childCrudService.setFields(UpsertModifiableLeafEntityUpdater.forPrimaryKey(entity.id) { label("After") })
        assertThat(fetch(PARENT_URL)).containsExactly("After")

        childCrudService.delete(entity.id)
        assertThat(fetch(PARENT_URL)).isEmpty()

    }


    /** `SelectableCurrency` may hold at most 5 records. */
    @Test
    fun `a list that grows past its maximum fails until a record is deleted`() {

        val currencies = (1..6).map { currencyCrudService.create(SelectableCurrencyCreateRequestDto(name_raw = "Currency $it")) }

        val response = get(CURRENCY_URL)
        assertThat(response.status).isEqualTo(422)
        assertThat(jsonMapper.readTree(response.contentAsString)["detail"].asString())
            .contains("Selectable Entity SelectableCurrency ")
            .contains("limit of 5")

        currencyCrudService.delete(currencies.last().id)

        assertThat(fetch(CURRENCY_URL)).hasSize(5)

    }


    @Test
    fun `a created record appears in the split list of its reference, and only there`() {

        val france = createCountry("France", "FRA").id
        val peru = createCountry("Peru", "PER").id

        createAirport("Orly", "ORY", france)
        createAirport("Cusco", "CUZ", peru)
        createAirport("Nice", "NCE", france)

        assertThat(fetchAirports(france)).containsExactly("Nice NCE", "Orly ORY")
        assertThat(fetchAirports(peru)).containsExactly("Cusco CUZ")

    }


    @Test
    fun `a changed display name or shortcode appears in the split list`() {

        val france = createCountry("France", "FRA").id
        createAirport("Nice", "NCE", france)
        val airport = createAirport("Roissy", "ROI", france)

        airportCrudService.updateName(SelectableAirportUpdate_nameRequestDto(id_raw = airport.id, name_raw = "Charles de Gaulle"))
        assertThat(fetchAirports(france)).containsExactly("Charles de Gaulle ROI", "Nice NCE")

        airportCrudService.updateCode(SelectableAirportUpdate_codeRequestDto(id_raw = airport.id, code_raw = "CDG"))
        assertThat(fetchAirports(france)).containsExactly("Charles de Gaulle CDG", "Nice NCE")

    }


    @Test
    fun `a deleted record leaves its split list, which is empty once the last one is deleted`() {

        val france = createCountry("France", "FRA").id
        val nice = createAirport("Nice", "NCE", france)
        val orly = createAirport("Orly", "ORY", france)
        assertThat(fetchAirports(france)).containsExactly("Nice NCE", "Orly ORY")

        airportCrudService.delete(orly.id)
        assertThat(fetchAirports(france)).containsExactly("Nice NCE")

        airportCrudService.delete(nice.id)
        assertThat(fetchAirports(france)).isEmpty()

    }


    @Test
    fun `a record whose splitting foreign key is edited leaves the old list and joins the new one`() {

        val france = createCountry("France", "FRA").id
        val switzerland = createCountry("Switzerland", "CHE").id
        createAirport("Nice", "NCE", france)
        createAirport("Zurich", "ZRH", switzerland)
        val geneva = createAirport("Geneva", "GVA", france)
        assertThat(fetchAirports(france)).containsExactly("Geneva GVA", "Nice NCE")

        airportCrudService.updateCountry(SelectableAirportUpdate_countryRequestDto(country_raw = switzerland, id_raw = geneva.id))

        assertThat(fetchAirports(france)).containsExactly("Nice NCE")
        assertThat(fetchAirports(switzerland)).containsExactly("Geneva GVA", "Zurich ZRH")

    }


    /** The airport inserted through the DAO notifies no listener, so it appears only if its list is read again. */
    @Test
    fun `an update that changes nothing in a split list does not refresh it`() {

        val france = createCountry("France", "FRA").id
        val nice = createAirport("Nice", "NCE", france)
        airportDao.insert(SelectableAirportEntity.newInstance(code = "ORY", country = france, name = "Orly", note = "note"))

        airportCrudService.updateNote(SelectableAirportUpdate_noteRequestDto(id_raw = nice.id, note_raw = "changed"))
        assertThat(fetchAirports(france)).containsExactly("Nice NCE")

        airportCrudService.updateCode(SelectableAirportUpdate_codeRequestDto(id_raw = nice.id, code_raw = "NIC"))
        assertThat(fetchAirports(france)).containsExactly("Nice NIC", "Orly ORY")

    }


    @Test
    fun `changes that are rolled back alter no split list`() {

        val france = createCountry("France", "FRA").id
        val peru = createCountry("Peru", "PER").id
        val nice = createAirport("Nice", "NCE", france)
        val orly = createAirport("Orly", "ORY", france)
        val cusco = createAirport("Cusco", "CUZ", peru)

        TransactionTemplate(transactionManager).executeWithoutResult { status ->
            createAirport("Lima", "LIM", peru)
            airportCrudService.updateName(SelectableAirportUpdate_nameRequestDto(id_raw = nice.id, name_raw = "Nizza"))
            airportCrudService.updateCountry(SelectableAirportUpdate_countryRequestDto(country_raw = peru, id_raw = orly.id))
            airportCrudService.delete(cusco.id)
            status.setRollbackOnly()
        }

        assertThat(fetchAirports(france)).containsExactly("Nice NCE", "Orly ORY")
        assertThat(fetchAirports(peru)).containsExactly("Cusco CUZ")

    }


    /** The population has read the database, but not yet published what it read, when the changes are made. */
    @Test
    fun `changes made while a population of the split lists runs are not lost`() {

        val france = createCountry("France", "FRA").id
        val switzerland = createCountry("Switzerland", "CHE").id
        val geneva = createAirport("Geneva", "GVA", france)
        val nice = createAirport("Nice", "NCE", france)

        val hasRead = CountDownLatch(1)
        val mayPublish = CountDownLatch(1)
        val slowDao = Mockito.mock(SelectableAirportDao::class.java, AdditionalAnswers.delegatesTo<SelectableAirportDao>(airportDao))
        Mockito.doAnswer {
            val refs = airportDao.findAllRefsByCountry()
            hasRead.countDown()
            check(mayPublish.await(30, TimeUnit.SECONDS)) { "The population was never released" }
            refs
        }.`when`(slowDao).findAllRefsByCountry()

        val executor = Executors.newSingleThreadExecutor()

        try {

            val population = executor.submit {
                SelectableAirportSelectOptionsRepo(
                    dao = slowDao,
                    hazelcastInstance = hazelcastInstance,
                    props = props,
                    transactionManager = transactionManager
                ).populate()
            }
            assertThat(hasRead.await(30, TimeUnit.SECONDS)).isTrue()

            airportCrudService.updateCountry(SelectableAirportUpdate_countryRequestDto(country_raw = switzerland, id_raw = geneva.id))
            airportCrudService.delete(nice.id)
            createAirport("Zurich", "ZRH", switzerland)

            mayPublish.countDown()
            population.get(30, TimeUnit.SECONDS)

        } finally {
            mayPublish.countDown()
            executor.shutdownNow()
        }

        assertThat(fetchAirports(france)).isEmpty()
        assertThat(fetchAirports(switzerland)).containsExactly("Geneva GVA", "Zurich ZRH")

    }


    @Test
    fun `the split lists of a subtype follow changes to its own records, and a sibling subtype is not added to them`() {

        val australia = subtypeCountryCrudService.create(SubtypeLinkCountryCreateRequestDto(name_raw = "Australia")).id
        val region = subtypeRegionCrudService.create(SubtypeLinkRegionCreateRequestDto(country_raw = australia, name_raw = "Van Diemen's Land"))
        assertThat(fetch(regionUrl(australia))).containsExactly("Van Diemen's Land")

        val city = subtypeCityCrudService.create(SubtypeLinkCityCreateRequestDto(country_raw = australia, name_raw = "Hobart Town", region = null))
        subtypeCityCrudService.updateName(SubtypeLinkCityUpdate_nameRequestDto(id_raw = city.id, name_raw = "Hobart"))
        assertThat(fetch(regionUrl(australia))).containsExactly("Van Diemen's Land")

        subtypeRegionCrudService.updateName(SubtypeLinkRegionUpdate_nameRequestDto(id_raw = region.id, name_raw = "Tasmania"))
        assertThat(fetch(regionUrl(australia))).containsExactly("Tasmania")

        subtypeRegionCrudService.delete(region.id)
        assertThat(fetch(regionUrl(australia))).isEmpty()

    }


    private fun createAirport(name: String, code: String, country: UUID): SelectableAirportEntity {

        return airportCrudService.create(SelectableAirportCreateRequestDto(code_raw = code, country_raw = country, name_raw = name, note_raw = "note"))

    }


    private fun fetchAirports(country: UUID): List<String> = fetch("/api/select-options/selectable-airport?country=$country")


    private fun regionUrl(country: UUID) = "/api/select-options/subtype-link-region?country=$country"


    private fun createCountry(name: String, code: String): SelectableCountryEntity {

        return countryCrudService.create(SelectableCountryCreateRequestDto(code_raw = code, name_raw = name))

    }


    /** Each option in the list as its display name, followed by its shortcode if it has one. */
    private fun fetch(url: String): List<String> {

        val response = get(url)

        assertThat(response.status).isEqualTo(200)

        return jsonMapper.readTree(response.getContentAsString(Charsets.UTF_8)).toList()
            .map { listOfNotNull(it["displayName"].asString(), it["shortcode"]?.asString()).joinToString(" ") }

    }


    private fun get(url: String): MockHttpServletResponse {

        val result = mockMvc.get().uri(url)
            .with(user("nigel").authorities(SimpleGrantedAuthority("WRITE")))
            .exchange()

        // MockMvc's security filter chain clears the thread's SecurityContext; restore the @WithMockUser one
        SecurityContextHolder.setContext(TestSecurityContextHolder.getContext())

        return result.response

    }


    /** Empties the tables and the cluster's memory of every list, then fills the lists as a start does. */
    private fun resetLists() {

        jdbcOps.update("truncate table ${SelectableCountryEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")
        jdbcOps.update("truncate table ${SelectableCurrencyEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")
        jdbcOps.update("truncate table ${SubtypeLinkCountryEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")
        jdbcOps.update("truncate table ${UpsertModifiableSubEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")

        SelectOptionsTestState.clearAll(hazelcastInstance)

        applicationContext.publishEvent(ContextRefreshedEvent(applicationContext))

    }


    private companion object {

        const val COUNTRY_URL = "/api/select-options/selectable-country"

        const val CURRENCY_URL = "/api/select-options/selectable-currency"

        const val PARENT_URL = "/api/select-options/upsert-modifiable-sub"

        const val SUBTYPE_COUNTRY_URL = "/api/select-options/subtype-link-country"

    }


}
