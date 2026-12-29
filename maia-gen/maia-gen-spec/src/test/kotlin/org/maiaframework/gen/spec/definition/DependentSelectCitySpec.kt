package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.builders.EntityDefBuilder
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.lang.FieldTypes


/**
 * A City whose form may offer a dependent select. Each one declares its own foreign keys and rules. The Region it may
 * refer to is split by its country. Declare a create or edit page in a subclass to have the form checked.
 */
internal open class DependentSelectCitySpec(
    selectableCountry: Boolean = true,
    init: EntityDefBuilder.(DependentSelectCitySpec) -> Unit
) : AbstractSpec(AppKey("Test")) {


    val country = entity("com.example", "Country", recordVersionHistory = false) {
        field("name", FieldTypes.string) { fieldDisplayName("Name") }
        refDtoFieldNames("name")
        if (selectableCountry) {
            selectable()
        }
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
        field("name", FieldTypes.string) {
            fieldDisplayName("Name")
            editableByUser()
        }
        init(this@DependentSelectCitySpec)
        crud {
            create { api {} }
            update { api {} }
        }
    }


    fun createField(name: String): AngularFormFieldDef =
        city.entityCrudApiDef!!.createApiDef!!.htmlFormFields.single { it.fieldName.value == name }


    fun editField(name: String): AngularFormFieldDef =
        city.entityCrudApiDef!!.updateApiDef!!.editHtmlFormFields.single { it.fieldName.value == name }


}
