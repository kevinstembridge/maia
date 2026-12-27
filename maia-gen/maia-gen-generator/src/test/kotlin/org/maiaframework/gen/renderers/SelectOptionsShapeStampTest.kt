package org.maiaframework.gen.renderers

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.lang.FieldTypes


/** The stamp that decides whether a list filled by another version of the application can be kept (ADR-0019). */
class SelectOptionsShapeStampTest {


    private class ThingSpec(displayName: String, shortcode: String?) : AbstractSpec(AppKey("Test")) {

        val thing = entity("com.example", "Thing", recordVersionHistory = false) {
            listOf("name", "title", "code", "alias").forEach { field(it, FieldTypes.string) { fieldDisplayName(it) } }
            refDtoFieldNames(displayName, shortcodeFieldName = shortcode)
            selectable()
            crud {}
        }

    }


    private fun stamp(displayName: String, shortcode: String?): String {

        return shapeStampOf(ThingSpec(displayName, shortcode).thing.selectOptionsDef!!)

    }


    @Test
    fun `the stamp stays the same while the Entity ref fields do`() {

        assertThat(stamp("name", "code")).isEqualTo(stamp("name", "code"))

    }


    @Test
    fun `the stamp changes when another field supplies the display name`() {

        assertThat(stamp("title", "code")).isNotEqualTo(stamp("name", "code"))

    }


    @Test
    fun `the stamp changes when another field supplies the shortcode`() {

        assertThat(stamp("name", "alias")).isNotEqualTo(stamp("name", "code"))

    }


}
