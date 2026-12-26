package org.maiaframework.gen.spec.definition

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.builders.IndexDefBuilder
import org.maiaframework.gen.spec.definition.lang.FieldTypes


class IndexNameClashTest {


    private class SiblingsSpec(first: IndexDefBuilder.() -> Unit, second: IndexDefBuilder.() -> Unit) : AbstractSpec(AppKey("Test")) {

        val thing = entity("com.example", "Thing", recordVersionHistory = false) {
            isAbstract = true
            field("name", FieldTypes.string)
        }

        val firstThing = entity("com.example", "FirstThing", recordVersionHistory = false) {
            superclass(thing)
            typeDiscriminator("FIRST")
            index(first)
        }

        val secondThing = entity("com.example", "SecondThing", recordVersionHistory = false) {
            superclass(thing)
            typeDiscriminator("SECOND")
            index(second)
        }

    }


    @Test
    fun `siblings may not give the same name to different Database Indexes`() {

        val limitedIndex: IndexDefBuilder.() -> Unit = {
            unique()
            indexName("thing_name_key")
            withFieldAscending("name")
            whereOwnSubtype()
        }

        assertThatThrownBy { SiblingsSpec(limitedIndex, limitedIndex).modelDef }
            .isInstanceOf(ModelDefinitionException::class.java)
            .hasMessageContaining("thing_name_key")
            .hasMessageContaining("FirstThing")
            .hasMessageContaining("SecondThing")

    }


    @Test
    fun `siblings may declare the same Database Index, which is created once`() {

        val sharedIndex: IndexDefBuilder.() -> Unit = {
            unique()
            indexName("thing_name_key")
            withFieldLowercased("name")
        }

        assertThat(SiblingsSpec(sharedIndex, sharedIndex).modelDef.rootEntityHierarchies).hasSize(1)

    }


}
