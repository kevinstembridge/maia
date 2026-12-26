package org.maiaframework.gen.schemacheck

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.gen.schema.expected.ExpectedColumnDef
import org.maiaframework.gen.schema.expected.ExpectedCompositeForeignKeyDef
import org.maiaframework.gen.schema.expected.ExpectedForeignKeyDef
import org.maiaframework.gen.schema.expected.ExpectedIndexDef
import org.maiaframework.gen.schema.expected.ExpectedTableDef
import org.maiaframework.gen.schemacheck.actual.ActualColumnDef
import org.maiaframework.gen.schemacheck.actual.ActualForeignKeyDef
import org.maiaframework.gen.schemacheck.actual.ActualIndexDef
import org.maiaframework.gen.schemacheck.actual.ActualTableDef
import org.maiaframework.gen.spec.definition.jdbc.TableColumnName

class SchemaComparatorTest {

    // None of the tables here has a check constraint.
    private val comparator = SchemaComparator(storedCheckConstraintDefinitions = { emptyMap() })

    @Test
    fun `reports a missing table as an error`() {

        val expected = listOf(ExpectedTableDef("app.widget", emptyList(), emptyList(), emptyList()))

        val report = comparator.compare(expected, actual = emptyList())

        assertThat(report.hasErrors).isTrue()
        assertThat(report.tables.single().status).isEqualTo(TableStatus.MISSING)

    }

    @Test
    fun `reports an extra table as a warning, not an error`() {

        val actual = listOf(ActualTableDef("app.leftover", emptyList(), listOf(TableColumnName.id), emptyList(), emptyList()))

        val report = comparator.compare(expected = emptyList(), actual)

        assertThat(report.hasErrors).isFalse()
        assertThat(report.tables.single().status).isEqualTo(TableStatus.EXTRA)

    }

    @Test
    fun `does not report an extra table matching an ignore pattern`() {

        val actual = listOf(ActualTableDef("app.qrtz_locks", emptyList(), listOf(TableColumnName.id), emptyList(), emptyList()))

        val report = comparator.compare(expected = emptyList(), actual, ignoreTablePatterns = listOf("qrtz_*"))

        assertThat(report.tables).isEmpty()

    }

    @Test
    fun `matches an ignore pattern against the fully-qualified schema and table name`() {

        val actual = listOf(ActualTableDef("app.qrtz_locks", emptyList(), listOf(TableColumnName.id), emptyList(), emptyList()))

        val report = comparator.compare(expected = emptyList(), actual, ignoreTablePatterns = listOf("app.qrtz_*"))

        assertThat(report.tables).isEmpty()

    }

    @Test
    fun `still reports an extra table that does not match any ignore pattern`() {

        val actual = listOf(ActualTableDef("app.leftover", emptyList(), listOf(TableColumnName.id), emptyList(), emptyList()))

        val report = comparator.compare(expected = emptyList(), actual, ignoreTablePatterns = listOf("qrtz_*"))

        assertThat(report.tables.single().status).isEqualTo(TableStatus.EXTRA)

    }

    @Test
    fun `reports a missing column as an error`() {

        val expected = listOf(
            ExpectedTableDef(
                "app.widget",
                listOf(ExpectedColumnDef(TableColumnName("name"), "text", nullable = false, isPrimaryKey = false)),
                emptyList(), emptyList()
            )
        )
        val actual = listOf(ActualTableDef("app.widget", emptyList(), listOf(TableColumnName.id), emptyList(), emptyList()))

        val report = comparator.compare(expected, actual)

        assertThat(report.hasErrors).isTrue()
        assertThat(report.tables.single().missingColumns).containsExactly(
            ExpectedColumnDef(TableColumnName("name"), "text", nullable = false, isPrimaryKey = false)
        )

    }

