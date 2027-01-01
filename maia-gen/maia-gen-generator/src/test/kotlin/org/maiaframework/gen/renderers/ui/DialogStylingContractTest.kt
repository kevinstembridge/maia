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
import org.maiaframework.gen.spec.definition.flags.Deletable
import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.io.File


/**
 * Seam: the generated markup, as text. Applications style these class names, so renaming one is a breaking change
 * (docs/adr/0021). They are literals here on purpose.
 */
class DialogStylingContractTest {


    @TempDir
    lateinit var tempDir: File


    private val spec = HangarSpec()


    private val createApiDef = spec.hangar.entityCrudApiDef!!.createApiDef!!


    private val updateApiDef = spec.hangar.entityCrudApiDef!!.updateApiDef!!


    private val deleteApiDef = spec.hangar.entityCrudApiDef!!.deleteApiDef!!


    @Test
    fun `every dialog component has the dialog class on its host, and no styles`() {

        val createDialog = AngularSignalFormComponentRenderer(
            createApiDef.angularDialogDef, createApiDef.angularDialogComponentNames, emptyList()
        )
        val editDialog = AngularSignalFormComponentRenderer(
            updateApiDef.angularDialogDef, updateApiDef.angularDialogComponentNames, emptyList()
        )
        val standaloneDialog = AngularSignalFormComponentRenderer(
            spec.reportDamageDialog, spec.reportDamageDialog.componentNames, emptyList()
        )
        val reactiveStandaloneDialog = AngularReactiveFormComponentRenderer(
            spec.reportDamageDialog, spec.reportDamageDialog.componentNames, emptyList(), emptyList()
        )

        val components = listOf(
            createDialog,
            editDialog,
            standaloneDialog,
            reactiveStandaloneDialog,
            EntityDeleteDialogComponentRenderer(deleteApiDef),
            CheckForeignKeyReferencesDialogComponentRenderer(spec.hangar),
        ).map(::render)

        assertThat(components).allSatisfy { component ->
            assertThat(component)
                .contains("    host: {class: 'maia-dialog'},\n")
                .doesNotContain("styles:", "styleUrl")
        }

    }


