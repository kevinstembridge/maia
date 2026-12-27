package org.maiaframework.showcase.subtype_link

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.common.entityvalidation.ConstraintKind
import java.util.UUID


/**
 * Seam: the generated Entity validator of an Entity whose Shared reference rule is on inherited, nullable foreign keys,
 * constructed directly with its own lookups.
 */
class SubtypeLinkLandmarkValidatorTest {


    private val australia = UUID.randomUUID()


    private val canada = UUID.randomUUID()


    private val ontario = UUID.randomUUID()


    private val validator = SubtypeLinkLandmarkValidator(
        countryExistsLookup = object : SubtypeLinkLandmarkCountryExistsLookup {
            override fun countryExists(country: UUID) = country in setOf(australia, canada)
        },
        regionExistsLookup = object : SubtypeLinkLandmarkRegionExistsLookup {
            override fun regionExists(region: UUID) = region == ontario
        },
        countryOfRegionLookup = object : SubtypeLinkLandmarkCountryOfRegionLookup {
            override fun countryOfRegion(region: UUID) = if (region == ontario) canada else null
        }
    )


    private fun violationsFor(country: UUID?, region: UUID?) =
        validator.validate(SubtypeLinkLandmarkEntity.newInstance(country = country, name = "CN Tower", region = region)).violations


    @Test
    fun `a rule on inherited foreign keys reports a region in another country`() {

        val violation = violationsFor(australia, ontario).single()

        assertThat(violation.code).isEqualTo(ConstraintKind.SAME_REFERENCE)
        assertThat(violation.field).isEqualTo("region")
        assertThat(violation.parameters).isEqualTo(mapOf("sharedField" to "country"))
        assertThat(violation.message).isEqualTo("Region must have the same Country")

    }


    @Test
    fun `a rule on inherited foreign keys accepts a region in the same country`() {

        assertThat(violationsFor(canada, ontario)).isEmpty()

    }


    @Test
    fun `the rule does not apply when the entity has no country`() {

        assertThat(violationsFor(country = null, region = ontario)).isEmpty()

    }


    @Test
    fun `the rule does not apply when the entity has no region`() {

        assertThat(violationsFor(australia, region = null)).isEmpty()
        assertThat(violationsFor(country = null, region = null)).isEmpty()

    }


}