    @Test
    fun `reports an extra column as a warning`() {

        val expected = listOf(ExpectedTableDef("app.widget", emptyList(), emptyList(), emptyList()))
        val actual = listOf(
            ActualTableDef(
                "app.widget",
                listOf(ActualColumnDef(TableColumnName("leftover"), "text", nullable = false)),
                emptyList(), emptyList(), emptyList()
            )
        )

        val report = comparator.compare(expected, actual)

        assertThat(report.hasErrors).isFalse()
        assertThat(report.tables.single().extraColumns).containsExactly(TableColumnName("leftover"))

    }

    @Test
    fun `reports a column type mismatch as an error`() {

        val expected = listOf(
            ExpectedTableDef(
                "app.widget",
                listOf(ExpectedColumnDef(TableColumnName("count"), "integer", nullable = false, isPrimaryKey = false)),
                emptyList(), emptyList()
            )
        )
        val actual = listOf(
            ActualTableDef(
                "app.widget",
                listOf(ActualColumnDef(TableColumnName("count"), "bigint", nullable = false)),
                listOf(TableColumnName.id), emptyList(), emptyList()
            )
        )

        val report = comparator.compare(expected, actual)

        assertThat(report.hasErrors).isTrue()
        assertThat(report.tables.single().mismatchedColumns).containsExactly(
            ColumnMismatch("count", "integer", "bigint", false, false)
        )

    }

    @Test
    fun `reports a nullable mismatch as an error`() {

        val expected = listOf(
            ExpectedTableDef(
                "app.widget",
                listOf(ExpectedColumnDef(TableColumnName("name"), "text", nullable = false, isPrimaryKey = false)),
                emptyList(), emptyList()
            )
        )
        val actual = listOf(
            ActualTableDef(
                "app.widget",
                listOf(ActualColumnDef(TableColumnName("name"), "text", nullable = true)),
                listOf(TableColumnName.id), emptyList(), emptyList()
            )
        )

        val report = comparator.compare(expected, actual)

        assertThat(report.hasErrors).isTrue()
        assertThat(report.tables.single().mismatchedColumns).containsExactly(
            ColumnMismatch("name", "text", "text", false, true)
        )

    }

    @Test
    fun `reports a primary key mismatch as an error`() {

        val expected = listOf(
            ExpectedTableDef(
                "app.widget",
                listOf(ExpectedColumnDef(TableColumnName.id, "uuid", nullable = false, isPrimaryKey = true)),
                emptyList(), emptyList()
            )
        )
        val actual = listOf(
            ActualTableDef("app.widget", emptyList(), listOf(TableColumnName.id, TableColumnName("version")), emptyList(), emptyList())
        )

        val report = comparator.compare(expected, actual)

        assertThat(report.hasErrors).isTrue()
        assertThat(report.tables.single().primaryKeyMismatch).isEqualTo(
            PrimaryKeyMismatch(listOf(TableColumnName.id), listOf(TableColumnName.id, TableColumnName("version")))
        )

    }

    @Test
    fun `reports a missing foreign key as an error and an extra one as a warning`() {

        val expected = listOf(
            ExpectedTableDef(
                "app.child", emptyList(),
                listOf(ExpectedForeignKeyDef(TableColumnName("parent_id"), "app.parent", TableColumnName.id)),
                emptyList()
            )
        )
        val actual = listOf(
            ActualTableDef(
                "app.child", emptyList(), listOf(TableColumnName.id),
                listOf(ActualForeignKeyDef(TableColumnName("other_id"), "app.other", "id")), emptyList()
            )
        )

        val report = comparator.compare(expected, actual)

        assertThat(report.hasErrors).isTrue()
        val diff = report.tables.single()
        assertThat(diff.missingForeignKeys).containsExactly(
            ExpectedForeignKeyDef(TableColumnName("parent_id"), "app.parent", TableColumnName.id)
        )
        assertThat(diff.extraForeignKeys).containsExactly(TableColumnName("other_id"))

    }

