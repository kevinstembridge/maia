package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.builders.IndexDefBuilder
import org.maiaframework.gen.spec.definition.lang.FieldTypes


class LowercasedIndexTest {


    private fun specWithIndex(init: IndexDefBuilder.() -> Unit) = object : AbstractSpec(AppKey("Test")) {

        val thing = entity("com.example", "Thing", recordVersionHistory = false) {
            field("name", FieldTypes.string)
            field("count", FieldTypes.int)
            index(init)
        }

    }


    @Test
    fun `a lowercased index must be unique`() {

        assertThatThrownBy {
            specWithIndex {
                indexName("thing_name_key")
                withFieldLowercased("name")
            }
        }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("Thing")
            .hasMessageContaining("thing_name_key")
            .hasMessageContaining("unique")

    }


    @Test
    fun `a lowercased index must have an explicit name`() {

        assertThatThrownBy {
            specWithIndex {
                unique()
                withFieldLowercased("name")
            }
        }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("Thing")
            .hasMessageContaining("indexName")

    }


    @Test
    fun `lowercasing a field that does not exist names the field`() {

        assertThatThrownBy {
            specWithIndex {
                unique()
                indexName("thing_name_key")
                withFieldLowercased("nmae")
            }
        }
            .hasMessageContaining("Thing")
            .hasMessageContaining("nmae")
            .hasMessageContaining("do not exist")

    }


    @Test
    fun `a lowercased field must be text`() {

        assertThatThrownBy {
            specWithIndex {
                unique()
                indexName("thing_count_key")
                withFieldLowercased("count")
            }
        }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("Thing")
            .hasMessageContaining("count")
            .hasMessageContaining("text")

    }


    @Test
    fun `two indexes that would generate the same lookup names are rejected`() {

        assertThatThrownBy {
            object : AbstractSpec(AppKey("Test")) {

                val thing = entity("com.example", "Thing", recordVersionHistory = false) {
                    field("name", FieldTypes.string)
                    field("code", FieldTypes.string)
                    index {
                        unique()
                        indexName("thing_name_code_key")
                        withFieldLowercased("name")
                        withFieldAscending("code")
                    }
                    index {
                        unique()
                        indexName("thing_name_code_2_key")
                        withFieldAscending("name")
                        withFieldLowercased("code")
                    }
                }

            }
        }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("Thing")
            .hasMessageContaining("thing_name_code_key")
            .hasMessageContaining("thing_name_code_2_key")
            .hasMessageContaining("NameAndCodeIgnoreCase")

    }


}
