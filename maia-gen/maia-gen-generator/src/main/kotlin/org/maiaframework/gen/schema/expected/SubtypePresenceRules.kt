package org.maiaframework.gen.schema.expected

import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityHierarchy
import org.maiaframework.gen.spec.definition.jdbc.PostgresIdentifiers
import org.maiaframework.gen.spec.definition.jdbc.TableColumnName


/** The check constraints that enforce the Subtype presence rules of an Entity hierarchy. See ADR 0018. */
object SubtypePresenceRules {


    /** The type discriminator's constraint, then those of the nullable [columns] in their order. Empty for an Entity without subtypes. */
    fun checkConstraintsFor(
        entityHierarchy: EntityHierarchy,
        columns: List<ExpectedColumnDef>
    ): List<ExpectedCheckConstraintDef> {

        val concreteEntityDefs = entityHierarchy.concreteEntityDefs

        if (!entityHierarchy.hasSubclasses() || concreteEntityDefs.isEmpty()) {
            return emptyList()
        }

        val tableName = entityHierarchy.entityDef.tableName.rawTableName

        val typeDiscriminatorConstraint = ExpectedCheckConstraintDef(
            name = constraintName(tableName, TableColumnName.typeDiscriminator),
            conditionSql = "${TableColumnName.typeDiscriminator} IN (${typesCsv(concreteEntityDefs)})"
        )

        val columnConstraints = columns
            .filter { it.nullable }
            .mapNotNull { column ->
                conditionSqlFor(column.name, concreteEntityDefs)?.let {
                    ExpectedCheckConstraintDef(constraintName(tableName, column.name), it)
                }
            }

        return listOf(typeDiscriminatorConstraint).plus(columnConstraints)

    }


    /**
     * Null if the column is optional for every type. An unknown type satisfies the condition, so that only the type
     * discriminator's own constraint refuses it.
     */
    private fun conditionSqlFor(columnName: TableColumnName, concreteEntityDefs: List<EntityDef>): String? {

        val entityDefsByPresence = concreteEntityDefs.groupBy { presenceOf(columnName, it) }

        val conditions = listOfNotNull(
            entityDefsByPresence[Presence.REQUIRED]?.let { "${isNotOneOf(it)} OR $columnName IS NOT NULL" },
            entityDefsByPresence[Presence.ABSENT]?.let { "${isNotOneOf(it)} OR $columnName IS NULL" }
        )

        return conditions.singleOrNull()
            ?: conditions.joinToString(" AND ") { "($it)" }.ifEmpty { null }

    }


    private fun presenceOf(columnName: TableColumnName, entityDef: EntityDef): Presence {

        // By column name, because siblings may each declare a field for the same column.
        val fieldDefs = entityDef.allEntityFields.filter { it.tableColumnName == columnName && !it.isDerived.value }

        return when {
            fieldDefs.isEmpty() -> Presence.ABSENT
            fieldDefs.all { it.nullable } -> Presence.OPTIONAL
            else -> Presence.REQUIRED
        }

    }


    private fun isNotOneOf(entityDefs: List<EntityDef>) = "${TableColumnName.typeDiscriminator} NOT IN (${typesCsv(entityDefs)})"


    /** These are never declared, so there would be nothing in the Spec to rename if one were too long. */
    private fun constraintName(tableName: String, columnName: TableColumnName) =
        PostgresIdentifiers.shortenIfTooLong("${tableName}_${columnName}_chk")


    private fun typesCsv(entityDefs: List<EntityDef>): String {

        return entityDefs
            .map { it.typeDiscriminator.value }
            .sorted()
            .joinToString(", ") { "'${it.replace("'", "''")}'" }

    }


    private enum class Presence { REQUIRED, OPTIONAL, ABSENT }


}
