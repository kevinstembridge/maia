package org.maiaframework.contact.showcase

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.contact.ContactMechanismApplicationRepo
import org.maiaframework.contact.ContactMechanismApplicationService
import org.maiaframework.contact.NewPostalAddress
import org.maiaframework.contact.PostalAddressService
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.DuplicateKeyException
import java.time.LocalDate
import java.util.UUID


class ContactMechanismApplicationBlackBoxTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var postalAddressService: PostalAddressService


    @Autowired
    private lateinit var applicationService: ContactMechanismApplicationService


    @Autowired
    private lateinit var applicationRepo: ContactMechanismApplicationRepo


    @Autowired
    private lateinit var venueContactRepo: VenueContactRepo


    @Test
    fun `an application records the use of a contact mechanism from a date, with an optional label`() {

        val mechanismId = savedAddress()

        val labelled = applicationService.apply(mechanismId, label = "Office", fromDate = LocalDate.of(2026, 3, 1))
        val unlabelled = applicationService.apply(mechanismId, fromDate = LocalDate.of(2026, 4, 2))

        val first = applicationRepo.findByPrimaryKey(labelled)
        assertThat(first.contactMechanism).isEqualTo(mechanismId)
        assertThat(first.label).isEqualTo("Office")
        assertThat(first.fromDate).isEqualTo(LocalDate.of(2026, 3, 1))
        assertThat(first.thruDate).isNull()
        assertThat(applicationRepo.findByPrimaryKey(unlabelled).label).isNull()

    }


    @Test
    fun `an application table can link to an application`() {

        val applicationId = applicationService.apply(savedAddress(), fromDate = LocalDate.now())

        val link = VenueContactEntity.newInstance(applicationId, "Town Hall")
        venueContactRepo.insert(link)

        assertThat(venueContactRepo.findByPrimaryKey(link.id).application).isEqualTo(applicationId)

    }


    @Test
    fun `a link to an application that does not exist is rejected`() {

        assertThatThrownBy { venueContactRepo.insert(VenueContactEntity.newInstance(UUID.randomUUID(), "Town Hall")) }
            .isInstanceOf(DataIntegrityViolationException::class.java)

    }


    @Test
    fun `a second link to the same application is rejected`() {

        val applicationId = applicationService.apply(savedAddress(), fromDate = LocalDate.now())
        venueContactRepo.insert(VenueContactEntity.newInstance(applicationId, "Town Hall"))

        assertThatThrownBy { venueContactRepo.insert(VenueContactEntity.newInstance(applicationId, "Library")) }
            .isInstanceOf(DuplicateKeyException::class.java)

    }


    @Test
    fun `an application can be relabelled and ended`() {

        val id = applicationService.apply(savedAddress(), label = "Office", fromDate = LocalDate.of(2026, 3, 1))

        applicationService.relabel(id, "Head office")
        applicationService.end(id, LocalDate.of(2026, 5, 6))

        val application = applicationRepo.findByPrimaryKey(id)
        assertThat(application.label).isEqualTo("Head office")
        assertThat(application.thruDate).isEqualTo(LocalDate.of(2026, 5, 6))
        assertThat(application.fromDate).isEqualTo(LocalDate.of(2026, 3, 1))

    }


    @Test
    fun `a change ends an application and starts one with the same label on a different mechanism`() {

        val oldMechanismId = savedAddress()
        val newMechanismId = savedAddress()
        val oldId = applicationService.apply(oldMechanismId, label = "Office", fromDate = LocalDate.of(2026, 3, 1))
        val othersId = applicationService.apply(oldMechanismId, label = "Depot", fromDate = LocalDate.of(2026, 3, 1))

        val newId = applicationService.change(oldId, newMechanismId, LocalDate.of(2026, 5, 6))

        val ended = applicationRepo.findByPrimaryKey(oldId)
        assertThat(ended.thruDate).isEqualTo(LocalDate.of(2026, 5, 6))
        assertThat(ended.contactMechanism).isEqualTo(oldMechanismId)

        val started = applicationRepo.findByPrimaryKey(newId)
        assertThat(started.contactMechanism).isEqualTo(newMechanismId)
        assertThat(started.label).isEqualTo("Office")
        assertThat(started.fromDate).isEqualTo(LocalDate.of(2026, 5, 6))
        assertThat(started.thruDate).isNull()

        val other = applicationRepo.findByPrimaryKey(othersId)
        assertThat(other.contactMechanism).isEqualTo(oldMechanismId)
        assertThat(other.thruDate).isNull()

    }


    @Test
    fun `a change given a label starts the new application under it, leaving the ended one as it was`() {

        val id = applicationService.apply(savedAddress(), label = "Office", fromDate = LocalDate.of(2026, 3, 1))

        val newId = applicationService.change(id, savedAddress(), LocalDate.of(2026, 5, 6), label = "Head office")

        assertThat(applicationRepo.findByPrimaryKey(newId).label).isEqualTo("Head office")
        assertThat(applicationRepo.findByPrimaryKey(id).label).isEqualTo("Office")

    }


    @Test
    fun `a change to the same mechanism is rejected and nothing changes`() {

        val mechanismId = savedAddress()
        val id = applicationService.apply(mechanismId, fromDate = LocalDate.of(2026, 3, 1))

        assertThatThrownBy { applicationService.change(id, mechanismId, LocalDate.now()) }
            .isInstanceOf(IllegalArgumentException::class.java)

        assertThat(applicationRepo.findByPrimaryKey(id).thruDate).isNull()

    }


    @Test
    fun `an ended application cannot be changed`() {

        val id = applicationService.apply(savedAddress(), fromDate = LocalDate.of(2026, 3, 1))
        applicationService.end(id, LocalDate.of(2026, 4, 1))

        assertThatThrownBy { applicationService.change(id, savedAddress(), LocalDate.now()) }
            .isInstanceOf(IllegalArgumentException::class.java)

        assertThat(applicationRepo.findByPrimaryKey(id).thruDate).isEqualTo(LocalDate.of(2026, 4, 1))

    }


    private fun savedAddress(): UUID {

        return postalAddressService.create(
            NewPostalAddress("Hangar 4", countryId = PostalAddressBlackBoxTest.NEW_ZEALAND)
        )

    }


}