    @Test
    fun `reports a missing index as an error and an extra one as a warning`() {

        val expected = listOf(
            ExpectedTableDef(
                "app.widget", emptyList(), emptyList(),
                listOf(ExpectedIndexDef("widget_name_idx", listOf(TableColumnName("name")), false))
            )
        )
        val actual = listOf(
            ActualTableDef(
                "app.widget", emptyList(), listOf(TableColumnName.id), emptyList(),
                listOf(ActualIndexDef("widget_extra_idx", listOf(TableColumnName("other")), false))
            )
        )

        val report = comparator.compare(expected, actual)

        assertThat(report.hasErrors).isTrue()
        val diff = report.tables.single()
        assertThat(diff.missingIndexes).containsExactly(ExpectedIndexDef("widget_name_idx", listOf(TableColumnName("name")), false))
        assertThat(diff.extraIndexes).containsExactly("widget_extra_idx")

    }

    @Test
    fun `does not flag a real composite foreign key's columns as extra`() {

        val expected = listOf(
            ExpectedTableDef(
                "app.child_history", emptyList(), emptyList(), emptyList(),
                compositeForeignKeys = listOf(
                    ExpectedCompositeForeignKeyDef(
                        listOf(TableColumnName("parent_id"), TableColumnName("parent_version")),
                        "app.parent_history",
                        listOf(TableColumnName.id, TableColumnName("version"))
                    )
                ),
            )
        )
        val actual = listOf(
            ActualTableDef(
                "app.child_history",
                emptyList(),
                emptyList(),
                foreignKeys = listOf(
                    ActualForeignKeyDef(TableColumnName("parent_id"), "app.parent_history", "id"),
                    ActualForeignKeyDef(TableColumnName("parent_version"), "app.parent_history", "version"),
                ),
                indexes = emptyList(),
            )
        )

        val report = comparator.compare(expected, actual)

        assertThat(report.hasErrors).isFalse()
        assertThat(report.tables.single().extraForeignKeys).isEmpty()
        assertThat(report.tables.single().missingCompositeForeignKeys).isEmpty()

    }

    @Test
    fun `reports a missing composite foreign key as an error`() {

        val expected = listOf(
            ExpectedTableDef(
                "app.child_history", emptyList(), emptyList(), emptyList(),
                compositeForeignKeys = listOf(
                    ExpectedCompositeForeignKeyDef(
                        listOf(TableColumnName("parent_id"), TableColumnName("parent_version")),
                        "app.parent_history",
                        listOf(TableColumnName.id, TableColumnName("version"))
                    )
                ),
            )
        )
        val actual = listOf(
            ActualTableDef("app.child_history", emptyList(), listOf(TableColumnName.id, TableColumnName("version")), emptyList(), emptyList())
        )

        val report = comparator.compare(expected, actual)

        assertThat(report.hasErrors).isTrue()
        assertThat(report.tables.single().missingCompositeForeignKeys).hasSize(1)

    }

    @Test
    fun `reports a composite foreign key as missing when only one of its columns is present`() {

        val expected = listOf(
            ExpectedTableDef(
                "app.child_history", emptyList(), emptyList(), emptyList(),
                compositeForeignKeys = listOf(
                    ExpectedCompositeForeignKeyDef(
                        listOf(TableColumnName("parent_id"), TableColumnName("parent_version")),
                        "app.parent_history",
                        listOf(TableColumnName.id, TableColumnName("version"))
                    )
                ),
            )
        )
        val actual = listOf(
            ActualTableDef(
                "app.child_history",
                emptyList(),
                listOf(TableColumnName.id, TableColumnName("version")),
                foreignKeys = listOf(
                    ActualForeignKeyDef(TableColumnName("parent_id"), "app.parent_history", "id"),
                ),
                indexes = emptyList(),
            )
        )

        val report = comparator.compare(expected, actual)

        assertThat(report.hasErrors).isTrue()
        assertThat(report.tables.single().missingCompositeForeignKeys).hasSize(1)
        assertThat(report.tables.single().extraForeignKeys).isEmpty()

    }

