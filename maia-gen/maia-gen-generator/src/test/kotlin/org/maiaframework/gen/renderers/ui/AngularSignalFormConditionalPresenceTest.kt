package org.maiaframework.gen.renderers.ui

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AngularFormDef
import org.maiaframework.gen.spec.definition.AngularFormSystem
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.AngularFormFieldDef
import org.maiaframework.gen.spec.definition.EntityCreatePageDef
import org.maiaframework.gen.spec.definition.EntityEditPageDef
import org.maiaframework.gen.spec.definition.flags.DelegateFormSubmission
import org.maiaframework.gen.spec.definition.flags.EmitEventsOnError
import org.maiaframework.gen.spec.definition.flags.EmitEventsOnSuccess
import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.flags.InlineFormOrDialog
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.io.File


/**
 * Seam: the generated signal form component, as source text. The expected messages are literals.
 */
class AngularSignalFormConditionalPresenceTest {


    @Test
    fun `both rule kinds are rendered on the dependent field when both fields are in the form model`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val kindDef = enumDef("com.example", "Kind") {
                withTypescript(withEnumSelectionOptions = true)
                value("COUNTRY") { displayName = "Country" }
                value("CITY") { displayName = "City" }
            }

            val place = entity("com.example", "Place", recordVersionHistory = false, withEntityValidator = WithEntityValidator.TRUE) {
                field("kind", FieldTypes.enum(kindDef)) { fieldDisplayName("Kind") }
                field("parent", FieldTypes.string) {
                    fieldDisplayName("Parent")
                    editableByUser()
                    nullable()
                }
                requiredUnless("parent", "kind", "COUNTRY")
                forbiddenWhen("parent", "kind", "COUNTRY")
                crud { create { api { } } }
            }

