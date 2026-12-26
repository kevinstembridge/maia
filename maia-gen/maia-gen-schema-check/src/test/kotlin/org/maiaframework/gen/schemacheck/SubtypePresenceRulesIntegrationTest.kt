package org.maiaframework.gen.schemacheck

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.maiaframework.gen.renderers.CreateTableSqlRenderer
import org.maiaframework.gen.schema.expected.ExpectedSchemaExtractor
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.ApplicationSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.ModelDef
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import org.maiaframework.testing.postgresql.SingletonPostgresqlContainer
import org.postgresql.util.PSQLException
import tools.jackson.databind.json.JsonMapper
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
import java.sql.Connection
import java.sql.DriverManager


/**
 * Runs the DDL generated from a Spec, then asserts which rows Postgres refuses and by which constraint, and what the schema
 * check says once the constraints no longer match the Spec.
 */
class SubtypePresenceRulesIntegrationTest {


    @Suppress("unused")
    class PlacesSpec : AbstractSpec(AppKey("SubtypePresence")) {

        val place = entity("com.example", "Place") {
            isAbstract = true
            typeDiscriminator("PLACE")
            field("name", FieldTypes.string)
        }

        val country = entity("com.example", "Country") {
            superclass(place)
            typeDiscriminator("COUNTRY")
            field("isoCode", FieldTypes.string)
            field("population", FieldTypes.int) { nullable() }
            field("code", FieldTypes.string)
        }

        val division = entity("com.example", "Division") {
            superclass(place)
            isAbstract = true
            typeDiscriminator("DIVISION")
            field("level", FieldTypes.int)
            foreignKey("country", country)
        }

        val region = entity("com.example", "Region") {
            superclass(division)
            typeDiscriminator("REGION")
        }

        val city = entity("com.example", "City") {
            superclass(division)
            typeDiscriminator("O'CITY")
            field("mayor", FieldTypes.string)
            field("code", FieldTypes.string) { nullable() }
        }

        val visitor = entity("com.example", "Visitor", recordVersionHistory = false) {
            field("name", FieldTypes.string)
        }

    }


    class PlacesApplicationSpec : ApplicationSpec("com.example") {

        override val modelDefs: List<ModelDef> = listOf(PlacesSpec().modelDef)

    }


    companion object {

        private const val COUNTRY_ID = "00000000-0000-0000-0000-000000000001"

        private val country = mapOf("type_discriminator" to "'COUNTRY'", "iso_code" to "'NZ'", "code" to "'C1'")
        private val region = mapOf("type_discriminator" to "'REGION'", "level" to "1", "country_id" to "'$COUNTRY_ID'")
        private val city = mapOf("type_discriminator" to "'O''CITY'", "level" to "2", "country_id" to "'$COUNTRY_ID'", "mayor" to "'M'")

        private val historyOfChange = mapOf("change_type" to "'CREATE'")
        private val countryVersion = mapOf("country_version" to "1")

    }


    @TempDir
    private lateinit var tempDir: File

    private val fixSqlFile
        get() = tempDir.resolve("fix.sql")

    private val container = SingletonPostgresqlContainer.instance.also { it.start() }

    private lateinit var connection: Connection


    @BeforeEach
    fun createTablesFromSpec() {

        connection = DriverManager.getConnection(container.jdbcUrl, container.username, container.password)

        CreateTableSqlRenderer(PlacesSpec().modelDef.rootEntityHierarchies, "create_tables.sql").renderToDir(tempDir)

        execute("create schema subtypepresence")
        execute(tempDir.resolve("create_tables.sql").readText())

        insert("place", country, id = COUNTRY_ID)
        insert("place_history", country + historyOfChange, id = COUNTRY_ID)

    }


    @AfterEach
    fun dropTables() {

        connection.use { execute("drop schema subtypepresence cascade") }

    }


    @Test
    fun `accepts a row that has exactly the required fields of its subtype`() {

        insert("place", country)
        insert("place", region)
        insert("place", city)
        insert("place_history", country + historyOfChange)
        insert("place_history", region + historyOfChange + countryVersion)
        insert("place_history", city + historyOfChange + countryVersion)

    }


