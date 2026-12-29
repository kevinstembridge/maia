package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.definition.builders.EntityDefBuilder


/**
 * Seam: the Spec. How an edit form pairs a foreign key to a split Selectable Entity (ADR-0020) with the field that
 * decides which of its lists is offered, and which declarations are refused because they cannot be paired.
 */
class DependentSelectEditFormTest {


    private class CitySpecWithEditPage(
        selectableCountry: Boolean = true,
        init: EntityDefBuilder.(DependentSelectCitySpec) -> Unit
    ) : DependentSelectCitySpec(selectableCountry, init) {

        val cityEditPage = entityEditPage(city)

    }


    @Test
    fun `the source is the field that the Shared reference rule names, whether or not it can be edited`() {

        val readOnlySource = CitySpecWithEditPage {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                editableByUser()
            }
            sameReference("region", "country")
        }

        val editableSource = CitySpecWithEditPage {
            foreignKey("country", it.country) {
                fieldDisplayName("Country")
                editableByUser()
            }
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                editableByUser()
            }
            sameReference("region", "country")
        }

        listOf(readOnlySource, editableSource).forEach { spec ->
            assertThat(spec.editField("region").selectOptionsDef!!.entityDef).isSameAs(spec.region)
            assertThat(spec.editField("region").selectSourceDef!!.fieldDef.classFieldName.value).isEqualTo("country")
        }

    }


    @Test
    fun `a typeahead declared on the field takes precedence, with or without the rule`() {

        val withRule = CitySpecWithEditPage {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                editableByUser()
                typeaheadField(it.regionTypeahead)
            }
            sameReference("region", "country")
        }

        val withoutRule = CitySpecWithEditPage {
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                editableByUser()
                typeaheadField(it.regionTypeahead)
            }
        }

        listOf(withRule, withoutRule).forEach { spec ->
            assertThat(spec.editField("region").isTypeahead).isTrue()
            assertThat(spec.editField("region").selectOptionsDef).isNull()
            assertThat(spec.editField("region").selectSourceDef).isNull()
        }

    }


    @Test
    fun `an edit form with neither the rule nor a typeahead is refused`() {

        assertRejected("sameReference(\"region\", \"country\")") {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                editableByUser()
            }
        }

    }


    /** The form shows such a source as a text box, which it does not fill with the record's current value. */
    @Test
    fun `an edit form that does not load the value of an editable source is refused`() {

        assertRejected("the value of 'country' is not available to the form", selectableCountry = false) {
            foreignKey("country", it.country) {
                fieldDisplayName("Country")
                editableByUser()
            }
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                editableByUser()
            }
            sameReference("region", "country")
        }

    }


    @Test
    fun `a read-only source needs no list of its own`() {

        val spec = CitySpecWithEditPage(selectableCountry = false) {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                editableByUser()
            }
            sameReference("region", "country")
        }

        assertThat(spec.editField("region").selectSourceDef!!.fieldDef.classFieldName.value).isEqualTo("country")

    }


    @Test
    fun `a foreign key that no user can edit needs no rule`() {

        val spec = CitySpecWithEditPage {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) { fieldDisplayName("Region") }
        }

        assertThat(spec.cityEditPage.updateApiDef.htmlFormFields.map { it.fieldName.value }).containsExactly("name")

    }


    @Test
    fun `an Entity without an edit form needs no rule`() {

        val spec = DependentSelectCitySpec {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                editableByUser()
            }
        }

        assertThat(spec.editField("region").selectOptionsDef).isNull()

    }


    private fun assertRejected(reason: String, selectableCountry: Boolean = true, init: EntityDefBuilder.(DependentSelectCitySpec) -> Unit) {

        assertThatThrownBy { CitySpecWithEditPage(selectableCountry, init) }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("City")
            .hasMessageContaining("'region'")
            .hasMessageContaining(reason)

    }


}
