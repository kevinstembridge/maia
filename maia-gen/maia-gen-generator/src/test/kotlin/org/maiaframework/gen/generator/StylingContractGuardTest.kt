package org.maiaframework.gen.generator

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.ApplicationSpec
import org.maiaframework.gen.spec.definition.AgGridCellRendererDefs
import org.maiaframework.gen.spec.definition.AngularFormSystem
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.EffectiveRangeManagedBy
import org.maiaframework.gen.spec.definition.EsDocMappingTypes
import org.maiaframework.gen.spec.definition.ModelDef
import org.maiaframework.gen.spec.definition.ReferencedEntity
import org.maiaframework.gen.spec.definition.flags.Deletable
import org.maiaframework.gen.spec.definition.flags.FormPurpose
import org.maiaframework.gen.spec.definition.flags.IsEditableByUser
import org.maiaframework.gen.spec.definition.flags.SearchModelType
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.io.File


/**
 * Generates the whole UI of a Spec with every kind of generated component, and fails if any of it decides how it
 * looks. Generated components carry only classes of the Styling contract (docs/adr/0021).
 *
 * The docs page lists the contract, and is compared with the output in both directions. A documented class that is
 * missing from the output means that this Spec no longer covers the component which has it.
 */
class StylingContractGuardTest {


    @TempDir
    lateinit var tempDir: File


    @Test
    fun `generated components carry nothing but classes of the Styling contract`() {

        val files = generatedFiles()

        assertThat(files.map { it.extension }.toSet()).containsExactlyInAnyOrder("ts", "html")

        assertThat(violationsByFileName(files)).isEmpty()

    }


    @Test
    fun `the components of maia-ui carry nothing but classes of the Styling contract`() {

        assertThat(violationsByFileName(sourceFilesIn(MAIA_UI_COMPONENTS)) - MAIA_UI_EXCEPTIONS).isEmpty()

    }


    @Test
    fun `the docs page lists exactly the classes that generated components and maia-ui have`() {

        val emitted = (generatedFiles() + sourceFilesIn(MAIA_UI_COMPONENTS))
            .flatMap { classesIn(it.readText()) }
            .minus(ALLOWED_CLASSES)
            .map(::withoutVariantName)
            .toSet()

        assertThat(documentedClassesIn(DOCS_PAGE)).isEqualTo(emitted)

    }


    @Test
    fun `the Default stylesheet has no rule for a class that nothing has`() {

        // The classes of the statuses are on the dashboards of the other libraries.
        val styled = classesStyledIn(DEFAULT_STYLESHEET).filterNot { it.startsWith("maia-status--") }

        val emitted = (generatedFiles() + sourceFilesIn(MAIA_UI_COMPONENTS)).flatMap { classesIn(it.readText()) }.toSet()

        assertThat(emitted).containsAll(styled)

    }


    @ParameterizedTest
    @ValueSource(strings = ["maia-elasticsearch", "maia-jobs", "maia-props", "maia-toggles"])
    fun `the components of a dashboard library carry nothing but classes of the Styling contract`(library: String) {

        assertThat(violationsByFileName(dashboardSourceFiles(library))).isEmpty()

        // A colour in TypeScript would reach the page some other way than through a class.
        assertThat(dashboardSourceFiles(library).filter { HEX_COLOUR.containsMatchIn(it.readText()) }).isEmpty()

    }


    @Test
    fun `the docs page of the dashboards lists exactly the classes that they have`() {

        val emitted = DASHBOARD_LIBRARIES
            .flatMap(::dashboardSourceFiles)
            .flatMap { classesIn(it.readText()) }
            .filterNot { it.startsWith("maia-status--") }
            .toSet()

        assertThat(documentedClassesIn(DASHBOARDS_DOCS_PAGE))
            .isEqualTo(emitted - documentedClassesIn(DOCS_PAGE))

    }


    @ParameterizedTest
    @ValueSource(strings = ["maia-elasticsearch", "maia-jobs", "maia-props", "maia-toggles"])
    fun `the Default stylesheet of a dashboard library has no rule for a class that nothing has`(library: String) {

        val emitted = dashboardSourceFiles(library).flatMap { classesIn(it.readText()) }.toSet()

        assertThat(emitted).containsAll(classesStyledIn(LIBRARIES.resolve("$library/styles")))

    }


    @ParameterizedTest
    @ValueSource(
        strings = [
            """<div class="flex">""",
            """<div class="maia-form ms-auto">""",
            """<div [class.active]="isActive">""",
            """<div [ngClass]="classes">""",
            """<div style="width: 100%">""",
            """<div [style.width]="width">""",
            """<button mat-flat-button color="primary">""",
            """<button mat-flat-button [color]="colour">""",
            """<mat-form-field appearance="fill">""",
            """    host: {class: 'block'},""",
            """    host: {style: 'display: block'},""",
            """    styles: [`:host { display: block }`],""",
            """    styleUrl: './a.scss',""",
            """  styleUrls: ['./a.scss'],""",
            """{ field: 'name', cellStyle: { color: 'red' } },""",
            """{ field: 'name', cellClass: 'bold' },""",
        ]
    )
    fun `the guard notices styling`(source: String) {

        assertThat(violationsIn(source)).isNotEmpty

    }


