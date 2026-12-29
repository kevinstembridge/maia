package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.builders.EntityDefBuilder
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.lang.FieldTypes


/**
 * Seam: the Spec. How a create form pairs a foreign key to a split Selectable Entity (ADR-0020) with the field that
 * decides which of its lists is offered, and which declarations are refused because they cannot be paired.
 */
class DependentSelectCreateFormTest {


    /** Each City declares its own foreign keys and rules. The Region it may refer to is split by its country. */
    private open class CitySpec(init: EntityDefBuilder.(CitySpec) -> Unit) : AbstractSpec(AppKey("Test")) {

        val country = entity("com.example", "Country", recordVersionHistory = false) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            refDtoFieldNames("name")
            selectable()
            crud { create { api {} } }
        }

        val climate = entity("com.example", "Climate", recordVersionHistory = false) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
        }

        val region = entity("com.example", "Region", recordVersionHistory = false) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            foreignKey("country", country) { fieldDisplayName("Country") }
            foreignKey("climate", climate) { fieldDisplayName("Climate") }
            refDtoFieldNames("name")
            selectable(by = "country")
            crud { create { api {} } }
        }

        val regionTypeahead = typeahead("com.example", "Region", region, sortFieldName = "name", searchTermFieldName = "name", indexVersion = 1) {
            idField("id", FieldTypes.uuid)
            field("name", FieldTypes.string)
        }

        val city = entity("com.example", "City", recordVersionHistory = false, withEntityValidator = WithEntityValidator.TRUE) {
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            init(this@CitySpec)
            crud { create { api {} } }
        }

        fun createField(name: String): AngularFormFieldDef =
            city.entityCrudApiDef!!.createApiDef!!.htmlFormFields.single { it.fieldName.value == name }

    }


    private class CitySpecWithCreatePage(init: EntityDefBuilder.(CitySpec) -> Unit) : CitySpec(init) {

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
        assertThat(spec.createField("region").selectSourceFieldDef!!.classFieldName.value).isEqualTo("country")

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

        assertThat(spec.createField("region").selectSourceFieldDef!!.classFieldName.value).isEqualTo("country")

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
            assertThat(spec.createField("region").selectSourceFieldDef).isNull()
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

        val spec = CitySpec {
            foreignKey("country", it.country) { fieldDisplayName("Country") }
            foreignKey("region", it.region) { fieldDisplayName("Region") }
        }

        assertThat(spec.createField("region").selectOptionsDef).isNull()

    }


    private fun assertRejected(reason: String, init: EntityDefBuilder.(CitySpec) -> Unit) {

        assertThatThrownBy { CitySpecWithCreatePage(init) }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("City")
            .hasMessageContaining("'region'")
            .hasMessageContaining(reason)

    }


}
