package org.maiaframework.gen.schemacheck

import org.maiaframework.gen.schema.expected.ExpectedCheckConstraintDef
import org.maiaframework.gen.schema.expected.ExpectedTableDef
import org.maiaframework.gen.schemacheck.actual.ActualCheckConstraintDef
import org.maiaframework.gen.schemacheck.actual.ActualTableDef


/**
 * [storedCheckConstraintDefinitions] gives, for an expected table, the definition that Postgres stores for each of its check
 * constraints, by constraint name as Postgres folds it. It must cover every check constraint of the table.
 */
class SchemaComparator(
    private val storedCheckConstraintDefinitions: (ExpectedTableDef) -> Map<String, String>
) {

    fun compare(
        expected: List<ExpectedTableDef>,
        actual: List<ActualTableDef>,
        ignoreTablePatterns: List<String> = emptyList()
    ): SchemaDiffReport {

        val filteredExpected = expected.filterNot { `matches an ignore pattern`(it.schemaAndTableName, ignoreTablePatterns) }
        val filteredActual = actual.filterNot { `matches an ignore pattern`(it.schemaAndTableName, ignoreTablePatterns) }

        val actualByName = filteredActual.associateBy { it.schemaAndTableName }
        val expectedNames = filteredExpected.map { it.schemaAndTableName }.toSet()

        val matchedDiffs = filteredExpected.map { expectedTable ->
            val actualTable = actualByName[expectedTable.schemaAndTableName]
            if (actualTable == null) {
                TableDiff(expectedTable.schemaAndTableName, TableStatus.MISSING)
            } else {
                diffTable(expectedTable, actualTable)
            }
        }

        val extraTableDiffs = filteredActual
            .filterNot { expectedNames.contains(it.schemaAndTableName) }
            .map { TableDiff(it.schemaAndTableName, TableStatus.EXTRA) }

        return SchemaDiffReport(matchedDiffs.plus(extraTableDiffs))

    }


    // A pattern matches either the fully-qualified "schema.table" name or the bare table name,
    // so callers can write either "qrtz_*" or "la.qrtz_*" to ignore the Quartz scheduler tables.
    private fun `matches an ignore pattern`(schemaAndTableName: String, patterns: List<String>): Boolean {

        if (patterns.isEmpty()) return false

        val bareTableName = schemaAndTableName.substringAfter(".")

        return patterns.any { pattern ->
            val regex = `glob pattern to regex`(pattern)
            regex.matches(schemaAndTableName) || regex.matches(bareTableName)
        }

    }


    private fun `glob pattern to regex`(pattern: String): Regex {

        val regexBody = pattern.split("*").joinToString(".*") { Regex.escape(it) }
        return Regex("^$regexBody$")

    }

    private fun diffTable(expected: ExpectedTableDef, actual: ActualTableDef): TableDiff {

        val expectedColumnsByName = expected.columns.associateBy { it.name }
        val actualColumnsByName = actual.columnDefs.associateBy { it.name }

        val missingColumns = expected.columns.filter { !actualColumnsByName.containsKey(it.name) }
        val extraColumns = actual.columnDefs.map { it.name }.filter { !expectedColumnsByName.containsKey(it) }

        val mismatchedColumns = expected.columns.mapNotNull { expectedColumn ->
            val actualColumn = actualColumnsByName[expectedColumn.name] ?: return@mapNotNull null
            if (actualColumn.postgresType != expectedColumn.postgresType || actualColumn.nullable != expectedColumn.nullable) {
                ColumnMismatch(
                    name = expectedColumn.name.value,
                    expectedType = expectedColumn.postgresType,
                    actualType = actualColumn.postgresType,
                    expectedNullable = expectedColumn.nullable,
                    actualNullable = actualColumn.nullable,
                )
            } else {
                null
            }
        }

        val primaryKeyMismatch = if (expected.primaryKeyColumnNames() != actual.primaryKeyColumnNames) {
            PrimaryKeyMismatch(expected.primaryKeyColumnNames(), actual.primaryKeyColumnNames, actual.primaryKeyConstraintName)
        } else {
            null
        }

        val actualForeignKeyColumns = actual.foreignKeys.map { it.columnName }.toSet()

        val missingForeignKeys = expected.foreignKeys.filter { it.columnName !in actualForeignKeyColumns }
        val missingCompositeForeignKeys = expected.compositeForeignKeys.filter { composite ->
            composite.columnNames.any { it !in actualForeignKeyColumns }
        }

        val expectedForeignKeyColumns = expected.foreignKeys.map { it.columnName }
            .plus(expected.compositeForeignKeys.flatMap { it.columnNames })
            .toSet()
        val extraForeignKeys = actual.foreignKeys.map { it.columnName }.filter { it !in expectedForeignKeyColumns }

        // Database Indexes over expressions and partial Database Indexes are matched by name, which Postgres folds to lower case.
        // Plain Database Indexes are matched by column set, which neither kind can satisfy.
        val (indexesMatchedByName, plainIndexes) = expected.indexes.partition { it.isMatchedByName }
        val claimedNames = indexesMatchedByName.map { it.name.lowercase() }.toSet()
        val actualIndexesByName = actual.indexes.associateBy { it.name.lowercase() }

        val actualPlainIndexColumnSets = actual.indexes
            .filterNot { it.hasExpression || it.isPartial || it.name.lowercase() in claimedNames }
            .map { it.columns.toSet() }
            .toSet()

        val missingIndexes = indexesMatchedByName.filter { it.name.lowercase() !in actualIndexesByName }
            .plus(plainIndexes.filter { it.columns.toSet() !in actualPlainIndexColumnSets })

        val indexUniquenessMismatches = indexesMatchedByName.filter {
            val actualIndex = actualIndexesByName[it.name.lowercase()]
            actualIndex != null && actualIndex.unique != it.unique
        }

        // exclusionIndexes (the GIST index Postgres creates as a side effect of a single-effective-
        // record exclusion constraint) count as expected here even though CreateTableSqlRenderer
        // never emits a plain CREATE INDEX for them — otherwise they'd be reported as extra.
        val expectedIndexColumnSets = plainIndexes.plus(expected.exclusionIndexes).map { it.columns.toSet() }.toSet()
        val extraIndexes = actual.indexes
            .filterNot { it.name.lowercase() in claimedNames }
            .filter { it.hasExpression || it.isPartial || it.columns.toSet() !in expectedIndexColumnSets }
            .map { it.name }

        val (missingCheckConstraints, mismatchedCheckConstraints, extraCheckConstraints) = diffCheckConstraints(expected, actual)

        val status = if (missingColumns.isEmpty() && mismatchedColumns.isEmpty() && primaryKeyMismatch == null
            && missingForeignKeys.isEmpty() && missingCompositeForeignKeys.isEmpty() && missingIndexes.isEmpty()
            && extraColumns.isEmpty() && extraForeignKeys.isEmpty() && extraIndexes.isEmpty()
            && indexUniquenessMismatches.isEmpty()
            && missingCheckConstraints.isEmpty() && mismatchedCheckConstraints.isEmpty() && extraCheckConstraints.isEmpty()
        ) {
            TableStatus.OK
        } else {
            TableStatus.MISMATCHED
        }

        return TableDiff(
            schemaAndTableName = expected.schemaAndTableName,
            status = status,
            missingColumns = missingColumns,
            extraColumns = extraColumns,
            mismatchedColumns = mismatchedColumns,
            primaryKeyMismatch = primaryKeyMismatch,
            missingForeignKeys = missingForeignKeys,
            extraForeignKeys = extraForeignKeys,
            missingCompositeForeignKeys = missingCompositeForeignKeys,
            missingIndexes = missingIndexes,
            extraIndexes = extraIndexes,
            indexUniquenessMismatches = indexUniquenessMismatches,
            missingCheckConstraints = missingCheckConstraints,
            mismatchedCheckConstraints = mismatchedCheckConstraints,
            extraCheckConstraints = extraCheckConstraints,
        )

    }


    private fun diffCheckConstraints(expected: ExpectedTableDef, actual: ActualTableDef): CheckConstraintDiff {

        val expectedDefinitions = storedCheckConstraintDefinitions(expected)
        val actualByName = actual.checkConstraints.associateBy { it.name }
        val expectedNames = expected.checkConstraints.map { it.foldedName() }.toSet()

        val mismatched = expected.checkConstraints.mapNotNull { checkConstraint ->
            val actualDefinition = actualByName[checkConstraint.foldedName()]?.storedDefinition ?: return@mapNotNull null
            val expectedDefinition = expectedDefinitions.getValue(checkConstraint.foldedName())
            CheckConstraintMismatch(checkConstraint, expectedDefinition, actualDefinition).takeIf { expectedDefinition != actualDefinition }
        }

        return CheckConstraintDiff(
            missing = expected.checkConstraints.filter { it.foldedName() !in actualByName },
            mismatched = mismatched,
            extra = actual.checkConstraints.filter { it.name !in expectedNames },
        )

    }

    private data class CheckConstraintDiff(
        val missing: List<ExpectedCheckConstraintDef>,
        val mismatched: List<CheckConstraintMismatch>,
        val extra: List<ActualCheckConstraintDef>,
    )

}
