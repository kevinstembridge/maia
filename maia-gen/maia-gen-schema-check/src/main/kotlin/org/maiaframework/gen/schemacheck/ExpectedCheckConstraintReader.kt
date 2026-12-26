package org.maiaframework.gen.schemacheck

import org.maiaframework.gen.schema.expected.ExpectedTableDef
import java.sql.Connection
import java.sql.SQLException


/**
 * Finds out how Postgres stores the check constraints that the Spec implies. Postgres rewrites a constraint when storing it, so
 * the text in the generated DDL cannot be compared with what the database holds. See ADR 0018.
 *
 * Does its work in a transaction that it rolls back, so the [connection] must be in auto-commit mode.
 */
class ExpectedCheckConstraintReader(private val connection: Connection) {


    /** The stored definitions by constraint name, as Postgres folds it. Touches the database only if the table has any. */
    fun storedDefinitionsFor(table: ExpectedTableDef): Map<String, String> {

        if (table.checkConstraints.isEmpty()) {
            return emptyMap()
        }

        check(connection.autoCommit) { "Expecting a connection in auto-commit mode, because this rolls back." }

        connection.autoCommit = false

        try {
            createTemporaryTableLike(table)
            return readDefinitions()
        } finally {
            connection.rollback()
            connection.autoCommit = true
        }

    }


    private fun createTemporaryTableLike(table: ExpectedTableDef) {

        val lines = table.columns.map { "${it.name} ${it.ddlType}" }
            .plus(table.checkConstraints.map { it.definitionSql })

        try {
            connection.createStatement().use { it.execute("CREATE TEMPORARY TABLE $TEMPORARY_TABLE_NAME (${lines.joinToString(", ")})") }
        } catch (e: SQLException) {
            throw IllegalStateException(
                "Could not create a temporary table for comparing the check constraints of '${table.schemaAndTableName}'. " +
                        "The user needs the TEMPORARY privilege on the database, and the session must not be read-only. Cause: ${e.message}",
                e
            )
        }

    }


    private fun readDefinitions(): Map<String, String> {

        val sql = """
            select conname, pg_get_constraintdef(oid) as definition
            from pg_constraint
            where contype = 'c' and conrelid = 'pg_temp.$TEMPORARY_TABLE_NAME'::regclass
        """.trimIndent()

        connection.createStatement().use { statement ->
            statement.executeQuery(sql).use { rs ->
                val definitions = mutableMapOf<String, String>()
                while (rs.next()) {
                    definitions[rs.getString("conname")] = rs.getString("definition")
                }
                return definitions
            }
        }

    }


    private companion object {

        const val TEMPORARY_TABLE_NAME = "maia_schema_check_expected"

    }


}
