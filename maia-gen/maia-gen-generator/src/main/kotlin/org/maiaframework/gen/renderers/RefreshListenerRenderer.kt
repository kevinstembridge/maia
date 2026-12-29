package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.AnnotationDefs
import org.maiaframework.gen.spec.definition.EsDocDef
import org.maiaframework.gen.spec.definition.EntityFieldDef
import org.maiaframework.gen.spec.definition.RefreshDependencyDef
import org.maiaframework.gen.spec.definition.RefreshRole
import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.lang.Fqcn
import org.maiaframework.gen.spec.definition.lang.PackageName
import org.maiaframework.gen.spec.definition.SearchableDtoDef
import org.maiaframework.gen.spec.definition.SelectOptionsDef
import org.maiaframework.gen.spec.definition.builders.ClassDefBuilder.Companion.aClassDef
import org.maiaframework.gen.spec.definition.lang.ClassDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField
import org.maiaframework.gen.spec.definition.lang.ParameterizedType


/**
 * Renders a Spring bean that keeps one auto-refreshed derived store (an EsDoc version, or a Hazelcast map) of a
 * searchable DTO, or the list of a Selectable Entity, in step with one of its [RefreshDependencyDef]s: it implements
 * the dependency entity's CrudListener and enlists the affected root ids with the store's refresh collector. It
 * overrides exactly the members of that CrudListener interface (see [CrudListenerCallbacks]). Use
 * [EsRefreshListeners.renderersFor] to get the full set for a searchable DTO.
 */
