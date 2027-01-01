package org.maiaframework.gen.renderers.ui

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.io.File


/**
 * Seam: the generated markup, as text. Applications style these class names, so renaming one is a breaking change
 * (docs/adr/0021). They are literals here on purpose.
 *
 * The title and the content get their classes from the page layout component in maia-ui.
 */
class PageStylingContractTest {


    @TempDir
    lateinit var tempDir: File


    private val spec = AirportSpec()


    @Test
    fun `the buttons of a detail page are in one container, before the content`() {

        val html = render(EntityDetailViewPageHtmlRenderer(spec.viewPage, blotterPageDef = null))

        assertThat(html.lines()[1]).isEqualTo("""    <div class="maia-page-actions">""")

        val actions = html.substringAfter("""<div class="maia-page-actions">""").substringBefore("\n    </div>")

        assertThat(actions).contains("aria-label=\"History\"", "aria-label=\"Edit\"")
        assertThat(html.substringAfter(actions)).contains("<app-airport-entity-detail-view").doesNotContain("<button")

    }


    @Test
    fun `the View button of a history page is in the same kind of container, before the content`() {

        val html = render(EntityHistoryBlotterPageHtmlRenderer(spec.airport.historyBlotterDef!!, spec.viewPage))

        assertThat(html.lines()[1]).isEqualTo("""    <div class="maia-page-actions">""")

        val actions = html.substringAfter("""<div class="maia-page-actions">""").substringBefore("\n    </div>")

        assertThat(actions).contains("aria-label=\"View\"")
        assertThat(html.substringAfter(actions)).contains("-history-blotter").doesNotContain("<button")

    }


    @Test
    fun `a page without buttons has no container for them`() {

        assertThat(render(EntityHistoryBlotterPageHtmlRenderer(spec.airport.historyBlotterDef!!, viewPageDef = null)))
            .doesNotContain("maia-page-actions")

    }


    private fun render(renderer: AbstractSourceFileRenderer): String {

        val dir = tempDir.resolve("${tempDir.list()!!.size}")

        renderer.renderToDir(dir)

        return dir.walkTopDown().single { it.isFile }.readText()

    }


    private class AirportSpec : AbstractSpec(AppKey("Test")) {

        val airport = entity("com.example", "Airport", recordVersionHistory = true) {
            field("name", FieldTypes.string) {
                fieldDisplayName("Name")
                editableByUser()
            }
            crud { update { api { } } }
        }

        val viewPage = entityViewPage(airport)

    }


}
