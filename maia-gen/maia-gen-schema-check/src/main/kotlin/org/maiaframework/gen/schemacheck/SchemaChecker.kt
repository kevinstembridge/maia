package org.maiaframework.gen.schemacheck

import org.maiaframework.gen.schema.expected.ExpectedTableDef
import java.sql.Connection


/**
 * Compares the database with the expected tables. Leaves the database as it found it.
 *
 * Does NOT own the lifecycle of the [Connection] passed in, which must be in auto-commit mode.
 */
class SchemaChecker(private val connection: Connection) {


    fun check(expectedTables: List<ExpectedTableDef>, ignoreTablePatterns: List<String> = emptyList()): SchemaDiffReport {

        val schemas = expectedTables.map { it.schemaAndTableName.substringBefore(".") }.toSet()
        val actualTables = PostgresSchemaIntrospector(connection).introspectSchemas(schemas)

        val expectedCheckConstraintReader = ExpectedCheckConstraintReader(connection)
        val comparator = SchemaComparator(expectedCheckConstraintReader::storedDefinitionsFor)

        return comparator.compare(expectedTables, actualTables, ignoreTablePatterns)

    }


}
