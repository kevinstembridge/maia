package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.builders.IndexDefBuilder
import org.maiaframework.gen.spec.definition.lang.FieldTypes


class NullsEqualIndexTest {


    private fun specWithIndex(init: IndexDefBuilder.() -> Unit) = object : AbstractSpec(AppKey("Test")) {

        val thing = entity("com.example", "Thing", recordVersionHistory = false) {
            field("name", FieldTypes.string)
            field("region", FieldTypes.string) { nullable() }
            index(init)
        }

    }


    private fun assertSpecError(vararg messageParts: String, init: IndexDefBuilder.() -> Unit) {

        val assertion = assertThatThrownBy { specWithIndex(init) }.isInstanceOf(ModelDefinitionException::class.java)

        (listOf("Thing") + messageParts).forEach { assertion.hasMessageContaining(it) }

    }


    @Test
    fun `a Database Index that treats nulls as equal must be unique`() {

        assertSpecError("thing_region_key", "must be unique") {
            indexName("thing_region_key")
            withFieldAscending("region")
            nullsEqual()
        }

    }


    @Test
    fun `a Database Index that treats nulls as equal must have an explicit name`() {

        assertSpecError("indexName") {
            unique()
            withFieldAscending("region")
            nullsEqual()
        }

    }


    @Test
    fun `a Database Index that treats nulls as equal must have a nullable field`() {

        assertSpecError("thing_name_key", "nullable") {
            unique()
            indexName("thing_name_key")
            withFieldAscending("name")
            nullsEqual()
        }

    }


}