    @Test
    fun `a table matching exactly has no errors and OK status`() {

        val table = ExpectedTableDef(
            "app.widget",
            listOf(ExpectedColumnDef(TableColumnName("name"), "text", nullable = false, isPrimaryKey = false)),
            emptyList(), emptyList()
        )
        val actualTable = ActualTableDef(
            "app.widget",
            listOf(ActualColumnDef(TableColumnName("name"), "text", nullable = false)),
            emptyList(), emptyList(), emptyList()
        )

        val report = comparator.compare(listOf(table), listOf(actualTable))

        assertThat(report.hasErrors).isFalse()
        assertThat(report.tables.single().status).isEqualTo(TableStatus.OK)

    }

    private fun compareIndexes(expected: List<ExpectedIndexDef>, actual: List<ActualIndexDef>): TableDiff =
        comparator.compare(
            listOf(ExpectedTableDef("app.widget", emptyList(), emptyList(), expected)),
            listOf(ActualTableDef("app.widget", emptyList(), emptyList(), emptyList(), actual))
        ).tables.single()

    private val lowercasedNameIndex = ExpectedIndexDef(
        "widget_Name_key",
        listOf(TableColumnName("type"), TableColumnName("name")),
        unique = true,
        lowercasedColumns = setOf(TableColumnName("name"))
    )

    @Test
    fun `matches an index with a lowercased column by name, as Postgres folds it`() {

        // Introspection cannot see the column behind an expression.
        val actual = ActualIndexDef("widget_name_key", listOf(TableColumnName("type")), unique = true, hasExpression = true)

        val diff = compareIndexes(listOf(lowercasedNameIndex), listOf(actual))

        assertThat(diff.status).isEqualTo(TableStatus.OK)

    }

    @Test
    fun `reports a missing lowercased index even when another index covers the same columns`() {

        val actual = ActualIndexDef("other_key", listOf(TableColumnName("type"), TableColumnName("name")), unique = true)

        val diff = compareIndexes(listOf(lowercasedNameIndex), listOf(actual))

        assertThat(diff.hasErrors).isTrue()
        assertThat(diff.missingIndexes).containsExactly(lowercasedNameIndex)
        assertThat(diff.extraIndexes).containsExactly("other_key")

    }

    @Test
    fun `reports a non-unique index under the name of a unique lowercased one as an error`() {

        val actual = ActualIndexDef("widget_name_key", listOf(TableColumnName("type")), unique = false, hasExpression = true)

        val diff = compareIndexes(listOf(lowercasedNameIndex), listOf(actual))

        assertThat(diff.hasErrors).isTrue()
        assertThat(diff.indexUniquenessMismatches).containsExactly(lowercasedNameIndex)
        assertThat(diff.missingIndexes).isEmpty()
        assertThat(diff.extraIndexes).isEmpty()

    }

    @Test
    fun `an expression index does not stand in for a plain index on its remaining columns`() {

        val plain = ExpectedIndexDef("widget_type_idx", listOf(TableColumnName("type")), unique = false)
        val actual = ActualIndexDef("widget_name_key", listOf(TableColumnName("type")), unique = true, hasExpression = true)

        val diff = compareIndexes(listOf(plain), listOf(actual))

        assertThat(diff.missingIndexes).containsExactly(plain)
        assertThat(diff.extraIndexes).containsExactly("widget_name_key")

    }

    @Test
    fun `matches a partial index by name, and a partial index does not stand in for a plain one`() {

        val columns = listOf(TableColumnName("type"))
        val partial = ExpectedIndexDef("widget_Type_key", columns, unique = true, conditionSql = "type IN ('A')")
        val plain = ExpectedIndexDef("widget_type_idx", columns, unique = false)
        val actual = ActualIndexDef("widget_type_key", columns, unique = true, isPartial = true)

        assertThat(compareIndexes(listOf(partial), listOf(actual)).status).isEqualTo(TableStatus.OK)

        val diff = compareIndexes(listOf(plain), listOf(actual))

        assertThat(diff.missingIndexes).containsExactly(plain)
        assertThat(diff.extraIndexes).containsExactly("widget_type_key")

    }

}
