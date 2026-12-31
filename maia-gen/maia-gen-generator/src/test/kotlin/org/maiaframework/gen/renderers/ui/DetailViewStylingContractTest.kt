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
 */
class DetailViewStylingContractTest {


    @Test
    fun `the host has the classes of the component kind and the Entity`(@TempDir tempDir: File) {

        val component = render(EntityDetailViewComponentRenderer(ModelSeriesSpec().viewPage), tempDir)

        assertThat(component).contains("host: {class: 'maia-detail-view maia-detail-view--model-series'},")

    }


    @Test
    fun `each row has the class of its field, a label and a value`(@TempDir tempDir: File) {

        val html = render(EntityDetailViewContentHtmlRenderer(ModelSeriesSpec().viewPage), tempDir)

        assertThat(html)
            .contains(
                """
                |  <div class="maia-detail-row maia-detail-row--cruising-speed-in-knots">
                |    <div class="maia-detail-label">Cruising Speed</div>
                |    <div class="maia-detail-value">{{detailDto.cruisingSpeedInKnots}}</div>
                |  </div>
                |""".trimMargin()
            )
            .contains("""<div class="maia-detail-row maia-detail-row--engine-model">""")
            .contains("""<div class="maia-detail-row maia-detail-row--id">""")

    }


    @Test
    fun `rows are direct children of the host, so that an application can lay them out as a grid`(@TempDir tempDir: File) {

        val html = render(EntityDetailViewContentHtmlRenderer(ModelSeriesSpec().viewPage), tempDir)

        assertThat(html.lines().take(2)).containsExactly(
            "@if (detailDto$ | async; as detailDto) {",
            """  <div class="maia-detail-row maia-detail-row--name">"""
        )

    }


    @Test
    fun `the loading state has a class`(@TempDir tempDir: File) {

        val html = render(EntityDetailViewContentHtmlRenderer(ModelSeriesSpec().viewPage), tempDir)

        assertThat(html).contains("""<div class="maia-loading"><mat-spinner></mat-spinner></div>""")

    }


    @Test
    fun `read-only rows of a signal edit form have the classes of detail rows`(@TempDir tempDir: File) {

        val editPage = ModelSeriesSpec().editPage

        val html = render(EntityEditSignalFormHtmlRenderer(editPage.updateApiDef), tempDir)

        assertReadOnlyRow(html)

    }


    @Test
    fun `read-only rows of a reactive edit form have the classes of detail rows`(@TempDir tempDir: File) {

        val editPage = ModelSeriesSpec().editPage

        val html = render(EntityEditReactiveFormHtmlRenderer(editPage.updateApiDef), tempDir)

        assertReadOnlyRow(html)

    }


    @Test
    fun `nothing is left of the old names`(@TempDir tempDir: File) {

        val spec = ModelSeriesSpec()

        val sources = listOf(
            EntityDetailViewComponentRenderer(spec.viewPage),
            EntityDetailViewContentHtmlRenderer(spec.viewPage),
            EntityEditSignalFormHtmlRenderer(spec.editPage.updateApiDef),
            EntityEditReactiveFormHtmlRenderer(spec.editPage.updateApiDef),
        ).mapIndexed { index, renderer -> render(renderer, tempDir.resolve("$index")) }

        assertThat(sources).allSatisfy { source ->
            assertThat(source).doesNotContainPattern("""["' ](entity-detail-view|detail-(row|label|value))["' ]""")
        }

    }


    private fun assertReadOnlyRow(html: String) {

        assertThat(html)
            .contains("""<div class="maia-detail-row maia-detail-row--cruising-speed-in-knots">""")
            .contains("""<span class="maia-detail-label">Cruising Speed</span>""")
            .contains("""<span class="maia-detail-value">""")

    }


    private fun render(renderer: AbstractSourceFileRenderer, dir: File): String {

        renderer.renderToDir(dir)

        return dir.walkTopDown().single { it.isFile }.readText()

    }


    private class ModelSeriesSpec : AbstractSpec(AppKey("Test")) {

        val engineModel = entity("com.example", "EngineModel", recordVersionHistory = false) {
            refDtoFieldNames(displayNameFieldName = "name")
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
        }

        val modelSeries = entity("com.example", "ModelSeries", recordVersionHistory = false) {
            field("name", FieldTypes.string) {
                fieldDisplayName("Name")
                editableByUser()
            }
            field("cruisingSpeedInKnots", FieldTypes.int) { fieldDisplayName("Cruising Speed") }
            foreignKey("engineModel", engineModel) { fieldDisplayName("Engine Model") }
            crud { update { api { } } }
        }

        val viewPage = entityViewPage(modelSeries)

        val editPage = entityEditPage(modelSeries)

    }


}
