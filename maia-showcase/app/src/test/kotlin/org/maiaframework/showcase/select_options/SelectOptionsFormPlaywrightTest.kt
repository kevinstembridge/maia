package org.maiaframework.showcase.select_options

import com.hazelcast.core.HazelcastInstance
import com.microsoft.playwright.Route
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractPlaywrightTest
import org.maiaframework.showcase.selectable.CountryTripDao
import org.maiaframework.showcase.selectable.CountryTripEntity
import org.maiaframework.showcase.selectable.CountryTripEntityMeta
import org.maiaframework.showcase.selectable.SelectableCountryDao
import org.maiaframework.showcase.selectable.SelectableCountryEntity
import org.maiaframework.showcase.selectable.SelectableCountryEntityMeta
import org.maiaframework.showcase.selectable.TripType
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.ApplicationContext
import org.springframework.context.event.ContextRefreshedEvent


/** Picking a record of a Selectable Entity (ADR-0019) in the generated create and edit forms of an Entity that refers to it. */
class SelectOptionsFormPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var applicationContext: ApplicationContext


    @Autowired
    private lateinit var hazelcastInstance: HazelcastInstance


    @Autowired
    private lateinit var countryDao: SelectableCountryDao


    @Autowired
    private lateinit var tripDao: CountryTripDao


    private lateinit var alandIslands: SelectableCountryEntity


    private lateinit var france: SelectableCountryEntity


    private lateinit var peru: SelectableCountryEntity


    @BeforeAll
    fun setUp() {

        initAdminUserFixture()
        fixtures.resetDatabaseState()

        truncateCountries()
        peru = insertCountry("Peru", "PER")
        alandIslands = insertCountry("Åland Islands", "ALA")
        france = insertCountry("France", "FRA")
        refillLists()

    }


    @BeforeEach
    fun logIn() {

        truncateTable(CountryTripEntityMeta.SCHEMA_AND_TABLE_NAME)
        `log out`()
        `log in as admin user`()

    }


    @AfterEach
    fun restoreList() {

        page.unroute(LIST_URL)

    }


    @AfterAll
    fun leaveEmptyLists() {

        truncateCountries()
        refillLists()

    }


    @Test
    fun `a record is created by picking from the select, which offers every record in the endpoint's order`() {

        `navigate to the`(countryTripCreatePage)

        countryTripCreatePage.apply {
            assertOptions("Destination", "Åland Islands", "France", "Peru")
            fillName("Holiday")
            pick("Origin", "Peru")
            pick("Destination", "Åland Islands")
            clickSubmitButton()
        }

        countryTripViewPage.assertOnPage()

        val trip = onlyTrip()
        assertThat(trip.origin).isEqualTo(peru.id)
        assertThat(trip.destination).isEqualTo(alandIslands.id)
        assertThat(trip.stopover).isNull()

    }


    @Test
    fun `a required select left empty shows its validation message and nothing is saved`() {

        `navigate to the`(countryTripCreatePage)

        countryTripCreatePage.apply {
            fillName("Holiday")
            pick("Origin", "Peru")
            clickSubmitButton()
            assertError("Destination", "Destination is required.")
            assertNoError("Origin")
            assertNoError("Stopover")
            assertOnPage()
        }

        assertThat(tripDao.findAllAsSequence().toList()).isEmpty()

    }


    @Test
    fun `a select left without a choice shows its validation message before the form is submitted`() {

        `navigate to the`(countryTripCreatePage)

        countryTripCreatePage.apply {
            assertNoError("Destination")
            assertOptions("Destination", "Åland Islands", "France", "Peru")
            assertError("Destination", "Destination is required.")
        }

    }


    @Test
    fun `an optional select can be picked and cleared, and obeys its Conditional presence rule`() {

        `navigate to the`(countryTripCreatePage)

        countryTripCreatePage.apply {
            assertOptions("Stopover", "None", "Åland Islands", "France", "Peru")
            pick("Stopover", "France")
            assertSelected("Stopover", "France")
            assertError("Stopover", "Stopover must be empty when Trip Type is Direct.")
            pick("Stopover", "None")
            assertNothingSelected("Stopover")
            assertNoError("Stopover")
            pick("Stopover", "France")
            fillName("Holiday")
            pick("Origin", "Peru")
            pick("Destination", "Åland Islands")
            assertError("Stopover", "Stopover must be empty when Trip Type is Direct.")
            // Last, because the tooltip of the option picked here can stay over the fields below it.
            pick("Trip Type", "Indirect")
            assertNoError("Stopover")
            clickSubmitButton()
        }

        countryTripViewPage.assertOnPage()
        assertThat(onlyTrip().stopover).isEqualTo(france.id)

    }


    @Test
    fun `an edit form shows the current records, and saves a changed and a cleared one`() {

        val trip = insertTrip(stopover = france)

        countryTripEditPage.apply {
            navigateToTrip(trip.id)
            assertReadOnly("Origin", "Peru")
            assertSelected("Destination", "Åland Islands")
            assertSelected("Stopover", "France")
            pick("Destination", "France")
            pick("Stopover", "None")
            clickSubmitButton()
        }

        countryTripViewPage.assertOnPage()

        val updated = onlyTrip()
        assertThat(updated.origin).isEqualTo(peru.id)
        assertThat(updated.destination).isEqualTo(france.id)
        assertThat(updated.stopover).isNull()

    }


    @Test
    fun `an edit form submitted unchanged keeps the current records`() {

        val trip = insertTrip(stopover = france)

        countryTripEditPage.apply {
            navigateToTrip(trip.id)
            assertSelected("Stopover", "France")
            clickSubmitButton()
        }

        countryTripViewPage.assertOnPage()

        val updated = onlyTrip()
        assertThat(updated.destination).isEqualTo(alandIslands.id)
        assertThat(updated.stopover).isEqualTo(france.id)

    }


    /** The country is inserted without a refresh, so it exists and the list lacks it. */
    @Test
    fun `an edit form whose current record is not in the list says so, and keeps it unless another is picked`() {

        val spain = insertCountry("Spain", "ESP")
        val trip = insertTrip(destination = spain, stopover = null)

        countryTripEditPage.apply {
            navigateToTrip(trip.id)
            assertNothingSelected("Destination")
            assertError("Destination", "The current choice for Destination is no longer in the list.")
            assertNoError("Stopover")
            clickSubmitButton()
        }

        countryTripViewPage.assertOnPage()
        assertThat(onlyTrip().destination).isEqualTo(spain.id)

        countryTripEditPage.apply {
            navigateToTrip(trip.id)
            assertError("Destination", "The current choice for Destination is no longer in the list.")
            pick("Destination", "France")
            assertNoError("Destination")
            clickSubmitButton()
        }

        countryTripViewPage.assertOnPage()
        assertThat(onlyTrip().destination).isEqualTo(france.id)

    }


    @Test
    fun `a list that fails to load shows an error in the field`() {

        page.route(LIST_URL) { route -> route.fulfill(Route.FulfillOptions().setStatus(500)) }

        `navigate to the`(countryTripCreatePage)

        countryTripCreatePage.apply {
            assertError("Destination", "The choices for Destination could not be loaded.")
            assertError("Stopover", "The choices for Stopover could not be loaded.")
        }

    }


    private fun insertCountry(name: String, code: String): SelectableCountryEntity {

        return SelectableCountryEntity.newInstance(code = code, name = name).also { countryDao.insert(it) }

    }


    private fun insertTrip(destination: SelectableCountryEntity = alandIslands, stopover: SelectableCountryEntity?): CountryTripEntity {

        return CountryTripEntity.newInstance(
            destination = destination.id,
            name = "Holiday",
            origin = peru.id,
            stopover = stopover?.id,
            tripType = TripType.INDIRECT
        ).also { tripDao.insert(it) }

    }


    private fun onlyTrip(): CountryTripEntity = tripDao.findAllAsSequence().toList().single()


    private fun truncateCountries() {

        jdbcOps.update("truncate table ${SelectableCountryEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")

    }


    /** The DAOs notify no CrudListener, so the lists are emptied and filled as they are when the application starts. */
    private fun refillLists() {

        SelectOptionsTestState.clearAll(hazelcastInstance)

        applicationContext.publishEvent(ContextRefreshedEvent(applicationContext))

    }


    private companion object {

        const val LIST_URL = "**/api/select-options/selectable-country"

    }


}