    @Test
    fun `refuses a type discriminator that is unknown or that of an abstract Entity`() {

        listOf("NOWHERE", "PLACE", "DIVISION", "country").forEach { type ->
            assertRefused("place", mapOf("type_discriminator" to "'$type'"), by = "place_type_discriminator_chk")
            assertRefused("place_history", mapOf("type_discriminator" to "'$type'") + historyOfChange, by = "place_history_type_discriminator_chk")
        }

    }


    @Test
    fun `refuses a row without a required field of its subtype`() {

        assertRefused("place", country - "iso_code", by = "place_iso_code_chk")
        assertRefused("place", city - "mayor", by = "place_mayor_chk")
        assertRefused("place_history", country + historyOfChange - "iso_code", by = "place_history_iso_code_chk")

    }


    @Test
    fun `refuses a row without a required field inherited from an intermediate subtype`() {

        listOf(region, city).forEach { division ->
            assertRefused("place", division - "level", by = "place_level_chk")
            assertRefused("place", division - "country_id", by = "place_country_id_chk")
        }

    }


    @Test
    fun `refuses a value for a field that the subtype does not have`() {

        assertRefused("place", country + ("level" to "1"), by = "place_level_chk")
        assertRefused("place", country + ("mayor" to "'M'"), by = "place_mayor_chk")
        assertRefused("place", region + ("mayor" to "'M'"), by = "place_mayor_chk")
        assertRefused("place", city + ("population" to "1"), by = "place_population_chk")
        assertRefused("place_history", region + historyOfChange + countryVersion + ("mayor" to "'M'"), by = "place_history_mayor_chk")

    }


    @Test
    fun `accepts a row with or without a nullable field of its subtype`() {

        insert("place", country + ("population" to "1"))
        insert("place", country + ("population" to "null"))

    }


    @Test
    fun `judges a column that siblings share by each sibling's own declaration`() {

        assertRefused("place", country - "code", by = "place_code_chk")
        insert("place", city + ("code" to "'C'"))
        insert("place", city + ("code" to "null"))
        assertRefused("place", region + ("code" to "'C'"), by = "place_code_chk")

    }


    @Test
    fun `refuses a history row that has a required foreign key but not its version`() {

        assertRefused("place_history", region + historyOfChange, by = "place_history_country_version_chk")

    }


    @Test
    fun `the schema check reports a missing or different constraint as an error and an unexpected one as a warning`() {

        execute("alter table subtypepresence.place drop constraint place_level_chk")
        execute("alter table subtypepresence.place drop constraint place_type_discriminator_chk")
        execute("alter table subtypepresence.place add constraint place_type_discriminator_chk check (type_discriminator in ('COUNTRY', 'REGION'))")
        execute("alter table subtypepresence.place_history add constraint handwritten_chk check (version > 0)")

        val (exitCode, output) = runSchemaCheck()

        assertThat(exitCode).isEqualTo(1)
        assertThat(output)
            .contains("3 tables checked, 2 errors, 1 warnings")
            .contains("ERROR: missing check constraint 'place_level_chk'")
            .contains("ERROR: check constraint 'place_type_discriminator_chk' expected CHECK ")
            .contains("WARNING: extra check constraint 'handwritten_chk'")

    }


    @Test
    fun `the schema check reports no differences for a database created from the generated DDL`() {

        val (exitCode, output) = runSchemaCheck()

        assertThat(exitCode).isEqualTo(0)
        assertThat(output).contains("3 tables checked, 0 errors, 0 warnings")

    }


    @Test
    fun `an unexpected check constraint does not fail the schema check, also on the table of an Entity without subtypes`() {

        execute("alter table subtypepresence.visitor add constraint handwritten_chk check (name <> '')")

        val (exitCode, output) = runSchemaCheck()

        assertThat(exitCode).isEqualTo(0)
        assertThat(output)
            .contains("3 tables checked, 0 errors, 1 warnings")
            .contains("WARNING: extra check constraint 'handwritten_chk'")

    }