    private fun generatedFiles(): List<File> = AngularFormSystem.entries.flatMap { formSystem ->

        val dir = tempDir.resolve(formSystem.name)

        if (!dir.exists()) {

            val applicationModelDef = object : ApplicationSpec("com.example") {
                override val modelDefs: List<ModelDef> = listOf(EveryKindOfComponentSpec(formSystem).modelDef)
            }.applicationModelDef

            AngularUiModuleGenerator(context(dir)).generateSource(applicationModelDef)

        }

        dir.walkTopDown().filter { it.isFile }.toList()

    }


    private fun dashboardSourceFiles(library: String): List<File> = sourceFilesIn(LIBRARIES.resolve("$library/src/lib"))


    private fun documentedClassesIn(docsPage: File): Set<String> = Regex("`(maia-[^`]+)`")
        .findAll(docsPage.readLines().filter { it.startsWith("| `maia-") }.joinToString("\n") { it.split("|")[1] })
        .map { withoutVariantName(it.groupValues[1]) }
        .toSet()


    private fun classesStyledIn(stylesheetDir: File): Set<String> = stylesheetDir.listFiles()!!
        .flatMap { file -> Regex("""\.(maia-[a-z0-9-]+)""").findAll(file.readText()).map { it.groupValues[1] } }
        .toSet()


    private fun sourceFilesIn(dir: File): List<File> = dir.walkTopDown()
        .filter { it.isFile && it.extension in setOf("ts", "html") && !it.name.endsWith(".spec.ts") }
        .toList()


    private fun context(dir: File) = MaiaGenerationContext(
        srcMainKotlinOutputDir = dir,
        srcTestKotlinOutputDir = dir,
        srcMainResourcesDir = dir,
        srcTestResourcesDir = dir,
        typescriptOutputDir = dir,
        sqlCreateScriptsDir = dir,
        createTablesSqlScriptPrefix = "V",
    )


    private fun violationsByFileName(files: List<File>): Map<String, List<String>> =
        files.associate { it.name to violationsIn(it.readText()) }.filterValues { it.isNotEmpty() }


    private fun violationsIn(source: String): List<String> {

        val foreignClasses = classesIn(source).filterNot { it.startsWith("maia-") || it in ALLOWED_CLASSES }

        return foreignClasses + STYLING.findAll(source).map { it.value.trim() }

    }


    private fun classesIn(source: String): List<String> = CLASS_ATTRIBUTE.findAll(source)
        .flatMap { it.groupValues[1].split(Regex("\\s+")) }
        .filter { it.isNotEmpty() }
        .toList()


    /** `maia-form-field--name` and, in the docs, `maia-form-field--<field>` become `maia-form-field--`. */
    private fun withoutVariantName(className: String): String =
        if ("--" in className) className.substringBefore("--") + "--" else className


    companion object {

        /** Class names of other libraries that a component cannot do without, each with the reason. */
        private val ALLOWED_CLASSES = setOf(
            "material-icons", // the icon font finds its glyphs by this class, where <mat-icon> is not used
        )


        private val CLASS_ATTRIBUTE = Regex("""\bclass(?:="|: ')([^"']*)["']""")


        /** Components of maia-ui that still have styles of their own, each with the reason. */
        private val MAIA_UI_EXCEPTIONS = setOf(
            // The stylesheet of the icon font is unlayered, so the Default stylesheet cannot set the size of the icon.
            "icon-ag-grid-cell-renderer.component.ts",
        )


        private val STYLING = Regex(
            """\[class[.\]]|\[ngClass]|\bstyle(="|: ')|\[style[.\]]|\[ngStyle]""" +
                """|\bstyles: ?[\[`'"]|\bstyleUrls?:|(\s|\[)color]?="|\bappearance(]?="|: )""" +
                """|\b(cell|header|row)(Style|Class|ClassRules): """
        )


        // Gradle runs the tests in the directory of this module.
        private val REPO = File("../..")


        private val DOCS_PAGE = REPO.resolve("docs/ui-styling.md")


        private val DASHBOARDS_DOCS_PAGE = REPO.resolve("docs/dashboard-styling.md")


        /** The dashboard libraries that follow the Styling contract. */
        private val DASHBOARD_LIBRARIES = listOf("maia-elasticsearch", "maia-jobs", "maia-props", "maia-toggles")


        private val HEX_COLOUR = Regex("""['"]#[0-9a-fA-F]{3,8}['"]""")


        private val LIBRARIES = REPO.resolve("libs/maia-ui-workspace/projects")


        private val MAIA_UI = LIBRARIES.resolve("maia-ui")


        private val MAIA_UI_COMPONENTS = MAIA_UI.resolve("src/lib")


        private val DEFAULT_STYLESHEET = MAIA_UI.resolve("styles")

    }


