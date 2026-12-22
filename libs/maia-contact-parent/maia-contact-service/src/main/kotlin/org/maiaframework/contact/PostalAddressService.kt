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

        validate(address)

        val postalAddress = PostalAddressEntity.newInstance(
            address.addressLine1,
            address.addressLine2,
            address.addressLine3,
        )

        postalAddressRepo.insert(postalAddress)

        boundaryIdsFor(address).forEach { place(postalAddress.id, it) }

        return postalAddress.id

    }


    /**
     * A Correction: changes the Contact Mechanism in place, so that everything using it sees the
     * new value. The module cannot tell who uses it, so the application decides whether this is
     * allowed.
     */
    @Transactional
    open fun correct(id: UUID, address: NewPostalAddress) {

        require(postalAddressRepo.existsByPrimaryKey(id)) { "No postal address with id $id." }

        validate(address)

        postalAddressRepo.setFields(
            PostalAddressEntityUpdater.forPrimaryKey(id) {
                addressLine1(address.addressLine1)
                addressLine2(address.addressLine2)
                addressLine3(address.addressLine3)
            }
        )

        val boundaryIds = boundaryIdsFor(address)
        val current = currentPlacements(listOf(id))
        val placedIds = current.map { it.geographicBoundary }.toSet()

        current
            .filterNot { it.geographicBoundary in boundaryIds }
            .forEach { placement ->
                postalAddressBoundaryRepo.setFields(
                    PostalAddressBoundaryEntityUpdater.forPrimaryKey(placement.id) { thruDate(LocalDate.now()) }
                )
            }

        boundaryIds.filterNot { it in placedIds }.forEach { place(id, it) }

    }


    @Transactional(readOnly = true)
    open fun findById(id: UUID): PostalAddress? {

        return findAllByIds(listOf(id)).singleOrNull()

    }


    /** @return the postal addresses that have one of the given ids, in no particular order. */
    @Transactional(readOnly = true)
    open fun findAllByIds(ids: Collection<UUID>): List<PostalAddress> {

        if (ids.isEmpty()) return emptyList()

        val postalAddresses = postalAddressRepo.findAllBy(PostalAddressEntityFilters().id.`in`(ids))
        val placements = currentPlacements(ids)

        val boundaryById = if (placements.isEmpty()) {
            emptyMap()
        } else {
            geographicBoundaryRepo
                .findAllBy(GeographicBoundaryEntityFilters().id.`in`(placements.map { it.geographicBoundary }.distinct()))
                .associateBy { it.id }
        }

        val boundariesByAddress = placements.groupBy({ it.postalAddress }, { boundaryById.getValue(it.geographicBoundary) })

        return postalAddresses.map { postalAddress ->

            val boundaries = boundariesByAddress[postalAddress.id].orEmpty()

            PostalAddress(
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

    }


    private fun validate(address: NewPostalAddress) {

        require(address.addressLine1.isNotBlank()) { "The first street line is required." }

        val country = geographicBoundaryRepo.findByPrimaryKeyOrNull(address.countryId)
        require(country?.type == GeographicBoundaryType.COUNTRY) { "No country with id ${address.countryId}." }

        if (address.stateId != null) {
            val state = geographicBoundaryRepo.findByPrimaryKeyOrNull(address.stateId)
            require(state?.type == GeographicBoundaryType.STATE_OR_PROVINCE && state.withinId == address.countryId) {
                "No state with id ${address.stateId} in country ${address.countryId}."
            }
        }

    }


    /** The boundaries to place the address in, creating its city and postal code if they are new. */
    private fun boundaryIdsFor(address: NewPostalAddress): List<UUID> {

        // Always the city before the postal code, so that two saves cannot wait for each other.
        val cityId = findOrCreate(GeographicBoundaryType.CITY, address.stateId ?: address.countryId, address.city)
        val postalCodeId = findOrCreate(GeographicBoundaryType.POSTAL_CODE, address.countryId, address.postalCode)

        return listOfNotNull(address.countryId, address.stateId, cityId, postalCodeId)

    }


    private fun currentPlacements(postalAddressIds: Collection<UUID>): List<PostalAddressBoundaryEntity> {

        return postalAddressBoundaryRepo
            .findAllBy(PostalAddressBoundaryEntityFilters().postalAddress.`in`(postalAddressIds))
            .filter { it.thruDate == null }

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