class RefreshListenerRenderer private constructor(
    val dependency: RefreshDependencyDef,
    private val target: RefreshListenerTarget
) : AbstractKotlinRenderer(
    target.listenerClassDef(dependency)
) {


    companion object {

        /** The listener that keeps one EsDoc version in step with [dependency]; [searchableDtoDef] is null for a hand-built EsDoc. */
        fun forEsDoc(
            searchableDtoDef: SearchableDtoDef?,
            esDocDef: EsDocDef,
            dependency: RefreshDependencyDef
        ): RefreshListenerRenderer {

            return RefreshListenerRenderer(dependency, RefreshListenerTarget.forEsDoc(searchableDtoDef, esDocDef))

        }


        /** The listener that keeps the Hazelcast map of a Hazelcast-backed Searchable DTO in step with [dependency]. */
        fun forHazelcast(
            searchableDtoDef: SearchableDtoDef,
            dependency: RefreshDependencyDef
        ): RefreshListenerRenderer {

            return RefreshListenerRenderer(dependency, RefreshListenerTarget.forHazelcast(searchableDtoDef))

        }


        /** The listener that keeps the list of a Selectable Entity (ADR-0019) in step with the Entity. */
        fun forSelectOptions(selectOptionsDef: SelectOptionsDef): RefreshListenerRenderer {

            return RefreshListenerRenderer(selectOptionsDef.refreshDependency, RefreshListenerTarget.forSelectOptions(selectOptionsDef))

        }

    }


    private val entityDef = this.dependency.entityDef


    private val entityUqcn = this.entityDef.entityUqcn


    private val role = this.dependency.role


    private val reverseJoin: ReverseJoins.ReverseJoin? = if (this.role == RefreshRole.ROOT || this.role == RefreshRole.CHILD) {
        null
    } else {
        this.target.reverseJoins()
            .singleOrNull { it.dependency === this.dependency }
            ?: throw IllegalArgumentException(
                "No findRootIdsVia${this.entityDef.entityBaseName} reverse join is rendered for ${this.target.ownerName}; " +
                    "cannot render an auto-refresh listener for it"
            )
    }


    private val idProperty = if (this.role == RefreshRole.CHILD) {
        null
    } else {
        (this.reverseJoin?.primaryKeyField ?: this.entityDef.primaryKeyFields.single()).classFieldName
    }


    /** On a many-to-many join entity, its foreign key to the root: the root id itself. */
    private val rootForeignKeyField: EntityFieldDef? = if (this.role == RefreshRole.CHILD) {
        EsRefreshListeners.rootForeignKeyFieldOf(this.dependency)
            ?: throw IllegalArgumentException(
                "Join entity ${this.entityDef.entityBaseName} on ${this.target.ownerName} has no single UUID foreign key to the root; " +
                    "cannot render an auto-refresh listener for it"
            )
    } else {
        null
    }


    private val rootForeignKeyProperty = this.rootForeignKeyField?.classFieldName


    /**
     * A nullable root foreign key is handled with `listOfNotNull`. The DSL cannot currently build one (a
     * many-to-many entity always declares its left/right foreign keys as non-null), hence no test.
     */
    private val listOfRootIds = if (this.rootForeignKeyField?.classFieldDef?.nullable == true) "listOfNotNull" else "listOf"


    private val watchedFieldNames = this.dependency.watchedFields.map { it.value }.sorted()


    init {

        addConstructorArg(aClassField("collector", this.target.collectorFqcn).privat().build())

        if (this.reverseJoin != null) {
            addConstructorArg(aClassField("repo", this.target.repoClassDef.fqcn).privat().build())
        }

        addConstructorArg(aClassField(this.target.targetFieldName, this.target.targetClassDef.fqcn).privat().build())

    }


    override fun renderSource(): String {

        val marker = "\n@Service\n"
        val rendered = super.renderSource()

        check(rendered.contains(marker)) { "Could not inject class KDoc into ${this.classDef.fqcn}: expected annotation marker not found" }

        return rendered.replaceFirst(marker, "\n${classKdoc()}@Service\n")

    }


    private fun classKdoc(): String {

        val targetUqcn = this.target.targetClassDef.uqcn

        val stored = this.target.storedNoun

        val storedPlural = this.target.storedPluralNoun

        val trigger = when (this.role) {
            RefreshRole.ROOT -> if (this.dependency.refreshOnAnyUpdate) {
                "creating, updating or deleting a row refreshes its own $stored. Every update refreshes it, because the\n" +
                    " * row's many-to-many membership may change in the same operation."
            } else {
                "creating or deleting a row refreshes its own $stored, and an update refreshes it when a field the $stored\n" +
                    " * reads changes."
            }
            RefreshRole.PATH -> "when a field the $stored reads changes, or before a row is deleted, the $storedPlural of every root\n" +
                " * that reaches the row are refreshed."
            RefreshRole.CHILD -> this.target.childTrigger ?: "creating a join or child row, changing a field the $stored reads, or deleting it refreshes the\n" +
                " * $stored of the root it joins (before and after, if the row moves to another root). The root id is read\n" +
                " * straight from the join row's foreign key to the root, so no query is needed."
            RefreshRole.OTHER_SIDE -> "every update, and every delete, refreshes the $storedPlural of the roots the row is\n" +
                " * joined to."
        }

        val twoPhase = if (this.role == RefreshRole.OTHER_SIDE) {
            """
            | *
            | * Two-phase rule: the many-to-many CrudServices reconcile join rows after the update has been notified, so an
            | * update may coincide with a membership change this listener cannot see. The roots joined before the update are
            | * resolved in the before-update event, inside the transaction, and the roots joined after it are resolved
            | * after commit.
            |""".trimMargin()
        } else {
            ""
        }

        return """
            |/**
            | * Generated. Keeps [$targetUqcn] in step with changes to [${this.entityUqcn}] that raise CrudListener events:
            | * $trigger
            | * Ids are enlisted with [${this.target.collectorFqcn.uqcn.value}], which refreshes them once the transaction has committed. The
            | * created, updated and deleted events are themselves delivered after commit, so ids enlisted from them are
            | * refreshed immediately; only the before-update and before-delete events run inside the transaction.
            |$twoPhase *
            | * Changes that raise no CrudListener event (importers, direct DAO writes, join rows edited outside a CrudService
            | * event) are not seen here; ${this.target.reconciliation(targetUqcn.toString())}
            | */
            |""".trimMargin()

    }


    override fun renderFunctions() {

        addImportFor(this.entityDef.entityFqcn)

        `render function onCreated`()
        `render function onBeforeUpdate`()
        `render function onUpdated`()
        `render functions onBeforeDelete and onDeleted`()

    }


    private fun `render function onCreated`() {

        if (CrudListenerCallbacks.hasCreateCallback(this.entityDef) == false) {
            return
        }

        val body = when (this.role) {
            RefreshRole.ROOT -> listOf(enlistOwnId("entity"))
            RefreshRole.CHILD -> listOf(enlistRootForeignKey("entity"))
            // a new row cannot yet be referenced by any root
            RefreshRole.PATH, RefreshRole.OTHER_SIDE -> emptyList()
        }

        renderOverride("on${this.entityUqcn}Created(entity: ${this.entityUqcn})", body)

    }


    /**
     * The roots joined to a many-to-many row before it is updated can only be resolved inside the caller's
     * transaction: afterwards the CrudService has reconciled its join rows.
     */
    private fun `render function onBeforeUpdate`() {

        if (CrudListenerCallbacks.hasUpdateCallback(this.entityDef) == false) {
            return
        }

        val body = if (this.role == RefreshRole.OTHER_SIDE) listOf(enlistRootsNow("before")) else emptyList()

        renderOverride("on${this.entityUqcn}BeforeUpdate(before: ${this.entityUqcn})", body)

    }


    private fun `render function onUpdated`() {

        if (CrudListenerCallbacks.hasUpdateCallback(this.entityDef) == false) {
            return
        }

        val body = when (this.role) {
            RefreshRole.ROOT -> if (this.dependency.refreshOnAnyUpdate) {
                listOf(enlistOwnId("after"))
            } else {
                ifWatchedFieldsChanged(listOf(enlistOwnId("after")))
            }
            // an update does not change the foreign key path from a root to the row, so the roots can be
            // resolved from committed state, outside the caller's transaction
            RefreshRole.PATH -> ifWatchedFieldsChanged(enlistRootsAfterCommit())
            RefreshRole.CHILD -> ifWatchedFieldsChanged(listOf(
                "        this.collector.enlistRefresh(this.${this.target.targetFieldName}, ${this.listOfRootIds}(before.${this.rootForeignKeyProperty}, after.${this.rootForeignKeyProperty}).distinct())"
            ))
            RefreshRole.OTHER_SIDE -> enlistRootsAfterCommit()
        }

        renderOverride("on${this.entityUqcn}Updated(before: ${this.entityUqcn}, after: ${this.entityUqcn})", body)

    }


    private fun `render functions onBeforeDelete and onDeleted`() {

        if (CrudListenerCallbacks.hasDeleteCallback(this.entityDef) == false) {
            return
        }

        // path and other-side rows are resolved before the delete, while the rows referencing them still exist
        val beforeDeleteBody = when (this.role) {
            RefreshRole.PATH, RefreshRole.OTHER_SIDE -> listOf(enlistRootsNow("entity"))
            RefreshRole.ROOT, RefreshRole.CHILD -> emptyList()
        }

        // refreshing an id whose row no longer exists removes what is stored for it
        val deletedBody = when (this.role) {
            RefreshRole.ROOT -> listOf(enlistOwnId("entity"))
            RefreshRole.CHILD -> listOf(enlistRootForeignKey("entity"))
            RefreshRole.PATH, RefreshRole.OTHER_SIDE -> emptyList()
        }

        renderOverride("on${this.entityUqcn}BeforeDelete(entity: ${this.entityUqcn})", beforeDeleteBody)
        renderOverride("on${this.entityUqcn}Deleted(entity: ${this.entityUqcn})", deletedBody)

    }


    private fun enlistOwnId(variableName: String): String {

        return "        this.collector.enlistRefresh(this.${this.target.targetFieldName}, listOf($variableName.${this.idProperty}))"

    }


    private fun enlistRootForeignKey(variableName: String): String {

        return "        this.collector.enlistRefresh(this.${this.target.targetFieldName}, ${this.listOfRootIds}($variableName.${this.rootForeignKeyProperty}))"

    }


    /**
     * For rows that must be resolved before the change commits (the roots joined to a row about to be deleted, or
     * the old members of a many-to-many). A failing lookup is logged by the collector and does not fail the caller.
     */
    private fun enlistRootsNow(variableName: String): String {

        return "        this.collector.enlistRefreshNow(this.${this.target.targetFieldName}) { this.repo.${this.reverseJoin!!.functionName}($variableName.${this.idProperty}) }"

    }


    private fun enlistRootsAfterCommit(): List<String> {

        return listOf(
            "        val afterId = after.${this.idProperty}",
            "        this.collector.enlistRefreshResolved(this.${this.target.targetFieldName}) { this.repo.${this.reverseJoin!!.functionName}(afterId) }"
        )

    }


    private fun ifWatchedFieldsChanged(statements: List<String>): List<String> {

        if (this.watchedFieldNames.isEmpty()) {
            return emptyList()
        }

        val condition = this.watchedFieldNames.joinToString(" || ") { "before.$it != after.$it" }

        return listOf("        if ($condition) {") + statements.map { "    $it" } + "        }"

    }


    private fun renderOverride(signature: String, bodyLines: List<String>) {

        blankLine()
        blankLine()

        if (bodyLines.isEmpty()) {
            appendLine("    override fun $signature {}")
            return
        }

        appendLine("    override fun $signature {")
        blankLine()
        bodyLines.forEach { appendLine(it) }
        blankLine()
        appendLine("    }")

    }


}


