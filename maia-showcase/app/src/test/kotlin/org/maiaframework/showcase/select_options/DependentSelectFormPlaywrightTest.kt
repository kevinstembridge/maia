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
import org.maiaframework.showcase.subtype_link.SubtypeLinkCityDao
import org.maiaframework.showcase.subtype_link.SubtypeLinkCityEntity
import org.maiaframework.showcase.subtype_link.SubtypeLinkCityEntityMeta
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryDao
import org.maiaframework.showcase.subtype_link.SubtypeLinkCountryEntity
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionDao
import org.maiaframework.showcase.subtype_link.SubtypeLinkRegionEntity
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.ApplicationContext
import org.springframework.context.event.ContextRefreshedEvent


/**
 * Picking a record of a split Selectable Entity (ADR-0020) in a generated form: a City's Region is offered from the Regions
 * of the Country picked in the same create form, and from those of the City's own Country in the edit form.
 */
class DependentSelectFormPlaywrightTest : AbstractPlaywrightTest() {


    @Autowired
    private lateinit var applicationContext: ApplicationContext


    @Autowired
    private lateinit var hazelcastInstance: HazelcastInstance


    @Autowired
    private lateinit var countryDao: SubtypeLinkCountryDao


    @Autowired
    private lateinit var regionDao: SubtypeLinkRegionDao


    @Autowired
    private lateinit var cityDao: SubtypeLinkCityDao


    private lateinit var finland: SubtypeLinkCountryEntity


    private lateinit var peru: SubtypeLinkCountryEntity


    private lateinit var uusimaa: SubtypeLinkRegionEntity


    private lateinit var lapland: SubtypeLinkRegionEntity


    private lateinit var cusco: SubtypeLinkRegionEntity


    @BeforeAll
    fun setUp() {

        initAdminUserFixture()
        fixtures.resetDatabaseState()

        truncatePlaces()
        finland = insertCountry("Finland")
        peru = insertCountry("Peru")
        insertCountry("Monaco")
        uusimaa = insertRegion("Uusimaa", finland)
        insertRegion("Åland", finland)
        lapland = insertRegion("Lapland", finland)
        cusco = insertRegion("Cusco", peru)
        refillLists()

    }


    @BeforeEach
    fun openCreateForm() {

        jdbcOps.update("delete from $PLACE_TABLE where type_discriminator = 'CITY'")
        `log out`()
        `log in as admin user`()
        `navigate to the`(subtypeLinkCityCreatePage)

    }


    @AfterEach
    fun restoreLists() {

        page.unroute(LIST_URL)

    }


    @AfterAll
    fun leaveEmptyLists() {

        truncatePlaces()
        refillLists()

    }


    @Test
    fun `the select is disabled until its source is picked, then offers only the source's records, and saves the picked one`() {

        subtypeLinkCityCreatePage.apply {
            assertDisabled("Region")
            assertNoError("Region")
            pick("Country", "Finland")
            assertEnabled("Region")
            assertOptions("Region", "None", "Åland", "Lapland", "Uusimaa")
            pick("Region", "Uusimaa")
            assertSelected("Region", "Uusimaa")
            assertNoError("Region")
            fillName("Helsinki")
            clickSubmitButton()
        }

        subtypeLinkCityViewPage.assertOnPage()

        val city = onlyCity()
        assertThat(city.country).isEqualTo(finland.id)
        assertThat(city.region).isEqualTo(uusimaa.id)

    }


    @Test
    fun `changing the source clears the choice and offers the records of the new one`() {

        subtypeLinkCityCreatePage.apply {
            pick("Country", "Finland")
            pick("Region", "Uusimaa")
            pick("Country", "Peru")
            assertNothingSelected("Region")
            assertNoError("Region")
            assertOptions("Region", "None", "Cusco")
            pick("Region", "Cusco")
            fillName("Machu Picchu")
            clickSubmitButton()
        }

        subtypeLinkCityViewPage.assertOnPage()

        val city = onlyCity()
        assertThat(city.country).isEqualTo(peru.id)
        assertThat(city.region).isEqualTo(cusco.id)

    }


