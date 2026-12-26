package org.maiaframework.gen.spec.definition


import org.maiaframework.domain.types.TypeDiscriminator
import org.maiaframework.gen.spec.definition.flags.WithPreAuthorize
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldName


class IndexDef(
    private val entityBaseName: EntityBaseName,
    indexName: IndexName? = null,
    val indexFieldDefs: List<IndexFieldDef>,
    val isUnique: Boolean,
    val isSparse: Boolean,
    val expireAfterSeconds: Long? = null,
    val withExistsEndpoint: Boolean = false,
    val withPreAuthorize: WithPreAuthorize? = null,
    /** Null unless the Database Index covers only the rows with some values of an enum field. */
    val conditionDef: IndexConditionDef? = null,
    /** Null unless the Database Index covers only the rows of the subtype that declares it. */
    val limitedToSubtype: TypeDiscriminator? = null,
    /** True if two rows clash when both have a null in the same field. Otherwise a row with a null clashes with nothing. */
    val nullsEqual: Boolean = false
) {


    val entityFieldDefs: List<EntityFieldDef> = this.indexFieldDefs.map { it.entityFieldDef }


    val fieldCount: Int = this.indexFieldDefs.size


    val isMultiField = fieldCount > 1


    val classFieldDefs: List<ClassFieldDef> = entityFieldDefs.map { it.classFieldDef }


    val hasLowercasedFields = indexFieldDefs.any { it.isLowercased }


    val isPartial = conditionDef != null || limitedToSubtype != null


    /**
     * True for a Database Index with lowercased fields or a condition, or that treats nulls as equal. It is more than a list
     * of columns, so it keeps its declared column order and is recognised in the database by its name.
     */
    val isMatchedByName = hasLowercasedFields || isPartial || nullsEqual


    val indexName = indexName ?: createIndexName()


    /**
     * What follows "By" in the names of the lookups generated for this Database Index, e.g. "CategoryAndNameIgnoreCase".
     */
    val lookupName = entityFieldDefs.joinToString("And") { it.classFieldName.firstToUpper() } +
        if (hasLowercasedFields) "IgnoreCase" else ""


    fun isLowercased(entityFieldDef: EntityFieldDef): Boolean =
        indexFieldDefs.any { it.isLowercased && it.entityFieldDef == entityFieldDef }


    /** True if a lookup on this Database Index accepts a null for the field, and matches it to a row that has null there. */
    fun matchesNull(entityFieldDef: EntityFieldDef): Boolean = nullsEqual && entityFieldDef.nullable


    /** The Kotlin type of the field as a parameter of this Database Index's lookups. */
    fun lookupParameterType(entityFieldDef: EntityFieldDef): String =
        "${entityFieldDef.classFieldDef.fqcn.uqcn}" + if (matchesNull(entityFieldDef)) "?" else ""


    /** Whether both would create the same Database Index in the table of a hierarchy, if they have the same name. */
    fun isSameInDatabaseAs(other: IndexDef): Boolean {

        fun IndexDef.definition() = listOf(
            indexFieldDefs.map { it.databaseColumnName to it.isLowercased },
            isUnique,
            conditionDef?.let { it.entityFieldDef.tableColumnName to it.enumValueNames },
            limitedToSubtype,
            nullsEqual
        )

        return this.definition() == other.definition()

    }


    val isForIdAndVersion = setOf(ClassFieldName.id, ClassFieldName.version) == indexFieldDefs.map { it.entityFieldDef.classFieldName }.toSet()


    private fun createIndexName(): IndexName {

        val uniquePrefix = if (isUnique) "u" else ""
        val fieldNames = indexFieldDefs.joinToString("_") { fd -> fd.databaseColumnName.toValidJavaIdentifier() }

        return IndexName("${entityBaseName.toSnakeCase()}_${fieldNames}_${uniquePrefix}idx")

    }


    fun asNonUnique(): IndexDef {

        return if (isUnique) copy(indexName = indexName.replaceUidxSuffix(), isUnique = false) else this

    }


    fun withNamePrefix(prefix: String): IndexDef {

        return copy(indexName = IndexName("${prefix}_${indexName.value}"))

    }


    private fun copy(
        indexName: IndexName,
        isUnique: Boolean = this.isUnique
    ): IndexDef {

        return IndexDef(
            entityBaseName = this.entityBaseName,
            indexName = indexName,
            indexFieldDefs = this.indexFieldDefs,
            isUnique = isUnique,
            isSparse = this.isSparse,
            expireAfterSeconds = this.expireAfterSeconds,
            withExistsEndpoint = this.withExistsEndpoint,
            withPreAuthorize = this.withPreAuthorize,
            conditionDef = this.conditionDef,
            limitedToSubtype = this.limitedToSubtype,
            nullsEqual = this.nullsEqual
        )

    }


}