    private class EveryKindOfComponentSpec(formSystem: AngularFormSystem) : AbstractSpec(AppKey("Test")) {

        val airfield = entity("com.example", "Airfield", recordVersionHistory = false) {
            refDtoFieldNames(displayNameFieldName = "name")
            selectable()
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            crud { }
        }

        val pilot = entity("com.example", "Pilot", recordVersionHistory = false) {
            refDtoFieldNames(displayNameFieldName = "name")
            field("name", FieldTypes.string) { fieldDisplayName("Name") }
            crud { }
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

        val flight = entity("com.example", "Flight", deletable = Deletable.TRUE, recordVersionHistory = true) {
            angularFormSystem(formSystem)
            refDtoFieldNames(displayNameFieldName = "flightNumber")
            field("flightNumber", FieldTypes.string) {
                fieldDisplayName("Flight Number")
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
            field("distanceInMiles", FieldTypes.int) { fieldDisplayName("Distance") }
            foreignKey("homeAirfield", airfield) {
                fieldDisplayName("Home Airfield")
                editableByUser()
            }
            foreignKey("captain", pilot) {
                fieldDisplayName("Captain")
                editableByUser()
                typeaheadField(pilotTypeahead)
            }
            crud {
                create { api { } }
                update { api { } }
                delete { api { } }
            }
        }

        val inspection = entity("com.example", "Inspection", recordVersionHistory = false) {
            foreignKey("flight", flight) { fieldDisplayName("Flight") }
        }

        val crewWithTimes = simpleManyToManyEntity(
            "com.example",
            "CrewWithTimes",
            leftEntity = ReferencedEntity("flightTimed", "Flight", flight, IsEditableByUser.TRUE),
            rightEntity = ReferencedEntity("pilotTimed", "Pilot", pilot, IsEditableByUser.TRUE)
        ) {
            effectiveRange(managedBy = EffectiveRangeManagedBy.USER)
        }

        val crewWithoutTimes = simpleManyToManyEntity(
            "com.example",
            "CrewWithoutTimes",
            leftEntity = ReferencedEntity("flightChips", "Flight", flight, IsEditableByUser.TRUE),
            rightEntity = ReferencedEntity("pilotChips", "Pilot", pilot, IsEditableByUser.TRUE)
        ) { }

        val createPage = entityCreatePage(flight)

        val viewPage = entityViewPage(flight)

        val editPage = entityEditPage(flight)

        val serverSideDto = searchableDto(baseName = "FlightOverview", entityDef = flight) { field("flightNumber") }

        val serverSideBlotter = blotter(serverSideDto, createPage, viewPage, editPage) {
            columnFromDto("flightNumber")
            viewActionColumn()
            editActionColumn()
            deleteActionColumn()
        }

        val blotterPage = blotterPage(serverSideBlotter)

        val clientSideDto = searchableDto(baseName = "FlightHz", entityDef = flight) {
            hazelcastEnabled()
            field("flightNumber")
        }

        val clientSideBlotter = blotter(clientSideDto, createPage) { columnFromDto("flightNumber") }

        val materialTableDto = searchableDto(
            baseName = "FlightTable",
            entityDef = flight,
            searchModelType = SearchModelType.MAIA
        ) { field("flightNumber") }

        val materialTableBlotter = blotter(materialTableDto, createPage, searchModelType = SearchModelType.MAIA) {
            columnFromDto("flightNumber")
            actionColumn("review", AgGridCellRendererDefs.iconAction) { icon("rate_review") }
            clickableRow { routerNavigate("'/flight'", "row.id") }
        }

        val timelineBlotter = timelineBlotter(entityDef = flight, joinDefs = emptyList()) { }

        private val requestTowDto = requestDto("com.example", "RequestTow", requestMappingPath = "/api/request_tow") {
            field("towReason", FieldTypes.string) { withLength(max = 100) }
        }

        val requestTowForm = angularForm(requestTowDto) {
            ofType(formSystem)
            formPurpose(FormPurpose.submit)
            field("towReason") { withLabel("Reason") }
        }

        private val reportDamageDto = requestDto("com.example", "ReportDamage", requestMappingPath = "/api/report_damage") {
            field("damageDescription", FieldTypes.string) { withLength(max = 100) }
        }

        val reportDamageDialog = angularForm(reportDamageDto) {
            ofType(formSystem)
            asDialog("Report Damage")
            formPurpose(FormPurpose.submit)
            field("damageDescription") { withLabel("Damage") }
        }

    }


}
