package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.builders.IndexDefBuilder
import org.maiaframework.gen.spec.definition.lang.FieldTypes


class SubtypeLimitedIndexTest {


    private fun specWithIndexOnSubtype(init: IndexDefBuilder.() -> Unit) = object : AbstractSpec(AppKey("Test")) {

        val thing = entity("com.example", "Thing", recordVersionHistory = false) {
            isAbstract = true
            field("name", FieldTypes.string)
        }

        val subThing = entity("com.example", "SubThing", recordVersionHistory = false) {
            superclass(thing)
            typeDiscriminator("SUB")
            index(init)
        }

    }


    @Test
    fun `a Database Index limited to its own subtype must be unique`() {

        assertThatThrownBy {
            specWithIndexOnSubtype {
                indexName("sub_thing_name_key")
                withFieldAscending("name")
                whereOwnSubtype()
            }
        }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("SubThing")
            .hasMessageContaining("sub_thing_name_key")
            .hasMessageContaining("must be unique")

    }


    @Test
    fun `a Database Index limited to its own subtype must have an explicit name`() {

        assertThatThrownBy {
            specWithIndexOnSubtype {
                unique()
                withFieldAscending("name")
                whereOwnSubtype()
            }
        }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("SubThing")
            .hasMessageContaining("indexName")

    }


    @Test
    fun `a Database Index limited to its own subtype needs an entity with a type discriminator`() {

        assertThatThrownBy {
            object : AbstractSpec(AppKey("Test")) {

                val thing = entity("com.example", "Thing", recordVersionHistory = false) {
                    field("name", FieldTypes.string)
                    index {
                        unique()
                        indexName("thing_name_key")
                        withFieldAscending("name")
                        whereOwnSubtype()
                    }
                }

            }
        }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("Thing")
            .hasMessageContaining("thing_name_key")
            .hasMessageContaining("type discriminator")

    }


}
