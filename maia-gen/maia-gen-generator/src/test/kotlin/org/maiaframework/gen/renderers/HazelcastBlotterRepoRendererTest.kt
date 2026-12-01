package org.maiaframework.gen.renderers

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.BlotterDef
import org.maiaframework.gen.spec.definition.SearchableDtoDef
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.io.File


class HazelcastBlotterRepoRendererTest {


    /** Declares a Hazelcast-backed Searchable DTO over three fields, with a Blotter that shows [columns] of them. */
    private class BlotterSpec(columns: List<String>, extraSearchableField: Boolean = false, baseName: String = "WidgetHz") : AbstractSpec(AppKey("Test")) {

        val widget = entity("com.example", "Widget") {
            field("title", FieldTypes.string)
            field("quantity", FieldTypes.int)
            field("colour", FieldTypes.string)
            crud {}
        }

        val widgetHzDto: SearchableDtoDef = searchableDto(baseName = baseName, entityDef = widget) {
            hazelcastEnabled()
            field("title")
            field("quantity")
            if (extraSearchableField) {
                field("colour")
            }
        }

        val widgetHzBlotter: BlotterDef = blotter(widgetHzDto) {
            columns.forEach { columnFromDto(it) }
        }

    }


    @Test
    fun `the shape stamp changes when a Blotter column is added`(@TempDir dir: File) {

        val titleOnly = shapeStampOf(BlotterSpec(listOf("title")), File(dir, "a"))
        val titleAndQuantity = shapeStampOf(BlotterSpec(listOf("title", "quantity")), File(dir, "b"))

        assertThat(titleAndQuantity).isNotEqualTo(titleOnly)

    }


    @Test
    fun `the shape stamp ignores Searchable DTO fields that the Blotter does not show`(@TempDir dir: File) {

        val withoutColour = shapeStampOf(BlotterSpec(listOf("title", "quantity")), File(dir, "a"))
        val withColour = shapeStampOf(BlotterSpec(listOf("title", "quantity"), extraSearchableField = true), File(dir, "b"))

        assertThat(withColour).isEqualTo(withoutColour)

    }


    @Test
    fun `the shape stamp changes when only the row DTO name changes`(@TempDir dir: File) {

        val widget = shapeStampOf(BlotterSpec(listOf("title")), File(dir, "a"))
        val renamed = shapeStampOf(BlotterSpec(listOf("title"), baseName = "GadgetHz"), File(dir, "b"))

        assertThat(renamed).isNotEqualTo(widget)

    }


    private fun shapeStampOf(spec: BlotterSpec, dir: File): String {

        HazelcastBlotterRepoRenderer(spec.widgetHzDto, spec.widgetHzBlotter.searchDtoDef).renderToDir(dir)

        val source = dir.walkTopDown().single { it.isFile && it.extension == "kt" }.readText()

        return Regex("""const val SHAPE_STAMP = "([0-9a-f]+)"""").find(source)?.groupValues?.get(1)
            ?: throw AssertionError("No SHAPE_STAMP found in the rendered repo:\n$source")

    }


}
