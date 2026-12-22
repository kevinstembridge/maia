package org.maiaframework.contact

import java.util.UUID


/** @param countryId the id of a Geographic Boundary of type country. */
data class NewPostalAddress(
    val addressLine1: String,
    val addressLine2: String? = null,
    val addressLine3: String? = null,
    val countryId: UUID,
)
