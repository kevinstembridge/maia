package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.builders.IndexDefBuilder
import org.maiaframework.gen.spec.definition.lang.FieldTypes


class PartialIndexTest {


    private fun specWithIndex(init: IndexDefBuilder.() -> Unit) = object : AbstractSpec(AppKey("Test")) {

        val colourDef = enumDef("com.example.Colour") {
            value("RED")
            value("BLUE")
        }

        val thing = entity("com.example", "Thing", recordVersionHistory = false) {
            field("name", FieldTypes.string)
            field("colour", FieldTypes.enum(colourDef))
            index(init)
        }

    }


    private fun assertSpecError(vararg messageParts: String, init: IndexDefBuilder.() -> Unit) {

        val assertion = assertThatThrownBy { specWithIndex(init) }.isInstanceOf(ModelDefinitionException::class.java)

        (listOf("Thing") + messageParts).forEach { assertion.hasMessageContaining(it) }

    }


    @Test
    fun `a partial index must be unique`() {

        assertSpecError("thing_name_key", "unique") {
            indexName("thing_name_key")
            withFieldAscending("colour")
            withFieldAscending("name")
            whereFieldIn("colour", "RED")
        }

    }


    @Test
    fun `a partial index must have an explicit name`() {

        assertSpecError("indexName") {
            unique()
            withFieldAscending("colour")
            whereFieldIn("colour", "RED")
        }

    }


    @Test
    fun `the condition field must exist`() {

        assertSpecError("thing_name_key", "colur") {
            unique()
            indexName("thing_name_key")
            withFieldAscending("name")
            whereFieldIn("colur", "RED")
        }

    }


    @Test
    fun `the condition field must be an enum`() {

        assertSpecError("thing_name_key", "name", "enum") {
            unique()
            indexName("thing_name_key")
            withFieldAscending("name")
            whereFieldIn("name", "RED")
        }

    }


    @Test
    fun `each condition value must be a constant of the enum`() {

        assertSpecError("thing_name_key", "GREEN", "Colour") {
            unique()
            indexName("thing_name_key")
            withFieldAscending("colour")
            whereFieldIn("colour", "RED", "GREEN")
        }

    }


    @Test
    fun `a condition needs at least one value`() {

        assertSpecError("thing_name_key", "value") {
            unique()
            indexName("thing_name_key")
            withFieldAscending("colour")
            whereFieldIn("colour")
        }

    }


    @Test
    fun `an index has at most one condition`() {

        assertSpecError("thing_name_key", "one condition") {
            unique()
            indexName("thing_name_key")
            withFieldAscending("colour")
            whereFieldIn("colour", "RED")
            whereFieldIn("colour", "BLUE")
        }

    }


    @Test
    fun `the condition field must be one of the index fields`() {

        assertSpecError("thing_name_key", "colour", "withFieldAscending") {
            unique()
            indexName("thing_name_key")
            withFieldAscending("name")
            whereFieldIn("colour", "RED")
        }

    }


}
