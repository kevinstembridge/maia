package org.maiaframework.gen.spec.definition.builders

import org.maiaframework.gen.spec.definition.Description
import org.maiaframework.gen.spec.definition.EntityBaseName
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityFieldDef
import org.maiaframework.gen.spec.definition.FieldDisplayName
import org.maiaframework.gen.spec.definition.ForeignKeyFieldDef
import org.maiaframework.gen.spec.definition.ForeignKeyTarget
import org.maiaframework.gen.spec.definition.FormPlaceholderText
import org.maiaframework.gen.spec.definition.SearchableDtoDef
import org.maiaframework.gen.spec.definition.TypeaheadDef
import org.maiaframework.gen.spec.definition.flags.IsCreatableByUser
import org.maiaframework.gen.spec.definition.flags.IsDeltaField
import org.maiaframework.gen.spec.definition.flags.IsDeltaKey
import org.maiaframework.gen.spec.definition.flags.IsDerived
import org.maiaframework.gen.spec.definition.flags.IsEditableByUser
import org.maiaframework.gen.spec.definition.jdbc.TableColumnName
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldName
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import org.maiaframework.gen.spec.definition.lang.Nullability
import org.maiaframework.gen.spec.definition.lang.PackageName


/** The options shared by `foreignKey()` and `foreignKeySelfReference()`. */
@MaiaDslMarker
abstract class AbstractForeignKeyFieldDefBuilder(
    private val foreignKeyFieldName: ClassFieldName
) {


    private var displayName: FieldDisplayName? = null


    private var formPlaceholderText: FormPlaceholderText? = null


    protected var typeaheadDef: TypeaheadDef? = null


    private var searchableDtoDef: SearchableDtoDef? = null


    private var searchTermFieldName: String? = null


    private var modifiableBySystem: Boolean = false


    private var isEditableByUser: IsEditableByUser = IsEditableByUser.FALSE


    private var providedTableColumnName: TableColumnName? = null


    private var constraintName: String? = null


    private var isCreatableByUser: IsCreatableByUser = IsCreatableByUser.TRUE


    protected var nullability: Nullability = Nullability.NOT_NULLABLE


    protected fun buildEntityFieldDef(
        target: ForeignKeyTarget,
        entityBaseName: EntityBaseName,
        packageName: PackageName
    ): EntityFieldDef {

        val foreignKeyFieldDef = ForeignKeyFieldDef(
            foreignKeyFieldName,
            target,
            typeaheadDef,
            searchableDtoDef,
            searchTermFieldName,
            constraintName
        )

        val classFieldDef = ClassFieldDef(
            foreignKeyFieldName,
            annotationDefs = sortedSetOf(),
            description = Description("Foreign key to the ${target.entityBaseName} entity. (table = ${target.tableName})"),
            displayName = displayName,
            fieldType = FieldTypes.foreignKey(foreignKeyFieldDef),
            formPlaceholderText = formPlaceholderText,
            isConstructorOnly = false,
            isCreatableByUser = this.isCreatableByUser,
            isEditableByUser = this.isEditableByUser,
            isModifiableBySystem = this.modifiableBySystem,
            isPrivateProperty = false,
            nullability = this.nullability,
            providedValidationConstraints = sortedSetOf(),
            typeaheadDef = this.typeaheadDef
        )

        return EntityFieldDef(
            entityBaseName,
            packageName,
            classFieldDef,
            isDeltaField = IsDeltaField.FALSE,
            isDeltaKey = IsDeltaKey.FALSE,
            isDerived = IsDerived.FALSE,
            providedTableColumnName = providedTableColumnName ?: defaultTableColumnName(target),
        )

    }


    private fun defaultTableColumnName(target: ForeignKeyTarget) = TableColumnName(
        if (target.hasSurrogatePrimaryKey) {
            foreignKeyFieldName.withSuffix("_id").toSnakeCase()
        } else {
            foreignKeyFieldName.toSnakeCase()
        }
    )


    fun modifiableBySystem() {

        this.modifiableBySystem = true

    }


    fun editableByUser() {

        this.isEditableByUser = IsEditableByUser.TRUE

    }


    fun fieldDisplayName(fieldDisplayName: String) {

        this.displayName = FieldDisplayName(fieldDisplayName)

    }


    fun formPlaceholderText(text: String) {

        this.formPlaceholderText = FormPlaceholderText(text)

    }


    fun tableColumnName(name: String) {

        this.providedTableColumnName = TableColumnName(name)

    }


    fun constraintName(name: String) {

        this.constraintName = name

    }


    fun notCreatableByUser() {

        this.isCreatableByUser = IsCreatableByUser.FALSE

    }


    internal abstract fun build(
        entityBaseName: EntityBaseName,
        packageName: PackageName,
        selfTarget: () -> ForeignKeyTarget
    ): EntityFieldDef


}


class ForeignKeyFieldDefBuilder(
    foreignKeyFieldName: ClassFieldName,
    private val foreignKeyEntityDef: EntityDef
) : AbstractForeignKeyFieldDefBuilder(foreignKeyFieldName) {


    fun nullable() {

        this.nullability = Nullability.NULLABLE

    }


    fun typeaheadField(typeaheadDef: TypeaheadDef) {

        this.typeaheadDef = typeaheadDef

    }


    fun buildEntityFieldDef(
        entityBaseName: EntityBaseName,
        packageName: PackageName
    ): EntityFieldDef {

        return buildEntityFieldDef(ForeignKeyTarget.of(foreignKeyEntityDef), entityBaseName, packageName)

    }


    override fun build(
        entityBaseName: EntityBaseName,
        packageName: PackageName,
        selfTarget: () -> ForeignKeyTarget
    ): EntityFieldDef = buildEntityFieldDef(entityBaseName, packageName)


}


/** A Self-reference is always nullable and has no typeahead. */
class ForeignKeySelfReferenceFieldDefBuilder(
    foreignKeyFieldName: ClassFieldName
) : AbstractForeignKeyFieldDefBuilder(foreignKeyFieldName) {


    init {
        this.nullability = Nullability.NULLABLE
    }


    override fun build(
        entityBaseName: EntityBaseName,
        packageName: PackageName,
        selfTarget: () -> ForeignKeyTarget
    ): EntityFieldDef = buildEntityFieldDef(selfTarget(), entityBaseName, packageName)


}