    @Test
    fun `the schema check reports a missing column along with its constraint`() {

        execute("alter table subtypepresence.place drop column mayor")

        val (exitCode, output) = runSchemaCheck()

        assertThat(exitCode).isEqualTo(1)
        assertThat(output)
            .contains("3 tables checked, 2 errors, 0 warnings")
            .contains("ERROR: missing column 'mayor'")
            .contains("ERROR: missing check constraint 'place_mayor_chk'")

    }


    @Test
    fun `the JSON report includes missing, different and unexpected constraints`() {

        execute("alter table subtypepresence.place drop constraint place_level_chk")
        execute("alter table subtypepresence.place drop constraint place_mayor_chk")
        execute("alter table subtypepresence.place add constraint place_mayor_chk check (mayor is null)")
        execute("alter table subtypepresence.place add constraint handwritten_chk check (name <> '')")

        val (_, output) = runSchemaCheck(format = "json")

        val place = JsonMapper.builder().build().readTree(output)["tables"].single { it["schemaAndTableName"].stringValue() == "subtypepresence.place" }

        assertThat(place["missingCheckConstraints"].toList().map { it["name"].stringValue() }).containsExactly("place_level_chk")
        assertThat(place["mismatchedCheckConstraints"].toList().map { it["expected"]["name"].stringValue() }).containsExactly("place_mayor_chk")
        assertThat(place["mismatchedCheckConstraints"].single()["actualStoredDefinition"].stringValue()).isEqualTo("CHECK ((mayor IS NULL))")
        assertThat(place["extraCheckConstraints"].toList().map { it["name"].stringValue() }).containsExactly("handwritten_chk")

    }


    @Test
    fun `the fix SQL restores a missing and a different constraint, and keeps an unexpected one`() {

        execute("alter table subtypepresence.place drop constraint place_level_chk")
        execute("alter table subtypepresence.place drop constraint place_type_discriminator_chk")
        execute("alter table subtypepresence.place add constraint place_type_discriminator_chk check (type_discriminator in ('COUNTRY', 'REGION'))")
        execute("alter table subtypepresence.place add constraint handwritten_chk check (version > 0)")

        runLiveStatements(fixSql())

        val (exitCode, output) = runSchemaCheck()

        assertThat(exitCode).isEqualTo(0)
        assertThat(output)
            .contains("3 tables checked, 0 errors, 1 warnings")
            .contains("WARNING: extra check constraint 'handwritten_chk'")

        assertRefused("place", region - "level", by = "place_level_chk")
        insert("place", city)

    }


    @Test
    fun `the fix SQL offers a commented-out drop of an unexpected constraint, by its exact name`() {

        execute("alter table subtypepresence.place add constraint \"Hand\"\"Written\" check (version > 0)")

        val lines = fixSql().lines()
        val drop = lines.single { it.contains("DROP CONSTRAINT") }

        assertThat(drop).startsWith("-- ")
        assertThat(lines[lines.indexOf(drop) - 1]).startsWith("-- WARNING: extra check constraint 'Hand\"Written'")

        execute(drop.removePrefix("-- "))

        assertThat(runSchemaCheck().second).contains("3 tables checked, 0 errors, 0 warnings")

    }


    @Test
    fun `the fix SQL adds a constraint along with its missing column`() {

        execute("alter table subtypepresence.place drop column mayor")

        runLiveStatements(fixSql())

        assertThat(runSchemaCheck().second).contains("3 tables checked, 0 errors, 0 warnings")

    }


    @Test
    fun `the fix SQL replaces a constraint after correcting the type of its column`() {

        execute("alter table subtypepresence.place alter column type_discriminator type varchar(20)")

        runLiveStatements(fixSql())

        assertThat(runSchemaCheck().second).contains("3 tables checked, 0 errors, 0 warnings")

    }


    @Test
    fun `the fix SQL warns about rows that break the rule, and leaves the old constraint in place if there are any`() {

        execute("alter table subtypepresence.place drop constraint place_level_chk")
        execute("alter table subtypepresence.place drop constraint place_mayor_chk")
        execute("alter table subtypepresence.place add constraint place_mayor_chk check (mayor <> 'nobody')")
        insert("place", region + ("mayor" to "'M'"))

        val lines = fixSql().lines()
        val add = lines.single { it.contains("ADD CONSTRAINT place_level_chk") }
        val replace = lines.single { it.contains("ADD CONSTRAINT place_mayor_chk") }

        listOf(add, replace).forEach { statement ->
            assertThat(lines[lines.indexOf(statement) - 1]).startsWith("-- ").contains("Fix those rows first")
        }

        execute(add)
        assertThat(runCatching { execute(replace) }.exceptionOrNull()).hasMessageContaining("place_mayor_chk")
        assertRefused("place", city + ("mayor" to "'nobody'"), by = "place_mayor_chk")

    }


