package org.maiaframework.gen.spec

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.lang.FieldTypes

class ForeignKeySelfReferenceTest {


    @Test
    fun `a Self-reference is a nullable foreign key from the Entity to itself`() {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val area = entity("com.example", "Area", recordVersionHistory = false) {
                field("name", FieldTypes.string) { fieldDisplayName("Name") }
                foreignKeySelfReference("within")
            }

        }

        spec.modelDef

        val within = spec.area.findFieldByName("within")

        assertThat(within.foreignKeyFieldDef!!.foreignEntityDef).isSameAs(spec.area)
        assertThat(within.nullable).isTrue()
        assertThat(within.tableColumnName.value).isEqualTo("within_id")
        assertThat(within.fieldType.fqcn).isEqualTo(spec.area.findFieldByName("id").fieldType.fqcn)

    }


    @Test
    fun `a Self-reference takes the options of a foreign key`() {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val area = entity("com.example", "Area", recordVersionHistory = false) {
                foreignKeySelfReference("within", fieldDisplayName = "Lies Within") {
                    formPlaceholderText("Pick one")
                    editableByUser()
                    notCreatableByUser()
                    modifiableBySystem()
                    tableColumnName("parent_area_id")
                    constraintName("area_parent_fk")
                }
            }

        }

        val within = spec.area.findFieldByName("within")

        assertThat(within.classFieldDef.displayName?.value).isEqualTo("Lies Within")
        assertThat(within.classFieldDef.formPlaceholderText?.value).isEqualTo("Pick one")
        assertThat(within.classFieldDef.isEditableByUser.value).isTrue()
        assertThat(within.classFieldDef.isCreatableByUser.value).isFalse()
        assertThat(within.classFieldDef.isModifiableBySystem).isTrue()
        assertThat(within.tableColumnName.value).isEqualTo("parent_area_id")
        assertThat(within.foreignKeyFieldDef!!.constraintName).isEqualTo("area_parent_fk")

    }


    @Test
    fun `an Entity can declare more than one Self-reference`() {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val area = entity("com.example", "Area", recordVersionHistory = false) {
                foreignKeySelfReference("within")
                foreignKeySelfReference("replaces")
            }

        }

        spec.modelDef

        assertThat(spec.area.allForeignKeyEntityFieldDefs.map { it.tableColumnName.value })
            .containsExactlyInAnyOrder("within_id", "replaces_id")

    }

}
