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
import org.maiaframework.showcase.selectable.AirportVisitDao
import org.maiaframework.showcase.selectable.AirportVisitEntity
import org.maiaframework.showcase.selectable.AirportVisitEntityMeta
import org.maiaframework.showcase.selectable.SelectableAirportDao
import org.maiaframework.showcase.selectable.SelectableAirportEntity
import org.maiaframework.showcase.selectable.SelectableCountryDao
import org.maiaframework.showcase.selectable.SelectableCountryEntity
import org.maiaframework.showcase.selectable.SelectableCountryEntityMeta
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.ApplicationContext


/**
 * Picking a required record of a split Selectable Entity (ADR-0020) in generated forms whose source is optional, and can
 * still be changed on the edit form: an Airport Visit's Airport is offered from the Airports of its Country.
 */
class EditableSourceSelectFormPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var applicationContext: ApplicationContext


    @Autowired
    private lateinit var hazelcastInstance: HazelcastInstance


    @Autowired
    private lateinit var countryDao: SelectableCountryDao


    @Autowired
    private lateinit var airportDao: SelectableAirportDao


    @Autowired
    private lateinit var visitDao: AirportVisitDao


    private lateinit var finland: SelectableCountryEntity


    private lateinit var peru: SelectableCountryEntity


    private lateinit var helsinki: SelectableAirportEntity


    private lateinit var lima: SelectableAirportEntity


    @BeforeAll
    fun setUp() {

        initAdminUserFixture()
        fixtures.resetDatabaseState()

        truncateCountries()
        finland = insertCountry("Finland", "FIN")
        peru = insertCountry("Peru", "PER")
        helsinki = insertAirport("Helsinki", "HEL", finland)
        insertAirport("Oulu", "OUL", finland)
        insertAirport("Cusco", "CUZ", peru)
        lima = insertAirport("Lima", "LIM", peru)
        SelectOptionsTestState.refillLists(hazelcastInstance, applicationContext)

    }


    @BeforeEach
    fun logIn() {

        truncateTable(AirportVisitEntityMeta.SCHEMA_AND_TABLE_NAME)
        `log out`()
        `log in as admin user`()

    }


    @AfterEach
    fun restoreFetch() {

        page.unroute(FETCH_FOR_EDIT_URL)

    }


    @AfterAll
    fun leaveEmptyLists() {

        truncateCountries()
        SelectOptionsTestState.refillLists(hazelcastInstance, applicationContext)

    }


    @Test
    fun `a required select shows its validation message, with or without a source, until a record is picked`() {

        `navigate to the`(airportVisitCreatePage)

        airportVisitCreatePage.apply {
            fillName("Holiday")
            assertNoError("Airport")
            clickSubmitButton()
            assertDisabled("Airport")
            assertError("Airport", "Airport is required.")
            pick("Country", "Peru")
            assertError("Airport", "Airport is required.")
            clickSubmitButton()
            assertError("Airport", "Airport is required.")
            assertOnPage()
        }

        assertThat(visitDao.findAllAsSequence().toList()).isEmpty()

        airportVisitCreatePage.apply {
            pick("Airport", "Lima")
            assertNoError("Airport")
            clickSubmitButton()
        }

        airportVisitViewPage.assertOnPage()
        assertOnlyVisit(country = peru, airport = lima)

    }


    @Test
    fun `an edit form submitted unchanged keeps the source and the choice`() {

        val visit = insertVisit(finland, helsinki)

        airportVisitEditPage.apply {
            navigateToVisit(visit.id)
            assertSelected("Country", "Finland")
            assertSelected("Airport", "Helsinki")
            assertNoError("Airport")
            assertOptions("Airport", "Helsinki", "Oulu")
            clickSubmitButton()
        }

        airportVisitViewPage.assertOnPage()
        assertOnlyVisit(country = finland, airport = helsinki)

    }


    @Test
    fun `changing the source in an edit form clears the choice and offers the records of the new one`() {

        val visit = insertVisit(finland, helsinki)

        airportVisitEditPage.apply {
            navigateToVisit(visit.id)
            assertSelected("Airport", "Helsinki")
            pick("Country", "Peru")
            assertNothingSelected("Airport")
            assertOptions("Airport", "Cusco", "Lima")
            clickSubmitButton()
            assertError("Airport", "Airport is required.")
            assertOnPage()
        }

        assertOnlyVisit(country = finland, airport = helsinki)

        airportVisitEditPage.apply {
            pick("Airport", "Lima")
            clickSubmitButton()
        }

        airportVisitViewPage.assertOnPage()
        assertOnlyVisit(country = peru, airport = lima)

    }


    @Test
    fun `clearing the source in an edit form clears the choice and disables the select`() {

        val visit = insertVisit(finland, helsinki)

        airportVisitEditPage.apply {
            navigateToVisit(visit.id)
            assertSelected("Airport", "Helsinki")
            pick("Country", "None")
            assertNothingSelected("Airport")
            assertDisabled("Airport")
            pick("Country", "Finland")
            assertEnabled("Airport")
            assertNothingSelected("Airport")
        }

    }


    @Test
    fun `an edit form of a record that has a choice but no source says why the choice is not shown, and keeps it`() {

        val visit = insertVisit(country = null, airport = helsinki)

        airportVisitEditPage.apply {
            navigateToVisit(visit.id)
            assertDisabled("Airport")
            assertNothingSelected("Airport")
            assertError("Airport", CHOICE_WITHOUT_SOURCE)
            clickSubmitButton()
        }

        airportVisitViewPage.assertOnPage()

        val saved = visitDao.findAllAsSequence().toList().single()
        assertThat(saved.country).isNull()
        assertThat(saved.airport).isEqualTo(helsinki.id)

    }


    /** The choice is cleared even though the list of the picked source has it, as for any other change of source. */
    @Test
    fun `picking a first source for a record that has a choice but no source clears the choice`() {

        val visit = insertVisit(country = null, airport = helsinki)

        airportVisitEditPage.apply {
            navigateToVisit(visit.id)
            assertDisabled("Airport")
            assertError("Airport", CHOICE_WITHOUT_SOURCE)
            pick("Country", "Finland")
            assertEnabled("Airport")
            assertNothingSelected("Airport")
            assertNoError("Airport")
            pick("Country", "Peru")
            pick("Airport", "Lima")
            clickSubmitButton()
        }

        airportVisitViewPage.assertOnPage()
        assertOnlyVisit(country = peru, airport = lima)

    }


    @Test
    fun `a record that loads after the user has picked another source keeps its own choice`() {

        val visit = insertVisit(finland, helsinki)
        var heldRoute: Route? = null
        page.route(FETCH_FOR_EDIT_URL) { route -> heldRoute = route }

        airportVisitEditPage.apply {
            navigateToVisit(visit.id)
            page.waitForCondition { heldRoute != null }
            pick("Country", "Peru")
            pick("Airport", "Lima")
            heldRoute!!.resume()
            assertSelected("Country", "Finland")
            assertSelected("Airport", "Helsinki")
            clickSubmitButton()
        }

        airportVisitViewPage.assertOnPage()
        assertOnlyVisit(country = finland, airport = helsinki)

    }


    private fun assertOnlyVisit(country: SelectableCountryEntity, airport: SelectableAirportEntity) {

        val visit = visitDao.findAllAsSequence().toList().single()
        assertThat(visit.country).isEqualTo(country.id)
        assertThat(visit.airport).isEqualTo(airport.id)

    }


    private fun insertCountry(name: String, code: String): SelectableCountryEntity {

        return SelectableCountryEntity.newInstance(code = code, name = name).also { countryDao.insert(it) }

    }


    private fun insertAirport(name: String, code: String, country: SelectableCountryEntity): SelectableAirportEntity {

        return SelectableAirportEntity.newInstance(code = code, country = country.id, name = name, note = "none").also { airportDao.insert(it) }

    }


    private fun insertVisit(country: SelectableCountryEntity?, airport: SelectableAirportEntity): AirportVisitEntity {

        return AirportVisitEntity.newInstance(airport = airport.id, country = country?.id, name = "Holiday").also { visitDao.insert(it) }

    }


    /** The Airports and the visits refer to the Countries, so they go too. */
    private fun truncateCountries() {

        jdbcOps.update("truncate table ${SelectableCountryEntityMeta.SCHEMA_AND_TABLE_NAME} cascade")

    }


    private companion object {

        const val FETCH_FOR_EDIT_URL = "**/api/airport-visit/fetch-for-edit/*"

        const val CHOICE_WITHOUT_SOURCE = "The current choice for Airport cannot be shown because the field it depends on is empty."

    }


}
