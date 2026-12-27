package org.maiaframework.showcase.subtype_link

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.common.entityvalidation.ConstraintKind
import java.util.UUID


/**
 * Seam: the generated Entity validator of an Entity with a Shared reference rule, constructed directly with its own
 * lookups as a batch Job would, asserted through the returned ValidationResult.
 */
class SubtypeLinkCityValidatorTest {


    private val australia = UUID.randomUUID()


    private val canada = UUID.randomUUID()


    private val ontario = UUID.randomUUID()


    private val regionWithoutCountry = UUID.randomUUID()


    private val countries = setOf(australia, canada)


    private val countriesByRegion = mapOf(ontario to canada, regionWithoutCountry to null)


    private val validator = SubtypeLinkCityValidator(
        countryAndRegionAndNameIgnoreCaseLookup = object : SubtypeLinkCityCountryAndRegionAndNameIgnoreCaseLookup {
            override fun isTaken(country: UUID, region: UUID?, name: String, excludingPrimaryKey: UUID?) = false
        },
        countryExistsLookup = object : SubtypeLinkCityCountryExistsLookup {
            override fun countryExists(country: UUID) = country in countries
        },
        regionExistsLookup = object : SubtypeLinkCityRegionExistsLookup {
            override fun regionExists(region: UUID) = region in countriesByRegion
        },
        countryOfRegionLookup = object : SubtypeLinkCityCountryOfRegionLookup {
            override fun countryOfRegion(region: UUID) = countriesByRegion[region]
        }
    )


    private fun violationsFor(country: UUID, region: UUID?) =
        validator.validate(SubtypeLinkCityEntity.newInstance(country = country, name = "Ottawa", region = region)).violations


    @Test
    fun `a region in another country is a field-level SAME_REFERENCE violation, returned rather than thrown`() {

        val violation = violationsFor(australia, ontario).single()

        assertThat(violation.code).isEqualTo(ConstraintKind.SAME_REFERENCE)
        assertThat(violation.field).isEqualTo("region")
        assertThat(violation.parameters).isEqualTo(mapOf("sharedField" to "country"))
        assertThat(violation.message).isEqualTo("Region must have the same Country")

    }


    @Test
    fun `a region in the same country, or no region, is valid`() {

        assertThat(violationsFor(canada, ontario)).isEmpty()
        assertThat(violationsFor(canada, region = null)).isEmpty()

    }


    @Test
    fun `the rule does not apply when the region has no country`() {

        assertThat(violationsFor(australia, regionWithoutCountry)).isEmpty()

    }


    @Test
    fun `a missing region or country is reported only as FOREIGN_KEY`() {

        assertThat(violationsFor(australia, UUID.randomUUID()).map { it.code to it.field })
            .containsExactly(ConstraintKind.FOREIGN_KEY to "region")
        assertThat(violationsFor(UUID.randomUUID(), ontario).map { it.code to it.field })
            .containsExactly(ConstraintKind.FOREIGN_KEY to "country")

    }


}
