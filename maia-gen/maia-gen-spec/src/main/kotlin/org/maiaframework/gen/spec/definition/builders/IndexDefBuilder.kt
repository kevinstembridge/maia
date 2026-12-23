package org.maiaframework.gen.spec.definition.builders

import org.maiaframework.gen.spec.definition.*
import org.maiaframework.gen.spec.definition.flags.WithPreAuthorize
import org.maiaframework.gen.spec.definition.lang.FieldType
import org.maiaframework.gen.spec.definition.lang.StringFieldType
import org.maiaframework.gen.spec.definition.lang.StringTypeFieldType
import org.maiaframework.gen.spec.definition.lang.StringValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.UrlFieldType
import org.maiaframework.domain.persist.SortDirection
import java.util.concurrent.TimeUnit


@MaiaDslMarker
class IndexDefBuilder(
    private val entityBaseName: EntityBaseName
) {

    private val sortDirectionByFieldName = LinkedHashMap<String, SortDirection>()
    private val lowercasedFieldNames = mutableSetOf<String>()
    private var indexName: IndexName? = null
    private var unique: Boolean = false
    private var sparse: Boolean = false
    private var expireAfterSeconds: Long? = null
    private var withExistsEndpoint: Boolean = false
    private var withPreAuthorize: WithPreAuthorize? = null


    fun indexName(indexName: String) {

        this.indexName = IndexName(indexName)

    }


    fun withFieldAscending(fieldName: String): IndexDefBuilder {

        this.sortDirectionByFieldName[fieldName] = SortDirection.asc
        return this

    }


    fun withFieldDescending(fieldName: String): IndexDefBuilder {

        this.sortDirectionByFieldName[fieldName] = SortDirection.desc
        return this

    }


    /**
     * Compares this text field ignoring letter case, so that values differing only in case clash.
     * The index must be unique and named, and its columns keep the order they are declared in.
     */
    fun withFieldLowercased(fieldName: String): IndexDefBuilder {

        withFieldAscending(fieldName)
        this.lowercasedFieldNames.add(fieldName)
        return this

    }


    fun unique(): IndexDefBuilder {

        this.unique = true
        return this

    }


    fun sparse(): IndexDefBuilder {

        this.sparse = true
        return this

    }


    fun build(entityFieldDefs: List<EntityFieldDef>): IndexDef {

        val entityFieldIndexDefs = entityFieldDefs
                .asSequence()
                .filter { entityFieldDef -> this.sortDirectionByFieldName.containsKey(entityFieldDef.classFieldDef.classFieldName.value) }
                .map { entityFieldDef ->
                    val fieldName = entityFieldDef.classFieldDef.classFieldName.value
                    IndexFieldDef(
                        entityFieldDef,
                        this.sortDirectionByFieldName[fieldName]!!,
                        isLowercased = fieldName in this.lowercasedFieldNames
                    )
                }.toList()

        // A plain index has its columns in the Entity's field order. A lowercased one keeps the declared order.
        val indexFieldDefs = if (this.lowercasedFieldNames.isEmpty()) {
            entityFieldIndexDefs
        } else {
            val declaredFieldNames = this.sortDirectionByFieldName.keys.toList()
            entityFieldIndexDefs.sortedBy { declaredFieldNames.indexOf(it.entityFieldDef.classFieldDef.classFieldName.value) }
        }

        val resolvedFieldNames = indexFieldDefs.map { it.entityFieldDef.classFieldDef.classFieldName.value }.toSet()
        val unresolvedFieldNames = sortDirectionByFieldName.keys - resolvedFieldNames
        if (unresolvedFieldNames.isNotEmpty()) {
            throw IllegalStateException("An index definition for entity '$entityBaseName' declares fields named $unresolvedFieldNames that do not exist on the entity. The entity's fields are named ${entityFieldDefs.map { it.classFieldName }}.")
        }

        validateLowercasedFields(indexFieldDefs)

        return IndexDef(
            this.entityBaseName,
            this.indexName,
            indexFieldDefs,
            this.unique,
            this.sparse,
            this.expireAfterSeconds,
            this.withExistsEndpoint,
            this.withPreAuthorize
        )

    }


    private fun validateLowercasedFields(indexFieldDefs: List<IndexFieldDef>) {

        if (this.lowercasedFieldNames.isEmpty()) {
            return
        }

        val name = this.indexName
            ?: throw ModelDefinitionException("An index on entity '$entityBaseName' lowercases fields ${this.lowercasedFieldNames}, so it needs an explicit name. Add indexName(\"...\") to it.")

        if (!this.unique) {
            throw ModelDefinitionException("Index '$name' on entity '$entityBaseName' lowercases fields ${this.lowercasedFieldNames}, so it must be unique. Add unique() to it.")
        }

        indexFieldDefs
            .filter { it.isLowercased }
            .forEach { indexFieldDef ->
                val fieldDef = indexFieldDef.entityFieldDef.classFieldDef
                if (!fieldDef.fieldType.isText()) {
                    throw ModelDefinitionException("Index '$name' on entity '$entityBaseName' lowercases field '${fieldDef.classFieldName}', which is not text.")
                }
            }

    }


    private fun FieldType.isText(): Boolean =
        this is StringFieldType || this is StringTypeFieldType || this is StringValueClassFieldType || this is UrlFieldType


    fun withExpireAfter(duration: Int, timeUnit: TimeUnit): IndexDefBuilder {

        this.expireAfterSeconds = timeUnit.toSeconds(duration.toLong())
        return this

    }


    fun withExistsEndpoint(): IndexDefBuilder {

        this.withExistsEndpoint = true
        return this

    }


}
