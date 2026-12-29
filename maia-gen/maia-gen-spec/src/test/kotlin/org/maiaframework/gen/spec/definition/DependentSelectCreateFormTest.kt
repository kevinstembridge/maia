package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.definition.builders.EntityDefBuilder


/**
 * Seam: the Spec. How a create form pairs a foreign key to a split Selectable Entity (ADR-0020) with the field that
 * decides which of its lists is offered, and which declarations are refused because they cannot be paired.
 */
class DependentSelectCreateFormTest {


    private class CitySpecWithCreatePage(init: EntityDefBuilder.(DependentSelectCitySpec) -> Unit) : DependentSelectCitySpec(init = init) {

        val cityCreatePage = entityCreatePage(city)

    }


    @Test
    fun `the source is the field that the Shared reference rule names`() {

        val spec = CitySpecWithCreatePage {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) { fieldDisplayName("Region") }
            sameReference("region", "country")
        }

        assertThat(spec.createField("region").selectOptionsDef!!.entityDef).isSameAs(spec.region)
        assertThat(spec.createField("region").selectSourceDef!!.fieldDef.classFieldName.value).isEqualTo("country")

    }


    @Test
    fun `another Shared reference rule on the field is not taken for the source`() {

        val spec = CitySpecWithCreatePage {
            foreignKey("climate", it.climate) { fieldDisplayName("Climate") }
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) { fieldDisplayName("Region") }
            sameReference("region", "climate")
            sameReference("region", "country")
        }

        assertThat(spec.createField("region").selectSourceDef!!.fieldDef.classFieldName.value).isEqualTo("country")

    }


    @Test
    fun `a typeahead declared on the field takes precedence, with or without the rule`() {

        val withRule = CitySpecWithCreatePage {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                typeaheadField(it.regionTypeahead)
            }
            sameReference("region", "country")
        }

        val withoutRule = CitySpecWithCreatePage {
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                typeaheadField(it.regionTypeahead)
            }
        }

        listOf(withRule, withoutRule).forEach { spec ->
            assertThat(spec.createField("region").isTypeahead).isTrue()
            assertThat(spec.createField("region").selectOptionsDef).isNull()
            assertThat(spec.createField("region").selectSourceDef).isNull()
        }

    }


    @Test
    fun `a create form with neither the rule nor a typeahead is refused`() {

        assertRejected("sameReference(\"region\", \"country\")") {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) { fieldDisplayName("Region") }
        }

    }


    @Test
    fun `a create form whose only rule on the field shares another reference is refused`() {

        assertRejected("sameReference(\"region\", \"country\")") {
            foreignKey("climate", it.climate) { fieldDisplayName("Climate") }
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) { fieldDisplayName("Region") }
            sameReference("region", "climate")
        }

    }


    @Test
    fun `a create form without the source field is refused`() {

        assertRejected("'country' is not on the form") {
            foreignKey("country", it.country) {
                fieldDisplayName("Country")
                notCreatableByUser()
            }
            foreignKey("region", it.region) { fieldDisplayName("Region") }
            sameReference("region", "country")
        }

    }


    @Test
    fun `a foreign key that no user can set needs no rule`() {

        val spec = CitySpecWithCreatePage {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                notCreatableByUser()
            }
        }

        assertThat(spec.cityCreatePage.createApiDef.htmlFormFields.map { it.fieldName.value }).containsExactlyInAnyOrder("name", "country")

    }


    @Test
    fun `an Entity without a create form needs no rule`() {

        val spec = DependentSelectCitySpec {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) { fieldDisplayName("Region") }
        }

        assertThat(spec.createField("region").selectOptionsDef).isNull()

    }


    private fun assertRejected(reason: String, init: EntityDefBuilder.(DependentSelectCitySpec) -> Unit) {

        assertThatThrownBy { CitySpecWithCreatePage(init) }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("City")
            .hasMessageContaining("'region'")
            .hasMessageContaining(reason)

    }


}
