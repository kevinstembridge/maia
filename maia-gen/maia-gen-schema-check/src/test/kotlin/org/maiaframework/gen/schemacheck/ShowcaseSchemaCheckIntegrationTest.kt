package org.maiaframework.gen.schemacheck

import org.assertj.core.api.Assertions.assertThat
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.MethodOrderer
import org.junit.jupiter.api.Order
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestMethodOrder
import org.maiaframework.gen.generator.ApplicationModelDefInstantiator
import org.maiaframework.gen.schema.expected.ExpectedSchemaExtractor
import org.maiaframework.gen.spec.definition.jdbc.TableColumnName
import org.maiaframework.testing.postgresql.SingletonPostgresqlContainer
import java.sql.DriverManager

// SingletonPostgresqlContainer.instance is shared (and never stopped) across the whole JVM test
// run, so the two tests below share schema state. Order matters: the "matches" assertion must
// run before the "dropped column" test mutates the shared schema.
@TestMethodOrder(MethodOrderer.OrderAnnotation::class)
class ShowcaseSchemaCheckIntegrationTest {

    @Test
    @Order(1)
    fun `maia-showcase's real Flyway migrations match its real spec`() {

        val container = SingletonPostgresqlContainer.instance.also { it.start() }

        Flyway.configure()
            .dataSource(container.jdbcUrl, container.username, container.password)
            .locations("filesystem:" + System.getProperty("maiaShowcaseMigrationsDir"))
            .load()
            .migrate()

        val applicationModelDef = ApplicationModelDefInstantiator.instantiate("org.maiaframework.showcase.MaiaShowcaseApplicationSpec")
        val expectedTables = ExpectedSchemaExtractor().extract(applicationModelDef.rootEntityHierarchies)
        val schemas = expectedTables.map { it.schemaAndTableName.substringBefore(".") }.toSet()

        val report = DriverManager.getConnection(container.jdbcUrl, container.username, container.password).use { connection ->
            val actualTables = PostgresSchemaIntrospector(connection).introspectSchemas(schemas)
            SchemaComparator().compare(expectedTables, actualTables)
        }

        if (report.hasErrors) {
            println(SchemaCheckReporter.renderConsole(report))
        }

        assertThat(report.hasErrors)
            .withFailMessage(
                "maia-showcase's migrations have drifted from its spec — this may be a genuine finding, not a test bug:\n%s",
                SchemaCheckReporter.renderConsole(report)
            )
            .isFalse()

    }

    @Test
    @Order(2)
    fun `a dropped column the spec expects is reported as an error`() {

        val container = SingletonPostgresqlContainer.instance.also { it.start() }

        Flyway.configure()
            .dataSource(container.jdbcUrl, container.username, container.password)
            .locations("filesystem:" + System.getProperty("maiaShowcaseMigrationsDir"))
            .load()
            .migrate()

        val applicationModelDef = ApplicationModelDefInstantiator.instantiate("org.maiaframework.showcase.MaiaShowcaseApplicationSpec")
        val expectedTables = ExpectedSchemaExtractor().extract(applicationModelDef.rootEntityHierarchies)

        // Pick any expected table/column pair and drop that column to simulate drift.
        val tableWithColumns = expectedTables.first { it.columns.isNotEmpty() }
        val columnToDrop = tableWithColumns.columns.first { it.name != TableColumnName.id }

        // cascade: some showcase columns (e.g. maia.party.authorities) have dependent views
        // (v_party), which a plain DROP COLUMN would refuse.
        DriverManager.getConnection(container.jdbcUrl, container.username, container.password).use { connection ->
            connection.createStatement().use {
                it.execute("alter table ${tableWithColumns.schemaAndTableName} drop column ${columnToDrop.name} cascade")
            }
        }

        val schemas = expectedTables.map { it.schemaAndTableName.substringBefore(".") }.toSet()

        val report = DriverManager.getConnection(container.jdbcUrl, container.username, container.password).use { connection ->
            val actualTables = PostgresSchemaIntrospector(connection).introspectSchemas(schemas)
            SchemaComparator().compare(expectedTables, actualTables)
        }

        assertThat(report.hasErrors).isTrue()
        val diff = report.tables.single { it.schemaAndTableName == tableWithColumns.schemaAndTableName }
        assertThat(diff.missingColumns.map { it.name }).contains(columnToDrop.name)

    }

