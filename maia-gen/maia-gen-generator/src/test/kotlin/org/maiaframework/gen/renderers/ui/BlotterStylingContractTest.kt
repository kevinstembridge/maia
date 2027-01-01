package org.maiaframework.gen.renderers.ui

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AgGridCellRendererDefs
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.BlotterDef
import org.maiaframework.gen.spec.definition.flags.SearchModelType
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.io.File


/**
 * Seam: the generated markup, as text. Applications style these class names, so renaming one is a breaking change
 * (docs/adr/0021). They are literals here on purpose.
 */
class BlotterStylingContractTest {


    @TempDir
    lateinit var tempDir: File


    private val spec = RunwaySpec()


    private val historyBlotterDef = spec.runway.historyBlotterDef!!


    @Test
    fun `every blotter has its classes on the host, and no styles`() {

        assertThat(render(agGridComponent(spec.serverSideBlotter)))
            .contains("    host: {class: 'maia-blotter maia-blotter--runway-overview'},\n")

        assertThat(render(agGridComponent(spec.clientSideBlotter)))
            .contains("    host: {class: 'maia-blotter maia-blotter--runway-hz'},\n")

        assertThat(render(EntityHistoryBlotterComponentRenderer(historyBlotterDef)))
            .contains("    host: {class: 'maia-blotter maia-blotter--runway-history'},\n")

        assertThat(render(TimelineBlotterComponentRenderer(spec.timelineBlotter)))
            .contains("    host: {class: 'maia-blotter maia-blotter--runway-timeline'},\n")

        assertThat(render(BlotterComponentRenderer(spec.materialTableBlotter)))
            .contains("  host: {class: 'maia-blotter maia-blotter--runway-table'},\n")

        assertThat(allComponents()).allSatisfy { assertThat(it).doesNotContain("styles:", "styleUrl") }

    }


    @Test
    fun `every AG Grid blotter has the grid class on the grid, whose theme comes from the component`() {

        val blotters = listOf(
            AgGridBlotterHtmlRenderer(spec.serverSideBlotter),
            AgGridBlotterHtmlRenderer(spec.clientSideBlotter),
            EntityHistoryBlotterHtmlRenderer(historyBlotterDef),
            TimelineBlotterHtmlRenderer(spec.timelineBlotter),
        ).map(::render)

        assertThat(blotters).allSatisfy { html ->
            assertThat(html)
                .contains("<ag-grid-angular\n    class=\"maia-blotter-grid\"\n")
                .contains("[theme]=\"agGridTheme\"")
        }

    }


    @Test
    fun `the toolbar of a server-side blotter is there only if the user may add a record`() {

        assertThat(render(AgGridBlotterHtmlRenderer(spec.serverSideBlotter))).startsWith(
            """
            |@if (addButtonVisible) {
            |    <div class="maia-blotter-toolbar">
            |        <button (click)="onAddButtonClicked()" mat-flat-button>Add</button>
            |    </div>
            |}
            |""".trimMargin()
        )

        assertThat(render(AgGridBlotterHtmlRenderer(spec.blotterWithoutButtons))).startsWith("<ag-grid-angular")

    }


    @Test
    fun `a client-side blotter has all its buttons in one toolbar, and its load error has a class`() {

        val html = render(AgGridBlotterHtmlRenderer(spec.clientSideBlotter))

        val toolbar = html.substringAfter("<div class=\"maia-blotter-toolbar\">").substringBefore("\n</div>")

        assertThat(toolbar).contains("onAddButtonClicked()", "data-testid=\"refresh-button\"")
        assertThat(html.substringAfter(toolbar))
            .doesNotContain("<button")
            .contains("""<div class="maia-blotter-error" role="alert" data-testid="blotter-load-error">""")

    }


