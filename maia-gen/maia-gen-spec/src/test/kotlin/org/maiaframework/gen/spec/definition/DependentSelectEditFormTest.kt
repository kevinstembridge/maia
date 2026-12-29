package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.builders.EntityDefBuilder
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.lang.FieldTypes


/**
 * Seam: the Spec. How an edit form pairs a foreign key to a split Selectable Entity (ADR-0020) with the field that
 * decides which of its lists is offered, and which declarations are refused because they cannot be paired.
 */
class DependentSelectEditFormTest {


    /** Each City declares its own foreign keys and rules. The Region it may refer to is split by its country. */
    private open class CitySpec(
        selectableCountry: Boolean = true,
        init: EntityDefBuilder.(CitySpec) -> Unit
    ) : AbstractSpec(AppKey("Test")) {

        val country = entity("com.example", "Country", recordVersionHistory = false) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            refDtoFieldNames("name")
            if (selectableCountry) {
                selectable()
            }
            crud { create { api {} } }
        }

        val region = entity("com.example", "Region", recordVersionHistory = false) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            foreignKey("country", country) { fieldDisplayName("Country") }
            refDtoFieldNames("name")
            selectable(by = "country")
            crud { create { api {} } }
        }

        val regionTypeahead = typeahead("com.example", "Region", region, sortFieldName = "name", searchTermFieldName = "name", indexVersion = 1) {
            idField("id", FieldTypes.uuid)
            field("name", FieldTypes.string)
        }

        val city = entity("com.example", "City", recordVersionHistory = false, withEntityValidator = WithEntityValidator.TRUE) {
            field("name", FieldTypes.string) {
                fieldDisplayName("Name")
                editableByUser()
            }
            init(this@CitySpec)
            crud { update { api {} } }
        }

        fun editField(name: String): AngularFormFieldDef =
            city.entityCrudApiDef!!.updateApiDef!!.editHtmlFormFields.single { it.fieldName.value == name }

    }


    private class CitySpecWithEditPage(
        selectableCountry: Boolean = true,
        init: EntityDefBuilder.(CitySpec) -> Unit
    ) : CitySpec(selectableCountry, init) {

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
            assertThat(spec.editField("region").selectSourceFieldDef!!.classFieldName.value).isEqualTo("country")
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
            assertThat(spec.editField("region").selectSourceFieldDef).isNull()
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

        assertThat(spec.editField("region").selectSourceFieldDef!!.classFieldName.value).isEqualTo("country")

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

        val spec = CitySpec {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) {
                fieldDisplayName("Region")
                editableByUser()
            }
        }

        assertThat(spec.editField("region").selectOptionsDef).isNull()

    }


    private fun assertRejected(reason: String, selectableCountry: Boolean = true, init: EntityDefBuilder.(CitySpec) -> Unit) {

        assertThatThrownBy { CitySpecWithEditPage(selectableCountry, init) }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("City")
            .hasMessageContaining("'region'")
            .hasMessageContaining(reason)

    }


}
