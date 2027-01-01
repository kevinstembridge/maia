package org.maiaframework.gen.renderers.ui

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AngularFormSystem
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.EffectiveRangeManagedBy
import org.maiaframework.gen.spec.definition.EsDocMappingTypes
import org.maiaframework.gen.spec.definition.ManyToManyEntityDef
import org.maiaframework.gen.spec.definition.ReferencedEntity
import org.maiaframework.gen.spec.definition.RequestDtoDef
import org.maiaframework.gen.spec.definition.flags.IsEditableByUser
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.io.File


/**
 * Seam: the generated markup, as text. Applications style these class names, so renaming one is a breaking change
 * (docs/adr/0021). They are literals here on purpose.
 */
class ManyToManyStylingContractTest {


    @TempDir
    lateinit var tempDir: File


    // The associations are linked to their Entities when the model is built.
    private val spec = CrewSpec().apply { modelDef }


    private enum class Managed { BY_USER, BY_SYSTEM }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `all controls of a field are in one wrapper with the class of the field`(system: AngularFormSystem) {

        assertThat(allForms(system)).allSatisfy { html ->

            val fields = html.substringAfter("""<div class="maia-form-fields">""")

            assertThat(fields).containsPattern(
                """\n {8}<div class="maia-form-field maia-form-field--pilot(-user|-system)">\n {12}<div class="maia-join-entries">"""
            )
            assertThat(fields)
                .contains("""
                |
                |            <button class="maia-join-add-button" mat-stroked-button type="button" """.trimMargin())
                .contains("""
                |
                |                <div class="maia-join-mini-form">""".trimMargin())

        }

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `an entry has a name, followed by a remove button`(system: AngularFormSystem) {

        assertThat(allForms(system)).allSatisfy { html ->
            assertThat(html.substringAfter("""<div class="maia-join-entry">""")).containsPattern(
                """^\s+<span class="maia-join-name">\{\{ [^}]+ }}</span>\s+<button class="maia-join-remove-button" mat-icon-button type="button" """
            )
        }

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `the form for adding an entry has a filled Add and a plain Cancel`(system: AngularFormSystem) {

        assertThat(allForms(system)).allSatisfy { html ->

            val miniForm = html.substringAfter("""<div class="maia-join-mini-form">""")

            assertThat(miniForm).contains("""<div class="maia-form-field maia-form-field--entity">""")

            assertThat(miniForm.substringAfter("""<div class="maia-join-actions">"""))
                .containsPattern("""^\s+<button class="maia-join-confirm-button" mat-flat-button type="button" [^>]+>Add</button>""")
                .containsPattern("""<button class="maia-join-cancel-button" mat-button type="button" [^>]+>Cancel</button>""")

        }

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `effective dates managed by the user have a wrapper each, in the entries and in the form for adding one`(system: AngularFormSystem) {

        val html = createForm(system, Managed.BY_USER)

        listOf("from" to "From", "to" to "To").forEach { (className, label) ->

            val wrappers = html.split("""<div class="maia-form-field maia-form-field--effective-$className">""").drop(1)
                .map { it.substringBefore("</div>") }

            assertThat(wrappers).hasSize(2).allSatisfy { wrapper ->
                assertThat(wrapper).contains("Effective $label Date", "Effective $label Time")
            }

            assertThat(wrappers.first())
                .contains("""class="maia-join-effective-$className-date"""")
                .contains("""class="maia-join-effective-$className-time"""")

        }

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `effective dates managed by the system are not shown`(system: AngularFormSystem) {

        assertThat(createForm(system, Managed.BY_SYSTEM)).doesNotContain("ffective-from", "ffective-to", "Effective From", "Effective To")

    }


    @ParameterizedTest
    @EnumSource(AngularFormSystem::class)
    fun `the controls have no old names, inline styles or utilities`(system: AngularFormSystem) {

        assertThat(allForms(system)).allSatisfy { html ->
            assertThat(html).doesNotContain("style=", "color=", "appearance")
            assertThat(Regex("""class="([^"]*)"""").findAll(html).flatMap { it.groupValues[1].split(" ") }.toSet())
                .allSatisfy { className -> assertThat(className).startsWith("maia-") }
        }

    }


    private fun allForms(system: AngularFormSystem) =
        Managed.entries.flatMap { listOf(createForm(system, it), editForm(system, it)) }


    private fun createForm(system: AngularFormSystem, managed: Managed): String {

        val joinDtoDefs = spec.flight.entityCrudApiDef!!.createApiDef!!.timestampedJoinRequestDtosByAssociation
        val fields = listOf(fieldFor(associationFor(managed), joinDtoDefs::getValue))

        return render(
            when (system) {
                AngularFormSystem.SIGNAL -> EntityCreateSignalFormHtmlRenderer(spec.createPage, timestampedFields = fields)
                AngularFormSystem.REACTIVE -> EntityCreateReactiveFormHtmlRenderer(spec.createPage, timestampedFields = fields)
            }
        )

    }


    private fun editForm(system: AngularFormSystem, managed: Managed): String {

        val updateApiDef = spec.editPage.updateApiDef
        val joinDtoDefs = updateApiDef.timestampedJoinRequestDtosByAssociation
        val fields = listOf(fieldFor(associationFor(managed), joinDtoDefs::getValue))

        return render(
            when (system) {
                AngularFormSystem.SIGNAL -> EntityEditSignalFormHtmlRenderer(updateApiDef, timestampedFields = fields)
                AngularFormSystem.REACTIVE -> EntityEditReactiveFormHtmlRenderer(updateApiDef, timestampedFields = fields)
            }
        )

    }


    private fun associationFor(managed: Managed) = when (managed) {
        Managed.BY_USER -> spec.crewManagedByUser
        Managed.BY_SYSTEM -> spec.crewManagedBySystem
    }


    private fun fieldFor(
        association: ManyToManyEntityDef,
        joinDtoDefFor: (ManyToManyEntityDef) -> RequestDtoDef
    ) = ManyToManyTimestampedFieldDef(spec.flight, association, spec.pilotTypeahead, joinDtoDefFor(association))


    private fun render(renderer: AbstractSourceFileRenderer): String {

        val dir = tempDir.resolve("${tempDir.list()!!.size}")

        renderer.renderToDir(dir)

        return dir.walkTopDown().single { it.isFile }.readText()

    }


    private class CrewSpec : AbstractSpec(AppKey("Test")) {

        val pilot = entity("com.example", "Pilot", recordVersionHistory = false) {
            refDtoFieldNames(displayNameFieldName = "name")
            field("name", FieldTypes.string) {
                fieldDisplayName("Name")
                editableByUser()
            }
            crud { create { api { } } }
        }

        val pilotTypeahead = typeahead(
            "com.example",
            "Pilot",
            pilot,
            sortFieldName = "pilotName",
            searchTermFieldName = "pilotName",
        ) {
            idFieldFromEntity(dtoFieldName = "pilotId", entityFieldName = "id", esDocMappingType = EsDocMappingTypes.keyword)
            fieldFromEntity(dtoFieldName = "pilotName", entityFieldName = "name", esDocMappingType = EsDocMappingTypes.text)
        }

        val flight = entity("com.example", "Flight", recordVersionHistory = false) {
            refDtoFieldNames(displayNameFieldName = "flightNumber")
            field("flightNumber", FieldTypes.string) {
                fieldDisplayName("Flight Number")
                lengthConstraint(max = 100)
                editableByUser()
            }
            crud {
                create { api { } }
                update { api { } }
            }
        }

        val crewManagedByUser = simpleManyToManyEntity(
            "com.example",
            "CrewManagedByUser",
            leftEntity = ReferencedEntity("flightUser", "Flight User", flight, IsEditableByUser.TRUE),
            rightEntity = ReferencedEntity("pilotUser", "Pilot User", pilot, IsEditableByUser.TRUE)
        ) {
            effectiveRange(managedBy = EffectiveRangeManagedBy.USER)
        }

        val crewManagedBySystem = simpleManyToManyEntity(
            "com.example",
            "CrewManagedBySystem",
            leftEntity = ReferencedEntity("flightSystem", "Flight System", flight, IsEditableByUser.TRUE),
            rightEntity = ReferencedEntity("pilotSystem", "Pilot System", pilot, IsEditableByUser.TRUE)
        ) {
            effectiveRange(managedBy = EffectiveRangeManagedBy.SYSTEM)
        }

        val createPage = entityCreatePage(flight)

        val editPage = entityEditPage(flight)

    }


}
