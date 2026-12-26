package org.maiaframework.gen.renderers

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.maiaframework.gen.spec.AbstractSpec
import org.maiaframework.gen.spec.definition.AppKey
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import java.io.File

class CreateTableSqlRendererTest {

    @Test
    fun `renders columns, types, nullability, PK, FK and index for a plain entity hierarchy`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val parent = entity("com.example", "Parent") {
                field("name", FieldTypes.string) { lengthConstraint(max = 50) }
            }

            val child = entity("com.example", "Child") {
                field("title", FieldTypes.string) { lengthConstraint(max = 100); nullable() }
                field("count", FieldTypes.int)
                foreignKey("parentId", parent)
                index { withFieldAscending("count") }
            }

        }

        val renderer = CreateTableSqlRenderer(spec.modelDef.rootEntityHierarchies, "create_tables.sql")
        renderer.renderToDir(tempDir)

        val sql = tempDir.resolve("create_tables.sql").readText()

        assertThat(sql).contains("CREATE TABLE test.parent (")
        // FieldTypes.string always maps to JdbcCompatibleType.text (never .varchar), so a
        // lengthConstraint currently has no effect on the emitted column type or size suffix.
        // This is current, real behavior being characterized here, not an assumption.
        assertThat(sql).contains("name text NOT NULL")
        assertThat(sql).contains("CREATE TABLE test.child (")
        assertThat(sql).contains("title text NULL")
        assertThat(sql).contains("count integer NOT NULL")
        // Surrogate PKs are `uuid`, and a foreign key field name gets an extra "_id" suffix
        // appended on top of its own camelCase-to-snake_case conversion when the referenced
        // entity has a surrogate primary key (see ForeignKeyFieldDefBuilder.tableColumnName).
        assertThat(sql).contains("parent_id_id uuid NOT NULL REFERENCES test.parent(id)")
        assertThat(sql).contains("PRIMARY KEY(id)")
        assertThat(sql).containsPattern("CREATE INDEX \\w+ ON test\\.child\\(count\\);")

    }

    @Test
    fun `renders BigDecimal columns as NUMERIC with precision and scale`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val priced = entity("com.example", "Priced") {
                field("amount", FieldTypes.bigDecimal)
                field("rate", FieldTypes.bigDecimal(10, 2)) { nullable() }
            }

        }

        val renderer = CreateTableSqlRenderer(spec.modelDef.rootEntityHierarchies, "create_tables.sql")
        renderer.renderToDir(tempDir)

        val sql = tempDir.resolve("create_tables.sql").readText()

        assertThat(sql).contains("amount NUMERIC(19,4) NOT NULL")
        assertThat(sql).contains("rate NUMERIC(10,2) NULL")

    }


    @Test
    fun `renders a single merged table with a type_discriminator column for a subclass hierarchy`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val vehicle = entity("com.example", "Vehicle") {
                typeDiscriminator("VEHICLE")
                field("name", FieldTypes.string) { lengthConstraint(max = 50) }
            }

            val car = entity("com.example", "Car") {
                superclass(vehicle)
                typeDiscriminator("CAR")
                field("doors", FieldTypes.int)
            }

        }

        val renderer = CreateTableSqlRenderer(spec.modelDef.rootEntityHierarchies, "create_tables.sql")
        renderer.renderToDir(tempDir)

        val sql = tempDir.resolve("create_tables.sql").readText()

        assertThat(sql).contains("CREATE TABLE test.vehicle (")
        assertThat(sql).doesNotContain("CREATE TABLE test.car (")
        assertThat(sql).contains("type_discriminator text not null")
        assertThat(sql).contains("name text NOT NULL")
        // Subclass-only fields are merged into the shared table and become nullable,
        // since they only apply to rows of that subclass's type_discriminator.
        assertThat(sql).contains("doors integer NULL")

    }

    @Test
    fun `renders a separate history table for a recordVersionHistory entity`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val base = entity("com.example", "Base") {
                field("name", FieldTypes.string) { lengthConstraint(max = 50) }
            }

        }

        val renderer = CreateTableSqlRenderer(spec.modelDef.rootEntityHierarchies, "create_tables.sql")
        renderer.renderToDir(tempDir)

        val sql = tempDir.resolve("create_tables.sql").readText()

        assertThat(sql).contains("CREATE TABLE test.base (")
        assertThat(sql).contains("CREATE TABLE test.base_history (")

        // Scope these assertions to the base_history table's own CREATE TABLE block, not just
        // anywhere in the file, so they can't accidentally pass by matching the base table instead.
        val historyTableBlock = sql.substringAfter("CREATE TABLE test.base_history (").substringBefore(");")

        // The history table adds a change_type column (recording insert/update/delete) that the
        // base table does not have.
        assertThat(historyTableBlock).contains("change_type text NOT NULL")
        // The history table's PK is composite (id, version) — one row per version — unlike the
        // base table's single-column PRIMARY KEY(id).
        assertThat(historyTableBlock).contains("PRIMARY KEY(id, version)")
        assertThat(sql.substringAfter("CREATE TABLE test.base (").substringBefore(");")).doesNotContain("change_type")

    }

    @Test
    fun `renders an exclusion constraint for a hasSingleEffectiveRecord entity with effective timestamps`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val widget = entity("com.example", "Widget", recordVersionHistory = false) {
                withEffectiveTimestamps(hasSingleEffectiveRecord = true)
                field("category", FieldTypes.string) { lengthConstraint(max = 50) }
                index { withFieldAscending("category") }
            }

            val vehicle = entity("com.example", "Vehicle", recordVersionHistory = false) {
                typeDiscriminator("VEHICLE")
                withEffectiveTimestamps(hasSingleEffectiveRecord = true)
                field("category", FieldTypes.string) { lengthConstraint(max = 50) }
                index { withFieldAscending("category") }
            }

            val car = entity("com.example", "Car", recordVersionHistory = false) {
                superclass(vehicle)
                typeDiscriminator("CAR")
                field("doors", FieldTypes.int)
            }

        }

        val renderer = CreateTableSqlRenderer(spec.modelDef.rootEntityHierarchies, "create_tables.sql")
        renderer.renderToDir(tempDir)

        val sql = tempDir.resolve("create_tables.sql").readText()

        // A hasSingleEffectiveRecord entity needs the btree_gist extension for its exclusion constraint.
        assertThat(sql).contains("CREATE EXTENSION IF NOT EXISTS btree_gist;")

        assertThat(sql).contains("CREATE TABLE test.widget (")
        assertThat(sql).contains("effective_range tstzrange not null default tstzrange(now(), null)")
        assertThat(sql).containsPattern("CREATE INDEX \\w+ ON test\\.widget\\(category\\);")
        // The exclusion constraint prevents overlapping effective ranges for the same key columns.
        assertThat(sql).containsPattern(
            "ALTER TABLE test\\.widget ADD CONSTRAINT \\w+_excl EXCLUDE USING gist \\(category WITH =, effective_range WITH &&\\);"
        )

        // For a subclass hierarchy, the exclusion constraint's key columns must also include
        // type_discriminator, since rows for different subclasses don't conflict with each other.
        assertThat(sql).contains("CREATE TABLE test.vehicle (")
        assertThat(sql).containsPattern("CREATE INDEX \\w+ ON test\\.vehicle\\(category, type_discriminator\\);")
        assertThat(sql).containsPattern(
            "ALTER TABLE test\\.vehicle ADD CONSTRAINT \\w+_excl EXCLUDE USING gist \\(category WITH =, type_discriminator WITH =, effective_range WITH &&\\);"
        )

        // Regression guard: ExpectedSchemaExtractor tracks the exclusion constraint's supporting
        // index separately from the plain `indexes` list precisely so CreateTableSqlRenderer (which
        // reuses that list both to render CREATE INDEX statements and to decide what needs an
        // exclusion constraint) doesn't double up — rendering a spurious CREATE INDEX for the "_excl"
        // index itself, and then a second, malformed "_excl_excl" exclusion constraint over it.
        assertThat(sql).doesNotContain("_excl_excl")
        assertThat(sql.split("CREATE INDEX")).hasSize(3) // one per widget/vehicle index, plus the split's leading segment

    }

    @Test
    fun `renders a composite foreign key constraint when a history entity FKs another history entity`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {
            val parent = entity("com.example", "Parent") {
                field("name", FieldTypes.string) { lengthConstraint(max = 50) }
            }
            val child = entity("com.example", "Child") {
                foreignKey("parent", parent)
            }
        }

        val renderer = CreateTableSqlRenderer(spec.modelDef.rootEntityHierarchies, "create_tables.sql")
        renderer.renderToDir(tempDir)

        val sql = tempDir.resolve("create_tables.sql").readText()

        assertThat(sql).contains(
            "ALTER TABLE test.child_history ADD CONSTRAINT child_history_parent_id_fkey " +
                "FOREIGN KEY (parent_id, parent_version) REFERENCES test.parent_history(id, version);"
        )

        val childHistoryBlock = sql.substringAfter("CREATE TABLE test.child_history (").substringBefore(");")
        assertThat(childHistoryBlock).doesNotContain("REFERENCES test.parent(id)")

    }

    @Test
    fun `renders a composite foreign key constraint with an explicit constraint name`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {
            val parent = entity("com.example", "Parent") {
                field("name", FieldTypes.string) { lengthConstraint(max = 50) }
            }
            val child = entity("com.example", "Child") {
                foreignKey("parent", parent) { constraintName("child_parent_fkey") }
            }
        }

        val renderer = CreateTableSqlRenderer(spec.modelDef.rootEntityHierarchies, "create_tables.sql")
        renderer.renderToDir(tempDir)

        val sql = tempDir.resolve("create_tables.sql").readText()

        assertThat(sql).contains(
            "ALTER TABLE test.child_history ADD CONSTRAINT child_parent_fkey " +
                "FOREIGN KEY (parent_id, parent_version) REFERENCES test.parent_history(id, version);"
        )

    }

    @Test
    fun `renders a check constraint for each column that needs a Subtype presence rule, and for no other`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val vehicle = entity("com.example", "Vehicle", recordVersionHistory = false) {
                isAbstract = true
                field("name", FieldTypes.string)
                field("note", FieldTypes.string) { nullable() }
            }

            val truck = entity("com.example", "Truck", recordVersionHistory = false) {
                superclass(vehicle)
                typeDiscriminator("TRUCK")
                field("payload", FieldTypes.int)
                field("wheels", FieldTypes.int)
                field("colour", FieldTypes.string) { nullable() }
            }

            val car = entity("com.example", "Car", recordVersionHistory = false) {
                superclass(vehicle)
                typeDiscriminator("CAR")
                field("boot", FieldTypes.int) { nullable() }
                field("wheels", FieldTypes.int)
                field("colour", FieldTypes.string) { nullable() }
            }

        }

        val sql = renderSql(spec, tempDir)

        assertThat(sql.lines().dropWhile { !it.contains("PRIMARY KEY") }).startsWith(
            "    PRIMARY KEY(id),",
            "    CONSTRAINT vehicle_type_discriminator_chk CHECK (type_discriminator IN ('CAR', 'TRUCK')),",
            "    CONSTRAINT vehicle_boot_chk CHECK (type_discriminator NOT IN ('TRUCK') OR boot IS NULL),",
            "    CONSTRAINT vehicle_payload_chk CHECK ((type_discriminator NOT IN ('TRUCK') OR payload IS NOT NULL) AND (type_discriminator NOT IN ('CAR') OR payload IS NULL)),",
            "    CONSTRAINT vehicle_wheels_chk CHECK (type_discriminator NOT IN ('CAR', 'TRUCK') OR wheels IS NOT NULL)",
            ");",
        )

    }

    @Test
    fun `renders no check constraint for an Entity without subtypes`(@TempDir tempDir: File) {

        val spec = object : AbstractSpec(AppKey("Test")) {

            val vehicle = entity("com.example", "Vehicle") {
                typeDiscriminator("VEHICLE")
                field("note", FieldTypes.string) { nullable() }
            }

        }

        assertThat(renderSql(spec, tempDir)).doesNotContain("CHECK")

    }

    @Test
    fun `shortens a check constraint name that is too long to a stable, unique one`(@TempDir tempDir: File) {

        val longFieldName = "aFieldWithANameThatIsMuchTooLongToFitWithinTheLimitOfPostgresNumber"

        class LongNamesSpec : AbstractSpec(AppKey("Test")) {

            val vehicle = entity("com.example", "Vehicle", recordVersionHistory = false) {
                isAbstract = true
            }

            val car = entity("com.example", "Car", recordVersionHistory = false) {
                superclass(vehicle)
                typeDiscriminator("CAR")
                field("${longFieldName}A", FieldTypes.int)
                field("${longFieldName}B", FieldTypes.int)
                field("x".repeat(51), FieldTypes.int)
                field("y".repeat(52), FieldTypes.int)
            }

        }

        fun constraintNames() = Regex("CONSTRAINT (\\w+) CHECK").findAll(renderSql(LongNamesSpec(), tempDir)).map { it.groupValues[1] }.toList()

        val names = constraintNames()

        assertThat(names).hasSize(5).doesNotHaveDuplicates().allSatisfy { assertThat(it).hasSizeLessThanOrEqualTo(63) }
        // Exactly at the limit, so it is left alone. The literals after it pin the hash, which existing databases depend on.
        assertThat(names).contains("vehicle_${"x".repeat(51)}_chk")
        assertThat(names).contains("vehicle_yyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyy_d0056784")
        assertThat(constraintNames()).isEqualTo(names)

    }

    private fun renderSql(spec: AbstractSpec, dir: File): String {

        CreateTableSqlRenderer(spec.modelDef.rootEntityHierarchies, "create_tables.sql").renderToDir(dir)
        return dir.resolve("create_tables.sql").readText()

    }

}
