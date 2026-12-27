package org.maiaframework.gen.renderers

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.maiaframework.gen.renderers.CrudListenerTestSupport.singleKotlinFileIn
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityHierarchy
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.io.File

class EntityRendererTest {


    private fun render(description: String?, dir: File): String {

        val spec = object : AbstractSpec(AppKey("Test")) {
            val widget: EntityDef = entity("com.example", "Widget", recordVersionHistory = false) {
                description?.let { description(it) }
                field("name", FieldTypes.string)
            }
        }

        EntityRenderer(EntityHierarchy(spec.widget)).renderToDir(dir)
        return singleKotlinFileIn(dir)

    }


    @Test
    fun `the description is the KDoc of the entity class`(@TempDir dir: File) {

        assertThat(render("A thing that we sell.", dir)).contains(
            "\n\n\n/**\n * A thing that we sell.\n */\nclass WidgetEntity("
        )

    }


    @Test
    fun `there is no KDoc without a description`(@TempDir dir: File) {

        val source = render(null, dir)

        assertThat(source).contains("\n\n\nclass WidgetEntity(")
        assertThat(source).doesNotContain("/**")

    }


    @Test
    fun `every line of a multi-line description is in the KDoc`(@TempDir dir: File) {

        val description = """
            First line.

            Second line.
        """

        assertThat(render(description, dir)).contains(
            "/**\n * First line.\n *\n * Second line.\n */\nclass WidgetEntity("
        )

    }


    @Test
    fun `a line of the KDoc is wrapped between words at 100 characters`(@TempDir dir: File) {

        val exactly97 = "a".repeat(48) + " " + "b".repeat(48)

        assertThat(render("$exactly97 next\nown line", dir)).contains(
            "/**\n * $exactly97\n * next\n * own line\n */\nclass WidgetEntity("
        )

        assertThat(render("${exactly97}b next", dir)).contains(
            "/**\n * ${"a".repeat(48)}\n * ${"b".repeat(49)} next\n */\nclass WidgetEntity("
        )

    }


    @Test
    fun `a word too long for a line of the KDoc is left whole`(@TempDir dir: File) {

        val longWord = "x".repeat(120)

        assertThat(render("See $longWord there", dir)).contains(
            "/**\n * See\n * $longWord\n * there\n */\nclass WidgetEntity("
        )

    }


    @Test
    fun `comment delimiters in the description cannot break the KDoc`(@TempDir dir: File) {

        assertThat(render("Serves /api/* and */5 crons.", dir)).contains(
            "/**\n * Serves /api&#47;* and *&#47;5 crons.\n */\nclass WidgetEntity("
        )

    }


}
