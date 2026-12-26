package org.maiaframework.gen.schemacheck

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.maiaframework.gen.renderers.CreateTableSqlRenderer
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import org.maiaframework.testing.postgresql.SingletonPostgresqlContainer
import org.postgresql.util.PSQLException
import java.io.File
import java.sql.Connection
import java.sql.DriverManager


/** Runs the DDL generated from a Spec, then asserts which rows Postgres refuses and by which constraint. */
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

    }


    companion object {

        private const val COUNTRY_ID = "00000000-0000-0000-0000-000000000001"

        private val country = mapOf("type_discriminator" to "'COUNTRY'", "iso_code" to "'NZ'", "code" to "'C1'")
        private val region = mapOf("type_discriminator" to "'REGION'", "level" to "1", "country_id" to "'$COUNTRY_ID'")
        private val city = mapOf("type_discriminator" to "'O''CITY'", "level" to "2", "country_id" to "'$COUNTRY_ID'", "mayor" to "'M'")

        private val historyOfChange = mapOf("change_type" to "'CREATE'")
        private val countryVersion = mapOf("country_version" to "1")

        private lateinit var connection: Connection

        @JvmStatic
        @BeforeAll
        fun createTablesFromSpec(@TempDir tempDir: File) {

            val container = SingletonPostgresqlContainer.instance.also { it.start() }
            connection = DriverManager.getConnection(container.jdbcUrl, container.username, container.password)

            CreateTableSqlRenderer(PlacesSpec().modelDef.rootEntityHierarchies, "create_tables.sql").renderToDir(tempDir)

            execute("create schema subtypepresence")
            execute(tempDir.resolve("create_tables.sql").readText())

            insert("place", country, id = COUNTRY_ID)
            insert("place_history", country + historyOfChange, id = COUNTRY_ID)

        }

        @JvmStatic
        @AfterAll
        fun dropTables() {
            connection.use { execute("drop schema subtypepresence cascade") }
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


    private fun assertRefused(table: String, values: Map<String, String>, by: String) {

        val refusal = runCatching { insert(table, values) }.exceptionOrNull()

        assertThat(refusal)
            .withFailMessage("Expected '$by' to refuse $values in '$table', but got: $refusal")
            .isInstanceOfSatisfying(PSQLException::class.java) { assertThat(it.serverErrorMessage?.constraint).isEqualTo(by) }

    }


}
