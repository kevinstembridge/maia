package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.lang.FieldTypes


/** Which form fields are picked from the list of a Selectable Entity (ADR-0019). */
class SelectableForeignKeyFormFieldTest {


    private val spec = object : AbstractSpec(AppKey("Test")) {

        val country = entity("com.example", "Country", recordVersionHistory = false) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            refDtoFieldNames("name")
            selectable()
            crud { create { api {} } }
        }

        val person = entity("com.example", "Person", recordVersionHistory = false) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            refDtoFieldNames("name")
            crud { create { api {} } }
        }

        val region = entity("com.example", "Region", recordVersionHistory = false) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            foreignKey("country", country) { fieldDisplayName("Country") }
            refDtoFieldNames("name")
            selectable(by = "country")
            crud { create { api {} } }
        }

        val countryTypeahead = typeahead("com.example", "Country", country, sortFieldName = "name", searchTermFieldName = "name", indexVersion = 1) {
            idField("id", FieldTypes.uuid)
            field("name", FieldTypes.string)
        }

        val trip = entity("com.example", "Trip", recordVersionHistory = false) {
            foreignKey("destination", country) { fieldDisplayName("Destination") }
            foreignKey("origin", country) {
                fieldDisplayName("Origin")
                typeaheadField(countryTypeahead)
            }
            foreignKey("region", region) { fieldDisplayName("Region") }
            foreignKey("guide", person) { fieldDisplayName("Guide") }
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            crud { create { api {} } }
        }

    }


    @Test
    fun `a foreign key to a Selectable Entity is picked from its list`() {

        assertThat(formField("destination").selectOptionsDef!!.entityDef).isSameAs(spec.country)

    }


    @Test
    fun `a foreign key with its own typeahead keeps it`() {

        assertThat(formField("origin").isTypeahead).isTrue()
        assertThat(formField("origin").selectOptionsDef).isNull()

    }


    /** Its list cannot be loaded without knowing the country. See [DependentSelectCreateFormTest] for when it is known. */
    @Test
    fun `a foreign key to a split Selectable Entity is not picked from a list without a source field`() {

        assertThat(formField("region").selectOptionsDef).isNull()

    }


    @Test
    fun `any other field has no list`() {

        assertThat(formField("guide").selectOptionsDef).isNull()
        assertThat(formField("name").selectOptionsDef).isNull()

    }


    private fun formField(name: String): AngularFormFieldDef =
        spec.trip.entityCrudApiDef!!.createApiDef!!.htmlFormFields.single { it.fieldName.value == name }


}
