package org.maiaframework.gen.spec.definition.builders

import org.maiaframework.gen.spec.definition.*
import org.maiaframework.gen.spec.definition.flags.WithPreAuthorize
import org.maiaframework.gen.spec.definition.lang.EnumFieldType
import org.maiaframework.gen.spec.definition.lang.FieldType
import org.maiaframework.gen.spec.definition.lang.StringFieldType
import org.maiaframework.gen.spec.definition.lang.StringTypeFieldType
import org.maiaframework.gen.spec.definition.lang.StringValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.UrlFieldType
import org.maiaframework.domain.persist.SortDirection
import org.maiaframework.domain.types.TypeDiscriminator
import java.util.concurrent.TimeUnit


@MaiaDslMarker
class IndexDefBuilder(
    private val entityBaseName: EntityBaseName
) {

    private val sortDirectionByFieldName = LinkedHashMap<String, SortDirection>()
    private val lowercasedFieldNames = mutableSetOf<String>()
    private val conditions = mutableListOf<Pair<String, List<String>>>()
    private var limitedToOwnSubtype: Boolean = false
    private var nullsEqual: Boolean = false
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
     * The Database Index must be unique and named, and its columns keep the order they are declared in.
     */
    fun withFieldLowercased(fieldName: String): IndexDefBuilder {

        withFieldAscending(fieldName)
        this.lowercasedFieldNames.add(fieldName)
        return this

    }


    /**
     * Restricts the Database Index to rows where this enum field has one of the values. The field must also be one of the
     * Database Index's fields. The Database Index must be unique and named, and its columns keep the order they are declared in.
     */
    fun whereFieldIn(fieldName: String, vararg enumValueNames: String): IndexDefBuilder {

        this.conditions.add(fieldName to enumValueNames.toList())
        return this

    }


    /**
     * Restricts the Database Index to rows of the subtype that declares it, so that it does not constrain its siblings, or its
     * own descendants. The Entity must have a type discriminator. The Database Index must be unique and named, and its columns
     * keep the order they are declared in.
     */
    fun whereOwnSubtype(): IndexDefBuilder {

        this.limitedToOwnSubtype = true
        return this

    }


    /**
     * Treats nulls as equal, so that two rows that both lack a value can clash. Otherwise a row with a null in any of the
     * fields clashes with nothing. At least one of the fields must be nullable. The Database Index must be unique and named,
     * and its columns keep the order they are declared in.
     */
    fun nullsEqual(): IndexDefBuilder {

        this.nullsEqual = true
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


    fun build(entityFieldDefs: List<EntityFieldDef>, typeDiscriminator: TypeDiscriminator?): IndexDef {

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

        // A plain Database Index has its columns in the Entity's field order. One that uses any other option keeps the declared order.
        val indexFieldDefs = if (this.lowercasedFieldNames.isEmpty() && this.conditions.isEmpty() && !this.limitedToOwnSubtype && !this.nullsEqual) {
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
        validateNullsEqual(indexFieldDefs)

        val conditionDef = buildConditionDef(entityFieldDefs)

        return IndexDef(
            this.entityBaseName,
            this.indexName,
            indexFieldDefs,
            this.unique,
            this.sparse,
            this.expireAfterSeconds,
            this.withExistsEndpoint,
            this.withPreAuthorize,
            conditionDef,
            limitedToSubtypeOrNull(typeDiscriminator),
            this.nullsEqual
        )

    }


    /** Lookups are generated only for a unique Database Index, and the schema check finds it only by its name. */
    private fun requireUniqueAndNamed(reason: String): IndexName {

        val name = this.indexName
            ?: throw ModelDefinitionException("A Database Index on entity '$entityBaseName' $reason, so it needs an explicit name. Add indexName(\"...\") to it.")

        if (!this.unique) {
            throw ModelDefinitionException("Database Index '$name' on entity '$entityBaseName' $reason, so it must be unique. Add unique() to it.")
        }

        return name

    }


    private fun limitedToSubtypeOrNull(typeDiscriminator: TypeDiscriminator?): TypeDiscriminator? {

        if (!this.limitedToOwnSubtype) {
            return null
        }

        val name = requireUniqueAndNamed("is limited to its own subtype")

        return typeDiscriminator
            ?: throw ModelDefinitionException("Database Index '$name' on entity '$entityBaseName' is limited to its own subtype, but the entity has no type discriminator. Remove whereOwnSubtype() from it, or declare it on a subtype.")

    }


    private fun buildConditionDef(entityFieldDefs: List<EntityFieldDef>): IndexConditionDef? {

        if (this.conditions.isEmpty()) {
            return null
        }

        val name = requireUniqueAndNamed("has a condition")
        val index = "Database Index '$name' on entity '$entityBaseName'"

        val (fieldName, enumValueNames) = this.conditions.singleOrNull()
            ?: throw ModelDefinitionException("$index may have only one condition, but whereFieldIn is called ${this.conditions.size} times.")

        val entityFieldDef = entityFieldDefs.firstOrNull { it.classFieldDef.classFieldName.value == fieldName }
            ?: throw ModelDefinitionException("$index has a condition on field '$fieldName', which does not exist on the entity.")

        val enumDef = (entityFieldDef.classFieldDef.fieldType as? EnumFieldType)?.enumDef
            ?: throw ModelDefinitionException("$index has a condition on field '$fieldName', which is not an enum.")

        if (enumValueNames.isEmpty()) {
            throw ModelDefinitionException("$index has a condition on field '$fieldName' with no values. Give whereFieldIn at least one value.")
        }

        val unknownValueNames = enumValueNames - enumDef.enumValueDefs.map { it.name }.toSet()

        if (unknownValueNames.isNotEmpty()) {
            throw ModelDefinitionException("$index has a condition on field '$fieldName' with values $unknownValueNames that are not constants of ${enumDef.uqcn}.")
        }

        // A lookup is told a value outside the condition by its arguments, so the condition field has to be one of them.
        if (fieldName !in this.sortDirectionByFieldName) {
            throw ModelDefinitionException("$index has a condition on field '$fieldName', which is not one of its fields. Add withFieldAscending(\"$fieldName\") to it.")
        }

        return IndexConditionDef(entityFieldDef, enumValueNames)

    }


    private fun validateLowercasedFields(indexFieldDefs: List<IndexFieldDef>) {

        if (this.lowercasedFieldNames.isEmpty()) {
            return
        }

        val name = requireUniqueAndNamed("lowercases fields ${this.lowercasedFieldNames}")

        indexFieldDefs
            .filter { it.isLowercased }
            .forEach { indexFieldDef ->
                val fieldDef = indexFieldDef.entityFieldDef.classFieldDef
                if (!fieldDef.fieldType.isText()) {
                    throw ModelDefinitionException("Database Index '$name' on entity '$entityBaseName' lowercases field '${fieldDef.classFieldName}', which is not text.")
                }
            }

    }


    private fun validateNullsEqual(indexFieldDefs: List<IndexFieldDef>) {

        if (!this.nullsEqual) {
            return
        }

        val name = requireUniqueAndNamed("treats nulls as equal")

        if (indexFieldDefs.none { it.entityFieldDef.nullable }) {
            throw ModelDefinitionException("Database Index '$name' on entity '$entityBaseName' treats nulls as equal, but none of its fields is nullable. Remove nullsEqual() from it.")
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
