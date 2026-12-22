package org.maiaframework.contact.showcase

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.contact.GeographicBoundaryService
import org.springframework.beans.factory.annotation.Autowired


class GeographicBoundaryBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var geographicBoundaryService: GeographicBoundaryService


    @Test
    fun `the countries are listed by name`() {

        val names = geographicBoundaryService.findCountries().map { it.name }

        assertThat(names).hasSize(249).startsWith("Afghanistan", "Åland Islands", "Albania").endsWith("Zimbabwe")

    }


    @Test
    fun `the states of a country are listed by name, with their codes`() {

        val states = geographicBoundaryService.findStates(PostalAddressBlackBoxTest.UNITED_STATES)

        // 50 states, one district and six outlying areas.
        assertThat(states).hasSize(57)
        assertThat(states.map { it.name }).startsWith("Alabama", "Alaska", "American Samoa")

        val california = states.single { it.name == "California" }
        assertThat(california.code).isEqualTo("US-CA")
        assertThat(california.abbreviation).isEqualTo("CA")
        assertThat(california.withinId).isEqualTo(PostalAddressBlackBoxTest.UNITED_STATES)

    }


    @Test
    fun `only the top level of a country's subdivisions is listed`() {

        val states = geographicBoundaryService.findStates(PostalAddressBlackBoxTest.UNITED_KINGDOM)

        assertThat(states.map { it.abbreviation }).containsExactlyInAnyOrder("ENG", "NIR", "SCT", "WLS")

    }


    @Test
    fun `a country without states lists none`() {

        assertThat(geographicBoundaryService.findStates(PostalAddressBlackBoxTest.ARUBA)).isEmpty()

    }


}