    @Test
    fun `a Material table blotter has classes for the toolbar, the table, the actions and the clickable rows`() {

        assertThat(render(BlotterHtmlRenderer(spec.materialTableBlotter)))
            .contains("<div class=\"maia-blotter-toolbar\">")
            .contains("<table mat-table class=\"maia-blotter-table\"")
            .contains("class=\"maia-blotter-action\">rate_review</mat-icon>")
            .contains("<tr mat-row class=\"maia-blotter-clickable-row\"")

        assertThat(render(BlotterHtmlRenderer(spec.materialTableBlotterWithoutClickableRows)))
            .contains("<tr mat-row ")
            .doesNotContain("maia-blotter-clickable-row")

    }


    @Test
    fun `no blotter has inline styles, colours or classes outside the contract`() {

        val blotters = listOf(
            AgGridBlotterHtmlRenderer(spec.serverSideBlotter),
            AgGridBlotterHtmlRenderer(spec.clientSideBlotter),
            EntityHistoryBlotterHtmlRenderer(historyBlotterDef),
            TimelineBlotterHtmlRenderer(spec.timelineBlotter),
            BlotterHtmlRenderer(spec.materialTableBlotter),
        ).map(::render)

        assertThat(blotters).allSatisfy { html ->

            assertThat(html).doesNotContain("style=", "color=")

            val classes = Regex("class=\"([^\"]*)\"").findAll(html).flatMap { it.groupValues[1].split(" ") }.toList()
            assertThat(classes).isNotEmpty.allSatisfy { assertThat(it).startsWith("maia-") }

        }

    }


    private fun allComponents(): List<String> = listOf(
        agGridComponent(spec.serverSideBlotter),
        agGridComponent(spec.clientSideBlotter),
        EntityHistoryBlotterComponentRenderer(historyBlotterDef),
        TimelineBlotterComponentRenderer(spec.timelineBlotter),
        BlotterComponentRenderer(spec.materialTableBlotter),
    ).map(::render)


    private fun agGridComponent(blotterDef: BlotterDef) =
        AgGridBlotterComponentRenderer(blotterDef, null, null, null, false, null)


    private fun render(renderer: AbstractSourceFileRenderer): String {

        val dir = tempDir.resolve("${tempDir.list()!!.size}")

        renderer.renderToDir(dir)

        return dir.walkTopDown().single { it.isFile }.readText()

    }


    private class RunwaySpec : AbstractSpec(AppKey("Test")) {

        val runway = entity("com.example", "Runway", recordVersionHistory = true) {
            field("name", FieldTypes.string) {
                fieldDisplayName("Name")
                editableByUser()
            }
            crud { create { api { } } }
        }

        val createPage = entityCreatePage(runway)

        val overviewDto = searchableDto(baseName = "RunwayOverview", entityDef = runway) { field("name") }

        val serverSideBlotter = blotter(overviewDto, entityCreatePageDef = createPage) { columnFromDto("name") }

        val plainDto = searchableDto(baseName = "RunwayPlain", entityDef = runway) { field("name") }

        val blotterWithoutButtons = blotter(plainDto) { columnFromDto("name") }

        val hazelcastDto = searchableDto(baseName = "RunwayHz", entityDef = runway) {
            hazelcastEnabled()
            field("name")
        }

        val clientSideBlotter = blotter(hazelcastDto, entityCreatePageDef = createPage) { columnFromDto("name") }

        val tableDto = searchableDto(baseName = "RunwayTable", entityDef = runway) { field("name") }

        val materialTableBlotter = blotter(
            tableDto,
            entityCreatePageDef = createPage,
            searchModelType = SearchModelType.MAIA
        ) {
            columnFromDto("name")
            actionColumn("review", AgGridCellRendererDefs.iconAction) { icon("rate_review") }
            clickableRow { routerNavigate("'/runway'", "row.id") }
        }

        val plainTableDto = searchableDto(baseName = "RunwayPlainTable", entityDef = runway) { field("name") }

        val materialTableBlotterWithoutClickableRows =
            blotter(plainTableDto, searchModelType = SearchModelType.MAIA) { columnFromDto("name") }

        val timelineBlotter = timelineBlotter(entityDef = runway, joinDefs = emptyList()) { }

    }


}
