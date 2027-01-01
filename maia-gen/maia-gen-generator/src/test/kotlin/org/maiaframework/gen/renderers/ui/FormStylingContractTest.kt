package org.maiaframework.gen.renderers.ui

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AngularFormSystem
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.EsDocMappingTypes
import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.io.File


/**
 * Seam: the generated markup, as text. Applications style these class names, so renaming one is a breaking change
 * (docs/adr/0021). They are literals here on purpose.
 */
class FormStylingContractTest {


    @TempDir
    lateinit var tempDir: File


    private val spec = FlightPlanSpec()


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `create and edit forms have the classes of the component kind and the Entity`(system: AngularFormSystem) {

        assertThat(listOf(createForm(system), editForm(system))).allSatisfy { html ->
            assertThat(html).contains("""<form class="maia-form maia-form--flight-plan" """)
        }

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `a standalone form has the class of its name`(system: AngularFormSystem) {

        assertThat(standaloneForm(system)).contains("""<form class="maia-form maia-form--request-briefing" """)

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `fields are direct children of one container, each in a wrapper with the class of its field`(system: AngularFormSystem) {

        assertThat(allForms(system)).allSatisfy { html ->
            assertThat(html.split("""<div class="maia-form-fields">""")).hasSize(2)
        }

        assertThat(createForm(system)).contains(
            "\n        <div class=\"maia-form-field maia-form-field--route-name\">\n            <mat-form-field>\n",
            "\n        <div class=\"maia-form-field maia-form-field--is-night-flight\">\n            <mat-checkbox\n",
            "\n        <div class=\"maia-form-field maia-form-field--home-airfield\">\n            <app-airfield-select",
            "\n        <div class=\"maia-form-field maia-form-field--alternate-airfield\">\n            <app-airfield-typeahead",
        )

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `the date and time inputs of a timestamp share a wrapper`(system: AngularFormSystem) {

        val wrapper = createForm(system)
            .substringAfter("""<div class="maia-form-field maia-form-field--departs-at">""")
            .substringBefore("</div>")

        assertThat(wrapper).contains("Departs At Date", "Departs At Time")

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `errors have classes at form and field level`(system: AngularFormSystem) {

        assertThat(listOf(createForm(system), editForm(system))).allSatisfy { html ->
            assertThat(html)
                .contains("""<p class="maia-form-error" role="alert">{{ problemDetail()!.title }}</p>""")
                .contains("""<mat-error class="maia-form-field-error">""")
        }

    }


    /** Angular puts a block in the error slot of a mat-form-field only if the error is the block's direct content. */
    @Test
    fun `the errors of a signal form field are in a single block, so that they show below the input`() {

        assertThat(createForm(AngularFormSystem.SIGNAL))
            .contains(
                """
                |                @for (error of dialogForm.routeName().errors(); track error) {
                |                    <mat-error class="maia-form-field-error">{{ error.message }}</mat-error>
                |                }
                |""".trimMargin()
            )
            .doesNotContain("dialogForm.routeName().touched()")

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `Submit is filled, Cancel is plain, and both are in the form actions`(system: AngularFormSystem) {

        assertThat(listOf(createForm(system), editForm(system))).allSatisfy { html ->
            assertThat(html.substringAfter("""<div class="maia-form-actions">"""))
                .contains("""<button class="maia-submit-button" mat-flat-button type="submit">Submit</button>""")
                .contains("""<button class="maia-cancel-button" mat-button type="button" (click)="onCancelClicked()">Cancel</button>""")
        }

        assertThat(standaloneForm(system).substringAfter("""<div class="maia-form-actions">"""))
            .contains("""<button class="maia-submit-button" mat-flat-button type="submit" name="submit""")

    }


    @Test
    fun `selects and typeaheads have a class on the host, and no styles`() {

        val select = render(SelectOptionsAngularComponentRenderer(spec.airfield.selectOptionsDef!!))
        val typeahead = render(TypeaheadAngularComponentRenderer(spec.airfieldTypeahead))

        assertThat(select).contains("host: {class: 'maia-select'},")
        assertThat(typeahead).contains("host: {class: 'maia-typeahead'},")

        assertThat(listOf(select, typeahead)).allSatisfy { component ->
            assertThat(component)
                .contains("<mat-form-field>")
                .contains("""<mat-error class="maia-form-field-error">""")
                .doesNotContain("styles:", "styleUrl", "<mat-error>", "appearance")
        }

    }


    @Test
    fun `the page does not set the width of its form`() {

        assertThat(listOf(EntityCreatePageHtmlRenderer(spec.createPage), EntityEditPageHtmlRenderer(spec.editPage)).map(::render))
            .allSatisfy { html -> assertThat(html).doesNotContain("class=") }

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `forms have no fixed appearance, colour, inline style or Bootstrap name`(system: AngularFormSystem) {

        assertThat(allForms(system)).allSatisfy { html ->
            assertThat(html)
                .doesNotContain("appearance", "color=", "style=", "<mat-error>", "mat-mdc-")
                .doesNotContainPattern("""class="([^"]* )?(alert|alert-\w+|form-actions)[ "]""")
        }

    }


    private fun allForms(system: AngularFormSystem) =
        listOf(createForm(system), editForm(system), standaloneForm(system))


    private fun createForm(system: AngularFormSystem) = render(
        when (system) {
            AngularFormSystem.SIGNAL -> EntityCreateSignalFormHtmlRenderer(spec.createPage)
            AngularFormSystem.REACTIVE -> EntityCreateReactiveFormHtmlRenderer(spec.createPage)
        }
    )


    private fun editForm(system: AngularFormSystem) = render(
        when (system) {
            AngularFormSystem.SIGNAL -> EntityEditSignalFormHtmlRenderer(spec.editPage.updateApiDef)
            AngularFormSystem.REACTIVE -> EntityEditReactiveFormHtmlRenderer(spec.editPage.updateApiDef)
        }
    )


    private fun standaloneForm(system: AngularFormSystem) = render(
        when (system) {
            AngularFormSystem.SIGNAL -> SignalFormHtmlRenderer(spec.requestBriefingForm)
            AngularFormSystem.REACTIVE -> FormHtmlRenderer(spec.requestBriefingForm)
        }
    )


    private fun render(renderer: AbstractSourceFileRenderer): String {

        val dir = tempDir.resolve("${tempDir.list()!!.size}")

        renderer.renderToDir(dir)

        return dir.walkTopDown().single { it.isFile }.readText()

    }


    private class FlightPlanSpec : AbstractSpec(AppKey("Test")) {

        val airfield = entity("com.example", "Airfield", recordVersionHistory = false) {
            refDtoFieldNames(displayNameFieldName = "name")
            selectable()
            field("name", FieldTypes.string) {
                fieldDisplayName("Name")
                editableByUser()
            }
            crud { create { api { } } }
        }

        val airfieldTypeahead = typeahead(
            "com.example",
            "Airfield",
            airfield,
            sortFieldName = "airfieldName",
            searchTermFieldName = "airfieldName",
        ) {
            idFieldFromEntity(dtoFieldName = "airfieldId", entityFieldName = "id", esDocMappingType = EsDocMappingTypes.keyword)
            fieldFromEntity(dtoFieldName = "airfieldName", entityFieldName = "name", esDocMappingType = EsDocMappingTypes.text)
        }

        val flightPlan = entity("com.example", "FlightPlan", recordVersionHistory = false) {
            field("routeName", FieldTypes.string) {
                fieldDisplayName("Route Name")
                lengthConstraint(max = 100)
                editableByUser()
            }
            field("departsAt", FieldTypes.instant) {
                fieldDisplayName("Departs At")
                editableByUser()
            }
            field("isNightFlight", FieldTypes.boolean) {
                fieldDisplayName("Night Flight")
                editableByUser()
            }
            foreignKey("homeAirfield", airfield) {
                fieldDisplayName("Home Airfield")
                editableByUser()
            }
            foreignKey("alternateAirfield", airfield) {
                fieldDisplayName("Alternate Airfield")
                editableByUser()
                typeaheadField(airfieldTypeahead)
            }
            crud {
                create { api { } }
                update { api { } }
            }
        }

        val createPage = entityCreatePage(flightPlan)

        val editPage = entityEditPage(flightPlan)

        private val requestBriefingDto = requestDto("com.example", "RequestBriefing", requestMappingPath = "/api/request_briefing") {
            field("pilotName", FieldTypes.string) { withLength(max = 100) }
        }

        val requestBriefingForm = angularForm(requestBriefingDto) {
            formPurpose(FormPurpose.submit)
            field("pilotName") { withLabel("Pilot Name") }
        }

    }


}