    /** The server would refuse a Region of the earlier Country, and the form must not even send it. */
    @Test
    fun `a choice cleared by changing the source is not saved`() {

        subtypeLinkCityCreatePage.apply {
            pick("Country", "Finland")
            pick("Region", "Uusimaa")
            pick("Country", "Peru")
            assertNothingSelected("Region")
            fillName("Lima")
            clickSubmitButton()
        }

        subtypeLinkCityViewPage.assertOnPage()

        val city = onlyCity()
        assertThat(city.country).isEqualTo(peru.id)
        assertThat(city.region).isNull()

    }


    @Test
    fun `an optional choice can be cleared`() {

        subtypeLinkCityCreatePage.apply {
            pick("Country", "Finland")
            pick("Region", "Uusimaa")
            pick("Region", "None")
            assertNothingSelected("Region")
            assertNoError("Region")
            fillName("Helsinki")
            clickSubmitButton()
        }

        subtypeLinkCityViewPage.assertOnPage()

        assertThat(onlyCity().region).isNull()

    }


    @Test
    fun `a source without records offers none, and the choice can be left empty`() {

        subtypeLinkCityCreatePage.apply {
            pick("Country", "Monaco")
            assertOptions("Region", "None")
            assertNoError("Region")
            fillName("Monte Carlo")
            clickSubmitButton()
        }

        subtypeLinkCityViewPage.assertOnPage()

        assertThat(onlyCity().region).isNull()

    }


    @Test
    fun `a slow answer for an earlier source is ignored`() {

        var heldRoute: Route? = null

        page.route(LIST_URL) { route ->
            if (route.request().url().contains(finland.id.toString())) heldRoute = route else route.resume()
        }

        subtypeLinkCityCreatePage.apply {
            pick("Country", "Finland")
            page.waitForCondition { heldRoute != null }
            pick("Country", "Peru")
            assertOptions("Region", "None", "Cusco")

            heldRoute!!.resume()

            // Long enough for the answer to arrive, if the form were still waiting for it.
            page.waitForTimeout(500.0)
            assertOptions("Region", "None", "Cusco")
            assertNoError("Region")
        }

    }


    @Test
    fun `a list that fails to load shows an error in the field, until the list of another source loads`() {

        page.route(LIST_URL) { route ->
            if (route.request().url().contains(finland.id.toString())) {
                route.fulfill(Route.FulfillOptions().setStatus(500))
            } else {
                route.resume()
            }
        }

        subtypeLinkCityCreatePage.apply {
            pick("Country", "Finland")
            assertError("Region", "The choices for Region could not be loaded.")
            pick("Country", "Peru")
            assertNoError("Region")
            assertOptions("Region", "None", "Cusco")
        }

    }


    @Test
    fun `an edit form shows the current choice, offers only the records of its read-only source, and saves another choice`() {

        val city = insertCity(uusimaa)

        subtypeLinkCityEditPage.apply {
            navigateToCity(city.id)
            assertReadOnly("Country", "Finland")
            assertSelected("Region", "Uusimaa")
            assertNoError("Region")
            assertOptions("Region", "None", "Åland", "Lapland", "Uusimaa")
            pick("Region", "Lapland")
            clickSubmitButton()
        }

        subtypeLinkCityViewPage.assertOnPage()

        val updated = onlyCity()
        assertThat(updated.country).isEqualTo(finland.id)
        assertThat(updated.region).isEqualTo(lapland.id)

    }


    @Test
    fun `an edit form submitted unchanged keeps the current choice`() {

        val city = insertCity(uusimaa)

        subtypeLinkCityEditPage.apply {
            navigateToCity(city.id)
            assertSelected("Region", "Uusimaa")
            clickSubmitButton()
        }

        subtypeLinkCityViewPage.assertOnPage()
        assertThat(onlyCity().region).isEqualTo(uusimaa.id)

    }


