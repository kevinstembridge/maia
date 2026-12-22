package org.maiaframework.contact.showcase

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.maiaframework.contact.NewPostalAddress
import org.maiaframework.contact.PostalAddress
import org.maiaframework.contact.PostalAddressRepo
import org.maiaframework.contact.PostalAddressService
import org.springframework.beans.factory.annotation.Autowired
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit


class PostalAddressBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var postalAddressService: PostalAddressService


    @Autowired
    private lateinit var postalAddressRepo: PostalAddressRepo


    @Test
    fun `a saved address reads back with its street lines and country`() {

        val id = postalAddressService.create(
            NewPostalAddress(
                addressLine1 = "Hangar 4",
                addressLine2 = "North Apron",
                addressLine3 = "Municipal Airfield",
                countryId = NEW_ZEALAND,
            )
        )

        val address = postalAddressService.findById(id)!!

        assertThat(address.addressLine1).isEqualTo("Hangar 4")
        assertThat(address.addressLine2).isEqualTo("North Apron")
        assertThat(address.addressLine3).isEqualTo("Municipal Airfield")
        assertThat(address.country.name).isEqualTo("New Zealand")
        assertThat(address.country.code).isEqualTo("NZL")
        assertThat(address.country.abbreviation).isEqualTo("NZ")

    }


    @ParameterizedTest
    @ValueSource(strings = ["", "   "])
    fun `an address without a first street line is rejected`(addressLine1: String) {

        assertThatThrownBy { postalAddressService.create(NewPostalAddress(addressLine1, countryId = NEW_ZEALAND)) }
            .isInstanceOf(IllegalArgumentException::class.java)

    }


    @Test
    fun `an address without a known country is rejected and nothing is saved`() {

        val before = savedMechanismCount()

        assertThatThrownBy { postalAddressService.create(NewPostalAddress("Hangar 4", countryId = UUID.randomUUID())) }
            .isInstanceOf(IllegalArgumentException::class.java)

        assertThat(savedMechanismCount()).isEqualTo(before)

    }


    @Test
    fun `a saved address reads back with its state`() {

        val id = postalAddressService.create(
            NewPostalAddress("Hangar 4", countryId = UNITED_STATES, stateId = CALIFORNIA)
        )

        val address = postalAddressService.findById(id)!!

        assertThat(address.state!!.name).isEqualTo("California")
        assertThat(address.country.name).isEqualTo("United States")

    }


    @Test
    fun `an address needs no state, city or postal code`() {

        val id = postalAddressService.create(NewPostalAddress("Hangar 4", countryId = UNITED_STATES))

        val address = postalAddressService.findById(id)!!

        assertThat(address.state).isNull()
        assertThat(address.city).isNull()
        assertThat(address.postalCode).isNull()

    }


    @Test
    fun `a state of another country is rejected and nothing is saved`() {

        val before = savedMechanismCount()

        assertThatThrownBy {
            postalAddressService.create(NewPostalAddress("Hangar 4", countryId = NEW_ZEALAND, stateId = CALIFORNIA))
        }.isInstanceOf(IllegalArgumentException::class.java)

        assertThat(savedMechanismCount()).isEqualTo(before)

    }


    @Test
    fun `a boundary that is not a state cannot be given as the state`() {

        assertThatThrownBy {
            postalAddressService.create(NewPostalAddress("Hangar 4", countryId = UNITED_STATES, stateId = UNITED_STATES))
        }.isInstanceOf(IllegalArgumentException::class.java)

    }


    @Test
    fun `a saved address reads back with every boundary it has`() {

        val address = saved(stateId = CALIFORNIA, city = "Palo Alto", postalCode = "94303")

        assertThat(address.country.name).isEqualTo("United States")
        assertThat(address.state!!.name).isEqualTo("California")
        assertThat(address.city!!.name).isEqualTo("Palo Alto")
        assertThat(address.city!!.withinId).isEqualTo(CALIFORNIA)
        assertThat(address.postalCode!!.name).isEqualTo("94303")
        assertThat(address.postalCode!!.withinId).isEqualTo(UNITED_STATES)

    }


    @Test
    fun `a city typed with other case and spacing reuses the existing record`() {

        val first = saved(stateId = CALIFORNIA, city = "  Mountain View ")
        val second = saved(stateId = CALIFORNIA, city = "MOUNTAIN VIEW")

        assertThat(first.city!!.name).isEqualTo("Mountain View")
        assertThat(second.city!!.id).isEqualTo(first.city!!.id)

    }


    @Test
    fun `a city without a state lies within the country, apart from the same name within a state`() {

        val inState = saved(stateId = CALIFORNIA, city = "Fremont")
        val inCountry = saved(city = "Fremont")

        assertThat(inCountry.city!!.withinId).isEqualTo(UNITED_STATES)
        assertThat(inCountry.city!!.id).isNotEqualTo(inState.city!!.id)
        assertThat(saved(city = "fremont").city!!.id).isEqualTo(inCountry.city!!.id)

    }


    @Test
    fun `a postal code is reused within its country, whatever the state`() {

        val first = saved(stateId = CALIFORNIA, postalCode = "sw1a 1aa")
        val second = saved(postalCode = " SW1A 1AA ")
        val elsewhere = saved(countryId = UNITED_KINGDOM, postalCode = "SW1A 1AA")

        assertThat(second.postalCode!!.id).isEqualTo(first.postalCode!!.id)
        assertThat(elsewhere.postalCode!!.id).isNotEqualTo(first.postalCode!!.id)

    }


    @Test
    fun `a blank city or postal code is left out`() {

        val address = saved(city = "   ", postalCode = "")

        assertThat(address.city).isNull()
        assertThat(address.postalCode).isNull()

    }


    @Test
    fun `addresses saved at the same moment share one new city and postal code`() {

        val threads = 8
        val executor = Executors.newFixedThreadPool(threads)
        val start = CountDownLatch(1)

        val addresses = try {
            val saves = (1..threads).map {
                executor.submit(Callable {
                    start.await()
                    saved(city = "Simultaneous City", postalCode = "SIM-1")
                })
            }
            start.countDown()
            saves.map { it.get(30, TimeUnit.SECONDS) }
        } finally {
            executor.shutdownNow()
        }

        assertThat(addresses.map { it.city!!.id }.toSet()).hasSize(1)
        assertThat(addresses.map { it.postalCode!!.id }.toSet()).hasSize(1)

    }


    @Test
    fun `several addresses can be read at once`() {

        val first = saved(stateId = CALIFORNIA, city = "Davis", postalCode = "95616")
        val second = saved(countryId = NEW_ZEALAND)

        val found = postalAddressService.findAllByIds(listOf(first.id, second.id, UUID.randomUUID()))

        assertThat(found).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(first, second)
        assertThat(postalAddressService.findAllByIds(emptyList())).isEmpty()

    }


    @Test
    fun `a correction changes the lines and boundaries of the same mechanism`() {

        val original = saved(stateId = CALIFORNIA, city = "Palo Alto", postalCode = "94303")

        postalAddressService.correct(
            original.id,
            NewPostalAddress("Hangar 9", addressLine2 = "East", countryId = NEW_ZEALAND, city = "Taupo"),
        )

        val corrected = postalAddressService.findById(original.id)!!
        assertThat(corrected.addressLine1).isEqualTo("Hangar 9")
        assertThat(corrected.addressLine2).isEqualTo("East")
        assertThat(corrected.country.id).isEqualTo(NEW_ZEALAND)
        assertThat(corrected.state).isNull()
        assertThat(corrected.city!!.name).isEqualTo("Taupo")
        assertThat(corrected.postalCode).isNull()

    }


    @Test
    fun `a rejected correction changes nothing`() {

        val original = saved(stateId = CALIFORNIA, city = "Palo Alto")

        assertThatThrownBy {
            postalAddressService.correct(
                original.id,
                NewPostalAddress("Hangar 9", countryId = NEW_ZEALAND, stateId = CALIFORNIA),
            )
        }.isInstanceOf(IllegalArgumentException::class.java)

        assertThat(postalAddressService.findById(original.id)).usingRecursiveComparison().isEqualTo(original)

    }


    private fun saved(
        countryId: UUID = UNITED_STATES,
        stateId: UUID? = null,
        city: String? = null,
        postalCode: String? = null,
    ): PostalAddress {

        val id = postalAddressService.create(
            NewPostalAddress(
                "Hangar 4",
                countryId = countryId,
                stateId = stateId,
                city = city,
                postalCode = postalCode,
            )
        )

        return postalAddressService.findById(id)!!

    }


    private fun savedMechanismCount(): Long {

        return postalAddressRepo.findAllPrimaryKeysAsSequence().count().toLong()

    }


    companion object {


        val UNITED_STATES: UUID = UUID.fromString("abbe5ef4-8450-58bc-8f25-f38b71ebe26d")

        val UNITED_KINGDOM: UUID = UUID.fromString("a826c359-3a5a-5153-b590-b537ba45b7ed")

        val ARUBA: UUID = UUID.fromString("0c66d918-af6c-53e2-97d9-b1e682d85d97")

        val CALIFORNIA: UUID = UUID.fromString("f2c8610d-a834-5fb5-a066-8f7dcc848ac5")

        /** A fixed id from the module's reference data. */
        val NEW_ZEALAND: UUID = UUID.fromString("a3eff87f-e74b-504c-99dc-12a906b5068f")


    }


}