            val createPage = entityCreatePage(place)

        }

        val component = renderCreateForm(spec.createPage, tempDir)

        assertThat(component)
            .contains("valueOf(schemaPath.kind)")
            .contains("Parent is required unless Kind is Country.")
            .contains("Parent must be empty when Kind is Country.")

    }


    @Test
    fun `values are listed readably and fall back to the raw names when the enum has no selection options`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val kindDef = enumDef("com.example", "Kind") {
                value("COUNTRY")
                value("STATE")
                value("CITY")
            }

            val place = entity("com.example", "Place", recordVersionHistory = false, withEntityValidator = WithEntityValidator.TRUE) {
                field("kind", FieldTypes.enum(kindDef)) { fieldDisplayName("Kind") }
                field("parent", FieldTypes.string) {
                    fieldDisplayName("Parent")
                    editableByUser()
                    nullable()
                }
                requiredUnless("parent", "kind", "COUNTRY", "STATE", "CITY")
                crud { create { api { } } }
            }

            val createPage = entityCreatePage(place)

        }

        val component = renderCreateForm(spec.createPage, tempDir)

        assertThat(component).contains("Parent is required unless Kind is COUNTRY, STATE or CITY.")

    }


    @Test
    fun `text is absent when empty or whitespace-only`(@TempDir tempDir: File) {

        val component = renderCreateForm(placeSpec().createPage, tempDir)

        assertThat(component)
            .contains("v !== null && v !== undefined && (typeof v !== 'string' || v.trim() !== '')")
            .doesNotContain("typeof v === 'object'")

    }


    @Test
    fun `a typeahead is present only with a selected object`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val kindDef = enumDef("com.example", "Kind") {
                withTypescript(withEnumSelectionOptions = true)
                value("COUNTRY") { displayName = "Country" }
                value("CITY") { displayName = "City" }
            }

            val region = entity("com.example", "Region", recordVersionHistory = false) {
                refDtoFieldNames(displayNameFieldName = "name")
                field("name", FieldTypes.string) { fieldDisplayName("Name") }
            }

            val regionTypeahead = typeahead(
                "com.example",
                "Region",
                region,
                sortFieldName = "regionName",
                searchTermFieldName = "regionName",
            ) {
                idFieldFromEntity(dtoFieldName = "regionId", entityFieldName = "id", esDocMappingType = org.maiaframework.gen.spec.definition.EsDocMappingTypes.keyword)
                fieldFromEntity(dtoFieldName = "regionName", entityFieldName = "name", esDocMappingType = org.maiaframework.gen.spec.definition.EsDocMappingTypes.text)
            }

            val place = entity("com.example", "Place", recordVersionHistory = false, withEntityValidator = WithEntityValidator.TRUE) {
                field("kind", FieldTypes.enum(kindDef)) { fieldDisplayName("Kind") }
                foreignKey("region", region) {
                    fieldDisplayName("Region")
                    editableByUser()
                    nullable()
                    typeaheadField(regionTypeahead)
                }
                requiredUnless("region", "kind", "COUNTRY")
                crud { create { api { } } }
            }

            val createPage = entityCreatePage(place)

        }

        val component = renderCreateForm(spec.createPage, tempDir)

        assertThat(component)
            .contains("Region is required unless Kind is Country.")
            .contains("!!v && typeof v === 'object'")
            .contains("as unknown as SchemaPath<any>")

    }


    @Test
    fun `the typeahead component displays the error of a rule on its field`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val region = entity("com.example", "Region", recordVersionHistory = false) {
                refDtoFieldNames(displayNameFieldName = "name")
                field("name", FieldTypes.string) { fieldDisplayName("Name") }
            }

            val regionTypeahead = typeahead(
                "com.example",
                "Region",
                region,
                sortFieldName = "regionName",
                searchTermFieldName = "regionName",
            ) {
                idFieldFromEntity(dtoFieldName = "regionId", entityFieldName = "id", esDocMappingType = org.maiaframework.gen.spec.definition.EsDocMappingTypes.keyword)
                fieldFromEntity(dtoFieldName = "regionName", entityFieldName = "name", esDocMappingType = org.maiaframework.gen.spec.definition.EsDocMappingTypes.text)
            }

        }

        TypeaheadAngularComponentRenderer(spec.regionTypeahead).renderToDir(tempDir)

        val component = tempDir.walkTopDown().single { it.isFile }.readText()

        assertThat(component)
            .contains("ngControl?.errors?.['requiredUnless']")
            .contains("ngControl?.errors?.['forbiddenWhen']")
            .contains("""<mat-error class="maia-form-field-error">{{ error.message }}</mat-error>""")

    }


    @Test
    fun `a controlling field that is read-only on an edit form is read from the fetched DTO`(@TempDir tempDir: File) {

        val component = renderEditForm(editableParentSpec().editPage, tempDir)

        assertThat(component)
            .contains("Parent is required unless Kind is Country.")
            .contains("const dto = this.fetchedDto();")
            .contains("if (!dto) {")
            .contains(".includes(dto.kind)")
            .doesNotContain("valueOf(schemaPath.kind)")

    }


    @Test
    fun `the condition is not met before the fetched DTO has loaded`(@TempDir tempDir: File) {

        val component = renderEditForm(editableParentSpec().editPage, tempDir)

        // The guard returns no error, and comes before the breach is evaluated, so nothing flashes while loading.
        assertThat(component).containsSubsequence(
            "const dto = this.fetchedDto();",
            "if (!dto) {",
            "return null;",
            "const present =",
            "const isOneOf =",
            "return !present && !isOneOf",
        )

    }


    @Test
    fun `no rule is rendered when the dependent field is not in the form model`(@TempDir tempDir: File) {

        val component = renderEditForm(readOnlyParentSpec().editPage, tempDir)

        assertThat(component)
            .doesNotContain("is required unless")
            .doesNotContain("must be empty when")

    }


    @Test
    fun `no rule is rendered when the controlling field is in neither the form model nor the fetched DTO`(@TempDir tempDir: File) {

        val spec = placeSpec()
        val createApiDef = spec.createPage.createApiDef
        val withoutKind = createApiDef.htmlFormFields.filter { it.fieldName.value != "kind" }

        val component = renderCreateForm(spec.createPage, tempDir, formModelFields = withoutKind)

        assertThat(component)
            .doesNotContain("is required unless")
            .doesNotContain("must be empty when")
            .doesNotContain("schemaPath.kind")

    }


    @Test
    fun `the field-level error block is rendered for a dependent field carrying only a rule`(@TempDir tempDir: File) {

        val spec = placeSpec()

        spec.createPage.let { EntityCreateSignalFormHtmlRenderer(it).renderToDir(tempDir) }

        val html = tempDir.walkTopDown().single { it.isFile }.readText()

        assertThat(html)
            .contains("dialogForm.parent().touched() && dialogForm.parent().invalid()")
            .contains("""<mat-error class="maia-form-field-error">{{ error.message }}</mat-error>""")

    }


    @Test
    fun `the edit form renders the error block for an editable dependent field carrying only a rule`(@TempDir tempDir: File) {

        EntityEditSignalFormHtmlRenderer(editableParentSpec().editPage.updateApiDef).renderToDir(tempDir)

        val html = tempDir.walkTopDown().single { it.isFile }.readText()

        assertThat(html).contains("dialogForm.parent().touched() && dialogForm.parent().invalid()")

    }


    @Test
    fun `the reactive generator emits nothing for the rules`(@TempDir tempDir: File) {

        val spec = placeSpec()

        val component = renderCreateForm(spec.createPage, tempDir, angularFormSystem = AngularFormSystem.REACTIVE)

        assertThat(component)
            .doesNotContain("is required unless")
            .doesNotContain("must be empty when")

    }


    private class PlaceSpec(val parentEditable: Boolean) : AbstractSpec(AppKey("Test")) {

        val kindDef = enumDef("com.example", "Kind") {
            withTypescript(withEnumSelectionOptions = true)
            value("COUNTRY") { displayName = "Country" }
            value("CITY") { displayName = "City" }
        }

        val place = entity("com.example", "Place", recordVersionHistory = false, withEntityValidator = WithEntityValidator.TRUE) {
            field("kind", FieldTypes.enum(kindDef)) { fieldDisplayName("Kind") }
            field("name", FieldTypes.string) {
                fieldDisplayName("Name")
                editableByUser()
            }
            field("parent", FieldTypes.string) {
                fieldDisplayName("Parent")
                if (parentEditable) editableByUser()
                nullable()
            }
            requiredUnless("parent", "kind", "COUNTRY")
            crud {
                create { api { } }
                update { api { } }
            }
        }

        val createPage = entityCreatePage(place)

        val editPage = entityEditPage(place)

    }


    private fun placeSpec() = PlaceSpec(parentEditable = true)


    private fun editableParentSpec() = PlaceSpec(parentEditable = true)


    private fun readOnlyParentSpec() = PlaceSpec(parentEditable = false)


    private fun renderCreateForm(
        createPageDef: EntityCreatePageDef,
        tempDir: File,
        formModelFields: List<AngularFormFieldDef> = createPageDef.createApiDef.htmlFormFields,
        angularFormSystem: AngularFormSystem = AngularFormSystem.SIGNAL
    ): String {

        val entityDef = createPageDef.entityDef

        val formDef = AngularFormDef(
            componentBaseName = entityDef.crudAngularComponentBaseName,
            requestDtoDef = createPageDef.createApiDef.requestDtoDef,
            featureNames = sortedSetOf(),
            htmlFormFields = createPageDef.createApiDef.htmlFormFields,
            formModelFields = formModelFields,
            delegateFormSubmission = DelegateFormSubmission.FALSE,
            emitEventOnSuccess = EmitEventsOnSuccess.FALSE,
            emitEventOnError = EmitEventsOnError.FALSE,
            onSuccessUrl = null,
            submitButtonText = null,
            inlineFormOrDialog = InlineFormOrDialog.INLINE_FORM,
            formPurpose = FormPurpose.create,
            context = null,
            dialogTitle = null,
            multiFieldDatabaseIndexDefs = emptyList(),
            onSubmitServiceFunctionName = "create",
            formServiceTypescriptImport = entityDef.crudAngularComponentNames.serviceTypescriptImport,
            angularFormSystem = angularFormSystem,
            createdEntityDef = entityDef,
            conditionalPresenceRuleDefs = entityDef.conditionalPresenceRuleDefs
        )

        render(formDef, createPageDef.createFormAngularComponentNames, tempDir)

        return tempDir.walkTopDown().single { it.isFile }.readText()

    }


    private fun renderEditForm(editPageDef: EntityEditPageDef, tempDir: File): String {

        val entityDef = editPageDef.entityDef
        val updateApiDef = editPageDef.updateApiDef

        val formDef = AngularFormDef(
            componentBaseName = entityDef.crudAngularComponentBaseName,
            requestDtoDef = updateApiDef.requestDtoDef,
            featureNames = sortedSetOf(),
            htmlFormFields = updateApiDef.htmlFormFields,
            formModelFields = updateApiDef.formGroupFields,
            delegateFormSubmission = DelegateFormSubmission.FALSE,
            emitEventOnSuccess = EmitEventsOnSuccess.FALSE,
            emitEventOnError = EmitEventsOnError.FALSE,
            onSuccessUrl = null,
            submitButtonText = null,
            inlineFormOrDialog = InlineFormOrDialog.INLINE_FORM,
            formPurpose = FormPurpose.edit,
            context = null,
            dialogTitle = null,
            multiFieldDatabaseIndexDefs = emptyList(),
            onSubmitServiceFunctionName = "edit",
            formServiceTypescriptImport = entityDef.crudAngularComponentNames.serviceTypescriptImport,
            angularFormSystem = AngularFormSystem.SIGNAL,
            fetchForEditDtoDef = entityDef.fetchForEditDtoDef,
            readOnlyFormFields = updateApiDef.editHtmlFormFields.filter { !it.isEditable },
            conditionalPresenceRuleDefs = entityDef.conditionalPresenceRuleDefs
        )

        render(formDef, editPageDef.editFormAngularComponentNames, tempDir)

        return tempDir.walkTopDown().single { it.isFile }.readText()

    }


    private fun render(formDef: AngularFormDef, names: org.maiaframework.gen.spec.definition.AngularComponentNames, tempDir: File) {

        when (formDef.angularFormSystem) {
            AngularFormSystem.SIGNAL -> AngularSignalFormComponentRenderer(formDef, names, emptyList()).renderToDir(tempDir)
            AngularFormSystem.REACTIVE -> AngularReactiveFormComponentRenderer(formDef, names, emptyList(), emptyList()).renderToDir(tempDir)
        }

    }


}
