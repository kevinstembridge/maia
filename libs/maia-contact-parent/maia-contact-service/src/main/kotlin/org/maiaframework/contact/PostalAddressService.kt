package org.maiaframework.contact

import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID


open class PostalAddressService(
    private val postalAddressRepo: PostalAddressRepo,
    private val postalAddressBoundaryRepo: PostalAddressBoundaryRepo,
    private val geographicBoundaryRepo: GeographicBoundaryRepo,
    private val geographicBoundaryByNameDao: GeographicBoundaryByNameDao,
) {


    /** @return the id of the new Contact Mechanism. */
    @Transactional
    open fun create(address: NewPostalAddress): UUID {

        require(address.addressLine1.isNotBlank()) { "The first street line is required." }

        val country = geographicBoundaryRepo.findByPrimaryKeyOrNull(address.countryId)
        require(country?.type == GeographicBoundaryType.COUNTRY) { "No country with id ${address.countryId}." }

        if (address.stateId != null) {
            val state = geographicBoundaryRepo.findByPrimaryKeyOrNull(address.stateId)
            require(state?.type == GeographicBoundaryType.STATE_OR_PROVINCE && state.withinId == address.countryId) {
                "No state with id ${address.stateId} in country ${address.countryId}."
            }
        }

        val postalAddress = PostalAddressEntity.newInstance(
            address.addressLine1,
            address.addressLine2,
            address.addressLine3,
        )

        postalAddressRepo.insert(postalAddress)

        // Always the city before the postal code, so that two saves cannot wait for each other.
        val cityId = findOrCreate(GeographicBoundaryType.CITY, address.stateId ?: address.countryId, address.city)
        val postalCodeId = findOrCreate(GeographicBoundaryType.POSTAL_CODE, address.countryId, address.postalCode)

        listOfNotNull(address.countryId, address.stateId, cityId, postalCodeId)
            .forEach { place(postalAddress.id, it) }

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
            state = boundaries.singleOrNull { it.type == GeographicBoundaryType.STATE_OR_PROVINCE },
            city = boundaries.singleOrNull { it.type == GeographicBoundaryType.CITY },
            postalCode = boundaries.singleOrNull { it.type == GeographicBoundaryType.POSTAL_CODE },
        )

    }


    /** @return the id of the boundary of that name, or null if no name was given. */
    private fun findOrCreate(type: GeographicBoundaryType, withinId: UUID, typedName: String?): UUID? {

        val name = typedName?.trim()

        if (name.isNullOrEmpty()) return null

        geographicBoundaryByNameDao.lockName(type, withinId, name)

        geographicBoundaryByNameDao.findByNameOrNull(type, withinId, name)?.let { return it.id }

        val boundary = GeographicBoundaryEntity.newInstance(
            abbreviation = null,
            code = null,
            name = name,
            type = type,
            withinId = withinId,
        )

        geographicBoundaryRepo.insert(boundary)

        return boundary.id

    }


    private fun place(postalAddressId: UUID, geographicBoundaryId: UUID) {

        postalAddressBoundaryRepo.insert(
            PostalAddressBoundaryEntity.newInstance(
                fromDate = LocalDate.now(),
                geographicBoundary = geographicBoundaryId,
                postalAddress = postalAddressId,
                thruDate = null,
            )
        )

    }


}