    @Test
    @Order(3)
    fun `indexes over lowercased fields are matched by name, and the fix SQL restores a missing or non-unique one`() {

        val container = SingletonPostgresqlContainer.instance.also { it.start() }

        Flyway.configure()
            .dataSource(container.jdbcUrl, container.username, container.password)
            .locations("filesystem:" + System.getProperty("maiaShowcaseMigrationsDir"))
            .load()
            .migrate()

        val tableName = "maia.lowercased_index_sample"
        val expectedTables = ExpectedSchemaExtractor()
            .extract(ApplicationModelDefInstantiator.instantiate("org.maiaframework.showcase.MaiaShowcaseApplicationSpec").rootEntityHierarchies)
            .filter { it.schemaAndTableName == tableName }

        DriverManager.getConnection(container.jdbcUrl, container.username, container.password).use { connection ->

            fun check() = SchemaComparator().compare(
                expectedTables,
                PostgresSchemaIntrospector(connection).introspectSchemas(setOf("maia"))
                    .filter { it.schemaAndTableName == tableName }
            )

            fun execute(sql: String) = connection.createStatement().use { it.execute(sql) }

            // No extra Database Indexes: neither the lowercased nor the plain Database Index on `code` was de-duplicated away.
            assertThat(check().tables.single().status).isEqualTo(TableStatus.OK)

            execute("drop index maia.lowercased_index_sample_code_key")
            execute("drop index maia.lowercased_index_sample_category_name_key")
            execute("create index lowercased_index_sample_category_name_key on $tableName (category, lower(name))")

            val drifted = check()
            val diff = drifted.tables.single()
            assertThat(diff.missingIndexes.map { it.name }).containsExactly("lowercased_index_sample_code_key")
            assertThat(diff.indexUniquenessMismatches.map { it.name }).containsExactly("lowercased_index_sample_category_name_key")

            execute(SchemaFixSqlGenerator.generate(drifted))

            assertThat(check().tables.single().status).isEqualTo(TableStatus.OK)

        }

    }

    @Test
    @Order(4)
    fun `partial indexes are matched by name, and the fix SQL restores a missing or non-unique one with its condition`() {

        val container = SingletonPostgresqlContainer.instance.also { it.start() }

        Flyway.configure()
            .dataSource(container.jdbcUrl, container.username, container.password)
            .locations("filesystem:" + System.getProperty("maiaShowcaseMigrationsDir"))
            .load()
            .migrate()

        val tableName = "maia.partial_index_boundary"
        val expectedTables = ExpectedSchemaExtractor()
            .extract(ApplicationModelDefInstantiator.instantiate("org.maiaframework.showcase.MaiaShowcaseApplicationSpec").rootEntityHierarchies)
            .filter { it.schemaAndTableName == tableName }

        DriverManager.getConnection(container.jdbcUrl, container.username, container.password).use { connection ->

            fun check() = SchemaComparator().compare(
                expectedTables,
                PostgresSchemaIntrospector(connection).introspectSchemas(setOf("maia"))
                    .filter { it.schemaAndTableName == tableName }
            )

            fun execute(sql: String) = connection.createStatement().use { it.execute(sql) }

            assertThat(check().tables.single().status).isEqualTo(TableStatus.OK)

            execute("drop index maia.partial_index_boundary_typed_name_key")
            execute("drop index maia.partial_index_boundary_country_key")
            execute("create index partial_index_boundary_country_key on $tableName (type) where type in ('COUNTRY')")

            val drifted = check()
            val diff = drifted.tables.single()
            assertThat(diff.missingIndexes.map { it.name }).containsExactly("partial_index_boundary_typed_name_key")
            assertThat(diff.indexUniquenessMismatches.map { it.name }).containsExactly("partial_index_boundary_country_key")

            val fixSql = SchemaFixSqlGenerator.generate(drifted)
            execute(fixSql)

            assertThat(check().tables.single().status).isEqualTo(TableStatus.OK)

            // The condition is back too: two rows outside it may share their values.
            val insert = "insert into $tableName (created_timestamp, id, name, shortcode, type) values (now(), gen_random_uuid(), 'x', "
            execute("$insert 'one', 'CITY')")
            execute("$insert 'two', 'CITY')")
            execute("delete from $tableName")

        }

    }

}