    @Test
    fun `a form on a page does not have the dialog class`() {

        val form = spec.requestTowForm

        assertThat(render(AngularSignalFormComponentRenderer(form, form.componentNames, emptyList())))
            .doesNotContain("maia-dialog", "host:")

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `dialogs with a form have the same classes as the form on a page`(system: AngularFormSystem) {

        assertThat(listOf(createDialog(system), editDialog(system))).allSatisfy { html ->
            assertThat(html)
                .contains("""<form class="maia-form maia-form--hangar" """)
                .contains("""<p class="maia-form-error" role="alert">""")
                .contains("""<div class="maia-form-fields">""")
                .contains("""<div class="maia-form-field maia-form-field--hangar-name">""")
        }

        assertThat(standaloneDialog(system)).contains(
            """<form class="maia-form maia-form--report-damage" """,
            """<div class="maia-form-field maia-form-field--damage-description">""",
        )

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `the main action of a form in a dialog is filled, and Cancel is plain`(system: AngularFormSystem) {

        assertThat(listOf(createDialog(system), editDialog(system), standaloneDialog(system))).allSatisfy { html ->
            assertThat(html.substringAfter("""<div class="maia-form-actions" mat-dialog-actions>"""))
                .contains("""<button class="maia-submit-button" mat-flat-button type="submit"""")
                .contains("""<button class="maia-cancel-button" mat-button type="button" """)
        }

    }


    @Test
    fun `the delete dialog has a message, an error and actions`() {

        assertThat(deleteDialog())
            .contains("""<p class="maia-form-error" role="alert">{{ problemDetail()!.title }}</p>""")
            .contains("""<p class="maia-dialog-message">Do you want to delete this record?</p>""")

        assertThat(deleteDialog().substringAfter("""<div class="maia-form-actions" mat-dialog-actions>"""))
            .contains("""<button class="maia-submit-button" mat-flat-button type="button" (click)="onYes()" cdkFocusInitial>Yes</button>""")
            .contains("""<button class="maia-cancel-button" mat-button type="button" (click)="onCancel()">Cancel</button>""")

    }


    @Test
    fun `the foreign key check dialog has a loading state and a plain Cancel`() {

        assertThat(foreignKeyCheckDialog())
            .contains("""<div class="maia-loading"><mat-spinner></mat-spinner></div>""")

        assertThat(foreignKeyCheckDialog().substringAfter("""<div class="maia-form-actions" mat-dialog-actions>"""))
            .contains("""<button class="maia-cancel-button" mat-button type="button" (click)="onCancel()">Cancel</button>""")

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `dialogs have no fixed appearance, colour, inline style or Bootstrap name`(system: AngularFormSystem) {

        val dialogs = listOf(
            createDialog(system), editDialog(system), standaloneDialog(system), deleteDialog(), foreignKeyCheckDialog()
        )

        assertThat(dialogs).allSatisfy { html ->
            assertThat(html)
                .doesNotContain("appearance", "color=", "style=", "<h5", "<mat-error>", "mat-mdc-")
                .doesNotContainPattern("""class="([^"]* )?(alert|alert-\w+|form-actions)[ "]""")
        }

    }


    private fun createDialog(system: AngularFormSystem) = render(
        when (system) {
            AngularFormSystem.SIGNAL -> EntityCreateDialogHtmlRenderer(createApiDef)
            AngularFormSystem.REACTIVE -> EntityCreateDialogReactiveFormHtmlRenderer(createApiDef)
        }
    )


    private fun editDialog(system: AngularFormSystem) = render(
        when (system) {
            AngularFormSystem.SIGNAL -> EntityEditDialogHtmlRenderer(updateApiDef)
            AngularFormSystem.REACTIVE -> EntityEditReactiveDialogHtmlRenderer(updateApiDef)
        }
    )


    private fun standaloneDialog(system: AngularFormSystem) = render(
        when (system) {
            AngularFormSystem.SIGNAL -> SignalFormHtmlRenderer(spec.reportDamageDialog)
            AngularFormSystem.REACTIVE -> FormHtmlRenderer(spec.reportDamageDialog)
        }
    )


    private fun deleteDialog() = render(EntityDeleteDialogHtmlRenderer(deleteApiDef))


    private fun foreignKeyCheckDialog() = render(CheckForeignKeyReferencesDialogHtmlRenderer(spec.hangar))


    private fun render(renderer: AbstractSourceFileRenderer): String {

        val dir = tempDir.resolve("${tempDir.list()!!.size}")

        renderer.renderToDir(dir)

        return dir.walkTopDown().single { it.isFile }.readText()

    }


    private class HangarSpec : AbstractSpec(AppKey("Test")) {

        val hangar = entity("com.example", "Hangar", deletable = Deletable.TRUE, recordVersionHistory = false) {
            field("hangarName", FieldTypes.string) {
                fieldDisplayName("Hangar Name")
                lengthConstraint(max = 100)
                editableByUser()
            }
            crud {
                create { api { } }
                update { api { } }
                delete { api { } }
            }
        }

        private val reportDamageDto = requestDto("com.example", "ReportDamage", requestMappingPath = "/api/report_damage") {
            field("damageDescription", FieldTypes.string) { withLength(max = 100) }
        }

        val reportDamageDialog = angularForm(reportDamageDto) {
            asDialog("Report Damage")
            formPurpose(FormPurpose.submit)
            field("damageDescription") { withLabel("Damage") }
        }

        private val requestTowDto = requestDto("com.example", "RequestTow", requestMappingPath = "/api/request_tow") {
            field("towReason", FieldTypes.string) { withLength(max = 100) }
        }

        val requestTowForm = angularForm(requestTowDto) {
            formPurpose(FormPurpose.submit)
            field("towReason") { withLabel("Reason") }
        }

    }


}
