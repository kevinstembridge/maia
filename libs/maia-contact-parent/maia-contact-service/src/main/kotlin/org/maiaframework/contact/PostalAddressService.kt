package org.maiaframework.contact

import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID


open class PostalAddressService(
    private val postalAddressRepo: PostalAddressRepo,
    private val postalAddressBoundaryRepo: PostalAddressBoundaryRepo,
    private val geographicBoundaryRepo: GeographicBoundaryRepo,
) {


    /** @return the id of the new Contact Mechanism. */
    @Transactional
    open fun create(address: NewPostalAddress): UUID {

        require(address.addressLine1.isNotBlank()) { "The first street line is required." }

        val country = geographicBoundaryRepo.findByPrimaryKeyOrNull(address.countryId)
        require(country?.type == GeographicBoundaryType.COUNTRY) { "No country with id ${address.countryId}." }

        val postalAddress = PostalAddressEntity.newInstance(
            address.addressLine1,
            address.addressLine2,
            address.addressLine3,
        )

        postalAddressRepo.insert(postalAddress)

        postalAddressBoundaryRepo.insert(
            PostalAddressBoundaryEntity.newInstance(
                fromDate = LocalDate.now(),
                geographicBoundary = address.countryId,
                postalAddress = postalAddress.id,
                thruDate = null,
            )
        )

        return postalAddress.id

    }


    @Transactional(readOnly = true)
    open fun findById(id: UUID): PostalAddress? {

        val postalAddress = postalAddressRepo.findByPrimaryKeyOrNull(id) ?: return null

        val boundaries = postalAddressBoundaryRepo
            .findAllBy(PostalAddressBoundaryEntityFilters().postalAddress.eq(id))
            .filter { it.thruDate == null }
            .map { geographicBoundaryRepo.findByPrimaryKey(it.geographicBoundary) }

        return PostalAddress(
            id = postalAddress.id,
            addressLine1 = postalAddress.addressLine1,
            addressLine2 = postalAddress.addressLine2,
            addressLine3 = postalAddress.addressLine3,
            country = boundaries.single { it.type == GeographicBoundaryType.COUNTRY },
        )

    }


}
