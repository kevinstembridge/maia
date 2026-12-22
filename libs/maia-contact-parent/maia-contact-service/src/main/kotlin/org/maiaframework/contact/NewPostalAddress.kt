package org.maiaframework.contact

import java.util.UUID


/**
 * @param countryId the id of a Geographic Boundary of type country.
 * @param stateId the id of a state or province within that country.
 * @param city as typed. An existing city of the same name is reused.
 * @param postalCode as typed. An existing postal code of the same country is reused.
 */
data class NewPostalAddress(
    val addressLine1: String,
    val addressLine2: String? = null,
    val addressLine3: String? = null,
    val countryId: UUID,
    val stateId: UUID? = null,
    val city: String? = null,
    val postalCode: String? = null,
)
