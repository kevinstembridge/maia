package org.maiaframework.contact.showcase

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.maiaframework.contact.NewPostalAddress
import org.maiaframework.contact.PostalAddressRepo
import org.maiaframework.contact.PostalAddressService
import org.springframework.beans.factory.annotation.Autowired
import java.util.UUID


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


    private fun savedMechanismCount(): Long {

        return postalAddressRepo.findAllPrimaryKeysAsSequence().count().toLong()

    }


    companion object {


        /** A fixed id from the module's reference data. */
        val NEW_ZEALAND: UUID = UUID.fromString("a3eff87f-e74b-504c-99dc-12a906b5068f")


    }


}