    @Test
    fun `the schema check leaves nothing behind in the database`() {

        val before = relations()

        runSchemaCheck()

        assertThat(relations()).isEqualTo(before)

        // Also while the session lasts: its temporary tables would otherwise go only when it ends.
        SchemaChecker(connection).check(ExpectedSchemaExtractor().extract(PlacesSpec().modelDef.rootEntityHierarchies))

        assertThat(relations()).isEqualTo(before)
        assertThat(connection.autoCommit).isTrue()

    }


    @Test
    fun `the schema check says so if it may not create a temporary table`() {

        val database = container.databaseName

        execute("create role no_temp login password 'no_temp'")

        try {

            execute("revoke temporary on database $database from public")
            execute("grant usage on schema subtypepresence to no_temp")
            execute("grant select on all tables in schema subtypepresence to no_temp")

            val standardError = System.err
            val captured = ByteArrayOutputStream()
            System.setErr(PrintStream(captured, true))

            val (exitCode, _) = try {
                runSchemaCheck(username = "no_temp", password = "no_temp")
            } finally {
                System.setErr(standardError)
            }

            assertThat(exitCode).isEqualTo(2)
            assertThat(captured.toString())
                .contains("Could not create a temporary table")
                .contains("TEMPORARY privilege")
                .doesNotContain("Could not connect")

        } finally {
            execute("grant temporary on database $database to public")
            execute("drop owned by no_temp")
            execute("drop role no_temp")
        }

    }


    private fun relations(): List<String> {

        connection.createStatement().use { statement ->
            statement.executeQuery("select relnamespace::regnamespace || '.' || relname from pg_class where relnamespace::regnamespace::text not like 'pg_toast%' order by 1").use { rs ->
                return generateSequence { if (rs.next()) rs.getString(1) else null }.toList()
            }
        }

    }


    private fun fixSql(): String {

        runSchemaCheck()
        return fixSqlFile.readText()

    }


    /** Runs each statement by itself, as psql does. Sent to Postgres together, they would share a transaction. */
    private fun runLiveStatements(fixSql: String) {

        fixSql.lines().filterNot { it.isBlank() || it.startsWith("--") }.forEach { execute(it) }

    }


    private fun runSchemaCheck(format: String = "text", username: String = container.username, password: String = container.password): Pair<Int, String> {

        val outputFile = tempDir.resolve("report")

        val exitCode = runSchemaCheck(
            SchemaCheckArgs(
                applicationSpecClassName = PlacesApplicationSpec::class.java.name,
                jdbcUrl = container.jdbcUrl,
                username = username,
                password = password,
                format = format,
                outputFile = outputFile,
                fixSqlOutputFile = fixSqlFile,
            )
        )

        return exitCode to outputFile.takeIf { it.exists() }?.readText().orEmpty()

    }


    private fun execute(sql: String) {

        connection.createStatement().use { it.execute(sql) }

    }


    private fun insert(table: String, values: Map<String, String>, id: String? = null) {

        val row = mapOf(
            "id" to (id?.let { "'$it'" } ?: "gen_random_uuid()"),
            "name" to "'x'",
            "created_timestamp" to "now()",
            "version" to "1"
        ) + values

        execute("insert into subtypepresence.$table (${row.keys.joinToString()}) values (${row.values.joinToString()})")

    }


    private fun assertRefused(table: String, values: Map<String, String>, by: String) {

        val refusal = runCatching { insert(table, values) }.exceptionOrNull()

        assertThat(refusal)
            .withFailMessage("Expected '$by' to refuse $values in '$table', but got: $refusal")
            .isInstanceOfSatisfying(PSQLException::class.java) { assertThat(it.serverErrorMessage?.constraint).isEqualTo(by) }

    }


}
