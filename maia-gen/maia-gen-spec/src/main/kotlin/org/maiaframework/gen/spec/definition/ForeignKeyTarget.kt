package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.definition.lang.FieldType
import org.maiaframework.jdbc.TableName

/**
 * What a foreign key needs to know about the Entity it points at. A Self-reference is declared while that Entity is
 * still being built, so these are known up front and the [entityDef] is bound once it exists.
 */
class ForeignKeyTarget private constructor(
    val entityBaseName: EntityBaseName,
    val tableName: TableName,
    val primaryKeyFieldType: FieldType,
    val hasSurrogatePrimaryKey: Boolean,
    val isSelfReference: Boolean,
    private var boundEntityDef: EntityDef?
) {


    val entityDef: EntityDef
        get() = checkNotNull(boundEntityDef) { "The EntityDef of the Self-reference to $entityBaseName has not been built yet." }


    /** Ignored by any other Entity that carries the same field, such as the History entity. */
    internal fun bind(entityDef: EntityDef) {

        if (isSelfReference && boundEntityDef == null && entityDef.entityBaseName == entityBaseName) {
            boundEntityDef = entityDef
        }

    }


    companion object {


        fun of(entityDef: EntityDef) = ForeignKeyTarget(
            entityDef.entityBaseName,
            entityDef.tableName,
            entityDef.primaryKeyFields.first().classFieldDef.fieldType,
            entityDef.hasSurrogatePrimaryKey,
            isSelfReference = false,
            entityDef
        )


        fun self(
            entityBaseName: EntityBaseName,
            tableName: TableName,
            primaryKeyFields: List<EntityFieldDef>
        ) = ForeignKeyTarget(
            entityBaseName,
            tableName,
            primaryKeyFields.first().classFieldDef.fieldType,
            primaryKeyFields.size == 1 && primaryKeyFields.first().isPrimaryKey.isSurrogate,
            isSelfReference = true,
            boundEntityDef = null
        )


    }


}