    @Test
    fun `an optional choice can be cleared in an edit form`() {

        val city = insertCity(uusimaa)

        subtypeLinkCityEditPage.apply {
            navigateToCity(city.id)
            assertSelected("Region", "Uusimaa")
            pick("Region", "None")
            assertNothingSelected("Region")
            clickSubmitButton()
        }

        subtypeLinkCityViewPage.assertOnPage()
        assertThat(onlyCity().region).isNull()

    }


    @Test
    fun `an edit form keeps the current choice while its list loads, and shows it once it has`() {

        val city = insertCity(uusimaa)
        var heldRoute: Route? = null
        page.route(LIST_URL) { route -> heldRoute = route }

        subtypeLinkCityEditPage.apply {
            navigateToCity(city.id)
            assertReadOnly("Country", "Finland")
            page.waitForCondition { heldRoute != null }
            assertNoError("Region")
            heldRoute!!.resume()
            assertSelected("Region", "Uusimaa")
            assertNoError("Region")
        }

    }


    /** The Region is inserted without a refresh, so it exists and the list lacks it. */
    @Test
    fun `an edit form whose current choice is not in its list says so, and keeps it unless another is picked`() {

        val kainuu = insertRegion("Kainuu", finland)
        val city = insertCity(kainuu)

        subtypeLinkCityEditPage.apply {
            navigateToCity(city.id)
            assertNothingSelected("Region")
            assertError("Region", "The current choice for Region is no longer in the list.")
            clickSubmitButton()
        }

        subtypeLinkCityViewPage.assertOnPage()
        assertThat(onlyCity().region).isEqualTo(kainuu.id)

        subtypeLinkCityEditPage.apply {
            navigateToCity(city.id)
            assertError("Region", "The current choice for Region is no longer in the list.")
            pick("Region", "Lapland")
            assertNoError("Region")
            clickSubmitButton()
        }

        subtypeLinkCityViewPage.assertOnPage()
        assertThat(onlyCity().region).isEqualTo(lapland.id)

    }


    @Test
    fun `an edit form whose list fails to load says so, and keeps the current choice`() {

        val city = insertCity(uusimaa)
        page.route(LIST_URL) { route -> route.fulfill(Route.FulfillOptions().setStatus(500)) }

        subtypeLinkCityEditPage.apply {
            navigateToCity(city.id)
            assertError("Region", "The choices for Region could not be loaded.")
            clickSubmitButton()
        }

        subtypeLinkCityViewPage.assertOnPage()
        assertThat(onlyCity().region).isEqualTo(uusimaa.id)

    }


    private fun insertCity(region: SubtypeLinkRegionEntity): SubtypeLinkCityEntity {

        return SubtypeLinkCityEntity.newInstance(country = region.country, name = "Tornio", region = region.id).also { cityDao.insert(it) }

    }


    private fun insertCountry(name: String): SubtypeLinkCountryEntity {

        return SubtypeLinkCountryEntity.newInstance(name = name).also { countryDao.insert(it) }

    }


    private fun insertRegion(name: String, country: SubtypeLinkCountryEntity): SubtypeLinkRegionEntity {

        return SubtypeLinkRegionEntity.newInstance(country = country.id, name = name).also { regionDao.insert(it) }

    }


    private fun onlyCity(): SubtypeLinkCityEntity = cityDao.findAllAsSequence().toList().single()


    private fun truncatePlaces() {

        jdbcOps.update("truncate table $PLACE_TABLE cascade")

    }


    /** The DAOs notify no CrudListener, so the lists are emptied and filled as they are when the application starts. */
    private fun refillLists() {

        SelectOptionsTestState.clearAll(hazelcastInstance)

        applicationContext.publishEvent(ContextRefreshedEvent(applicationContext))

    }


    private companion object {

        const val LIST_URL = "**/api/select-options/subtype-link-region?*"

        val PLACE_TABLE = SubtypeLinkCityEntityMeta.SCHEMA_AND_TABLE_NAME

    }


}
