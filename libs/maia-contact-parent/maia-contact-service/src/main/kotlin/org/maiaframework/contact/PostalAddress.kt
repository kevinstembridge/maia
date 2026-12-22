package org.maiaframework.contact

import java.util.UUID


/** A postal address together with the Geographic Boundaries it is placed in. */
data class PostalAddress(
    val id: UUID,
    val addressLine1: String,
    val addressLine2: String?,
    val addressLine3: String?,
    val country: GeographicBoundaryEntity,
    val state: GeographicBoundaryEntity?,
    val city: GeographicBoundaryEntity?,
    val postalCode: GeographicBoundaryEntity?,
)
