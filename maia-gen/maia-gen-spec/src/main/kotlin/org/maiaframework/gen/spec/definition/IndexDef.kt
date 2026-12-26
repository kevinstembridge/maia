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
    val limitedToSubtype: TypeDiscriminator? = null
) {


    val entityFieldDefs: List<EntityFieldDef> = this.indexFieldDefs.map { it.entityFieldDef }


    val fieldCount: Int = this.indexFieldDefs.size


    val isMultiField = fieldCount > 1


    val classFieldDefs: List<ClassFieldDef> = entityFieldDefs.map { it.classFieldDef }


    val hasLowercasedFields = indexFieldDefs.any { it.isLowercased }


    val isPartial = conditionDef != null || limitedToSubtype != null


    /**
     * True for a Database Index with lowercased fields or a condition. It is more than a list of columns, so it keeps its
     * declared column order and is recognised in the database by its name.
     */
    val isExpressionOrPartial = hasLowercasedFields || isPartial


    val indexName = indexName ?: createIndexName()


    /**
     * What follows "By" in the names of the lookups generated for this Database Index, e.g. "CategoryAndNameIgnoreCase".
     */
    val lookupName = entityFieldDefs.joinToString("And") { it.classFieldName.firstToUpper() } +
        if (hasLowercasedFields) "IgnoreCase" else ""


    fun isLowercased(entityFieldDef: EntityFieldDef): Boolean =
        indexFieldDefs.any { it.isLowercased && it.entityFieldDef == entityFieldDef }


    val isForIdAndVersion = setOf(ClassFieldName.id, ClassFieldName.version) == indexFieldDefs.map { it.entityFieldDef.classFieldName }.toSet()


    private fun createIndexName(): IndexName {

        val uniquePrefix = if (isUnique) "u" else ""
        val fieldNames = indexFieldDefs.joinToString("_") { fd -> fd.databaseColumnName.toValidJavaIdentifier() }

        return IndexName("${entityBaseName.toSnakeCase()}_${fieldNames}_${uniquePrefix}idx")

    }


    fun asNonUnique(): IndexDef {

        return if (isUnique) {
            IndexDef(
                entityBaseName,
                indexName.replaceUidxSuffix(),
                indexFieldDefs,
                isUnique = false,
                isSparse,
                expireAfterSeconds,
                withExistsEndpoint,
                withPreAuthorize,
                conditionDef,
                limitedToSubtype
            )
        } else {
            this
        }

    }


    fun withNamePrefix(prefix: String): IndexDef {

        return IndexDef(
            entityBaseName,
            IndexName("${prefix}_${indexName.value}"),
            indexFieldDefs,
            isUnique,
            isSparse,
            expireAfterSeconds,
            withExistsEndpoint,
            withPreAuthorize,
            conditionDef,
            limitedToSubtype
        )

    }


}
