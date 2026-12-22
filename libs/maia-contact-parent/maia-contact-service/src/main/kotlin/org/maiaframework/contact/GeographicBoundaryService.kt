package org.maiaframework.contact

import org.springframework.transaction.annotation.Transactional
import java.text.Collator
import java.util.Locale
import java.util.UUID


/** Lists the preloaded Geographic Boundaries that an address is chosen from. */
open class GeographicBoundaryService(
    private val geographicBoundaryRepo: GeographicBoundaryRepo,
) {


    /** @return every country, ordered by name. */
    @Transactional(readOnly = true)
    open fun findCountries(): List<GeographicBoundaryEntity> {

        return geographicBoundaryRepo
            .findAllBy(GeographicBoundaryEntityFilters().type.eq(GeographicBoundaryType.COUNTRY))
            .sortedByName()

    }


    /** @return the states and provinces of a country, ordered by name. Empty if it has none. */
    @Transactional(readOnly = true)
    open fun findStates(countryId: UUID): List<GeographicBoundaryEntity> {

        val filters = GeographicBoundaryEntityFilters()

        return geographicBoundaryRepo
            .findAllBy(
                filters.and(
                    filters.type.eq(GeographicBoundaryType.STATE_OR_PROVINCE),
                    filters.withinId.eq(countryId),
                )
            )
            .sortedByName()

    }


    private fun List<GeographicBoundaryEntity>.sortedByName(): List<GeographicBoundaryEntity> {

        val collator = Collator.getInstance(Locale.ENGLISH)

        return sortedWith(compareBy(collator) { it.name })

    }


}
