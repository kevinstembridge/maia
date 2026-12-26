package org.maiaframework.gen.spec.definition

import org.maiaframework.domain.types.TypeDiscriminator
import java.util.SortedSet

class EntityHierarchy(val entityDef: EntityDef) {


    private val children = mutableListOf<EntityHierarchy>()


    val entityDefs: List<EntityDef>
        get() = children.map { it.entityDefs }.flatten().plus(this.entityDef)


    val entityHierarchies: List<EntityHierarchy>
        get() = children.map { it.entityHierarchies }.flatten().plus(this)


    val allFieldDefs: List<EntityFieldDef>
        get() {

            val subclassEntityFieldDefs = mutableListOf<EntityFieldDef>()
            val fieldDefConsumer: (EntityFieldDef) -> Unit = { subclassEntityFieldDefs.add(it) }
            collectSubclassFields(fieldDefConsumer)

            return listOf(this.entityDef.allEntityFields, subclassEntityFieldDefs).flatten()

        }


    val allFieldDefsSorted: List<EntityFieldDef>
        get() = allFieldDefs.sorted()


    val concreteEntityDefs: List<EntityDef>
        get() = entityDefs.filter { it.isConcrete }


    fun addToHierarchyIfItBelongs(subclassEntityDef: EntityDef): Boolean {

        if (subclassEntityDef.isSubclassOf(this.entityDef)) {
            this.children.add(EntityHierarchy(subclassEntityDef))
            return true
        }

        for (child in this.children) {

            if (child.addToHierarchyIfItBelongs(subclassEntityDef)) {
                return true
            }

        }

        return false

    }


    private fun collectSubclassFields(subclassFieldConsumer: (EntityFieldDef) -> Unit) {

        this.children.forEach { child ->
            child.entityDef.entityFieldsNotInherited.forEach(subclassFieldConsumer)
            child.collectSubclassFields(subclassFieldConsumer)
        }

    }


    fun hasSubclasses(): Boolean {

        return this.children.isNotEmpty()

    }


    /**
     * The Entities of a hierarchy share a table, where the name of a Database Index must be unique. Two of them may still
     * declare the same Database Index, which is created once.
     */
    fun validateDatabaseIndexNames() {

        entityDefs
            .flatMap { entityDef -> entityDef.indexDefs.map { entityDef.entityBaseName to it } }
            .groupBy { (_, indexDef) -> indexDef.indexName.value.lowercase() }
            .values
            .forEach { declarations ->

                val (firstEntityName, firstIndexDef) = declarations.first()

                declarations.firstOrNull { (_, indexDef) -> !indexDef.isSameInDatabaseAs(firstIndexDef) }
                    ?.let { (otherEntityName, _) ->
                        throw ModelDefinitionException("Entities '$firstEntityName' and '$otherEntityName' share a table and declare different Database Indexes with the same name, '${firstIndexDef.indexName}'. Rename one of them.")
                    }

            }

    }


    val requiresJsonMapper
        get() = entityDefs.any { it.hasAnyJsonFields } || entityDefs.any { it.hasAnyMapFields }


    fun typeDiscriminators(): SortedSet<TypeDiscriminator> {

        return entityDefs.asSequence().mapNotNull { it.typeDiscriminatorOrNull }.toSortedSet()

    }


    override fun toString(): String {

        return "EntityHierarchy{${entityDef.entityBaseName}}"

    }


}