/**
 * What an auto-refresh listener refreshes, whatever the store: its class, the [RefreshTarget] it enlists with, the
 * collector, and the repo and reverse joins used to resolve the roots of an entity that is not the root.
 */
private class RefreshListenerTarget(
    val ownerName: String,
    val targetClassDef: ClassDef,
    /** What the listener calls the [RefreshTarget] it holds. */
    val targetFieldName: String,
    /** What the target stores for each root, as the listener's KDoc calls it. */
    val storedNoun: String,
    val storedPluralNoun: String,
    val repoClassDef: ClassDef,
    val reverseJoins: () -> List<ReverseJoins.ReverseJoin>,
    val collectorFqcn: Fqcn,
    private val listenerPackageName: PackageName,
    private val listenerClassNamePrefix: String,
    /** What the listener's KDoc says of a [RefreshRole.CHILD], if the default does not fit. */
    val childTrigger: String? = null,
    private val reconciliationText: (String) -> String
) {


    fun listenerClassDef(dependency: RefreshDependencyDef): ClassDef {

        val className = "$listenerClassNamePrefix${dependency.entityDef.entityBaseName}CrudListener"

        return aClassDef(this.listenerPackageName.uqcn(className))
            .withClassAnnotation(AnnotationDefs.SPRING_SERVICE)
            .withInterface(ParameterizedType(dependency.entityDef.crudListenerClassDef.fqcn))
            .build()

    }


    fun reconciliation(targetUqcn: String): String = this.reconciliationText(targetUqcn)


    companion object {

        fun forEsDoc(searchableDtoDef: SearchableDtoDef?, esDocDef: EsDocDef) = RefreshListenerTarget(
            "${esDocDef.esDocBaseName}",
            esDocDef.indexServiceClassDef,
            "indexService",
            "document",
            "documents",
            searchableDtoDef?.dtoRepoClassDef ?: esDocDef.refreshRepoClassDef,
            { searchableDtoDef?.let { ReverseJoins.reverseJoinsFor(it) } ?: EsDocReverseJoins.reverseJoinsFor(esDocDef) },
            Fqcns.ES_REFRESH_COLLECTOR,
            esDocDef.packageName,
            "${esDocDef.esDocBaseName}V${esDocDef.esDocVersion}EsRefresh",
        ) { "the scheduled job calling [$it.refreshIndex] reconciles them." }


        fun forHazelcast(searchableDtoDef: SearchableDtoDef) = RefreshListenerTarget(
            "${searchableDtoDef.uqcn}",
            searchableDtoDef.hazelcastRepoClassDef,
            "hazelcastRepo",
            "entry",
            "entries",
            searchableDtoDef.dtoRepoClassDef,
            { ReverseJoins.reverseJoinsFor(searchableDtoDef) },
            Fqcns.HAZELCAST_REFRESH_COLLECTOR,
            searchableDtoDef.packageName,
            "${searchableDtoDef.uqcn}HazelcastRefresh",
        ) { "[$it.populate] rebuilds the map and reconciles them." }


        fun forSelectOptions(selectOptionsDef: SelectOptionsDef) = RefreshListenerTarget(
            selectOptionsDef.baseName,
            selectOptionsDef.repoClassDef,
            "selectOptionsRepo",
            "entry",
            "entries",
            selectOptionsDef.repoClassDef,
            { emptyList() },
            Fqcns.HAZELCAST_REFRESH_COLLECTOR,
            selectOptionsDef.packageName,
            "${selectOptionsDef.baseName}Refresh",
            childTrigger = selectOptionsDef.splitByFieldDef?.classFieldName?.let {
                "creating or deleting a row refreshes the whole list of its `$it`, and so does an update when a field the\n" +
                    " * list reads changes. If `$it` itself changes, both the old and the new one's lists are refreshed."
            }
        ) { "rebuilding the list from the database reconciles them." }

    }


}
