package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.SearchDtoDef
import org.maiaframework.gen.spec.definition.HazelcastMapDef
import org.maiaframework.gen.spec.definition.SearchableDtoDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField
import org.maiaframework.gen.spec.definition.lang.EntityRefFieldType
import java.security.MessageDigest


/**
 * Renders the repo that owns the Hazelcast map of a Hazelcast-backed Searchable DTO (ADR-0008): one Blotter row DTO per
 * row, keyed by the row id. The rich Searchable DTO is read from the database as before and projected to the row DTO by
 * the generated row mapper at write time, so the map holds exactly what the Blotter displays.
 * The repo is wiring: it hands the database reads (`findAllAsSequence`, `findByIds`), the map name,
 * `maxRows` and the row-shape stamp to a `HazelcastClusterPopulator` (libs/maia-hazelcast-parent/maia-hazelcast), which owns the whole
 * cluster population protocol (locks, staging, replay, publication, failure and take-over rules) and is tested once, in
 * the library. The repo fills the map from the database (eagerly at start or lazily on the first fetch, per the
 * population mode), keeps it in step through the after-commit refresh hooks, and is the target of the rebuild service.
 *
 * The shape stamp is a hash of the field names and types of the DTO the map holds, generated per DTO. A node leaves
 * an already populated map alone at start only if the stamp stored with it equals its own.
 */
class HazelcastBlotterRepoRenderer(
    private val searchableDtoDef: SearchableDtoDef,
    private val rowDtoDef: SearchDtoDef
) : AbstractKotlinRenderer(
    searchableDtoDef.hazelcastRepoClassDef
) {


    private val mapName = searchableDtoDef.hazelcastMapName


    init {

        addConstructorArg(aClassField("dtoRepo", searchableDtoDef.dtoRepoClassDef.fqcn).privat().build())
        addConstructorArg(aClassField("hazelcastInstance", Fqcns.HAZELCAST_INSTANCE).privat().build())
        addConstructorArg(aClassField("rowMapper", rowDtoDef.hazelcastRowMapperClassDef.fqcn).privat().build())
        addConstructorArg(aClassField("transactionManager", Fqcns.SPRING_PLATFORM_TRANSACTION_MANAGER).privat().build())
        addConstructorArg(aClassField("props", Fqcns.MAIA_PROPS).privat().build())

    }


    override fun renderPreClassFields() {

        addImportFor(Fqcns.JAVA_UTIL_UUID)
        addImportFor(Fqcns.SLF4J_LOGGER_FACTORY)
        addImportFor(Fqcns.MAIA_HAZELCAST_CLUSTER_POPULATOR)
        addImportFor(Fqcns.SPRING_TRANSACTION_TEMPLATE)
        addImportFor(Fqcns.MAIA_POPULATION_MODE)

        append("""
            |
            |
            |    private val logger = LoggerFactory.getLogger(javaClass)
            |
            |
            |    private val readOnlyTransaction = TransactionTemplate(transactionManager).apply { isReadOnly = true }
            |
            |
            |    private val populator = HazelcastClusterPopulator<UUID, ${rowDtoDef.uqcn}>(
            |        hazelcastInstance = hazelcastInstance,
            |        mapName = "$mapName",
            |        dtoName = "${searchableDtoDef.uqcn}",
            |        shapeStamp = SHAPE_STAMP,
            |        maxRows = maxRows(),
            |        idOf = { it.id },
            |        findAllAsSequence = { dtoRepo.findAllAsSequence().map { rowMapper.mapDto(it) } },
            |        findByIds = { ids -> dtoRepo.findByIds(ids).map { rowMapper.mapDto(it) } },
            |        inReadTransaction = { block -> readOnlyTransaction.executeWithoutResult { block() } },
            |        settings = HazelcastClusterPopulator.settingsFrom(props.getString(HazelcastClusterPopulator.LOCK_LEASE_PROPERTY))
            |    )
            |""".trimMargin())

    }


    override fun renderFunctions() {

        `render function findAll`()
        `render function onContextRefreshed`()
        `render function populationMode`()
        `render the maxRows function`()
        `render function populate`()
        `render functions refreshByIds and deleteById`()

    }


    /**
     * The first fetch of an unpopulated map (in any node of the cluster) fills it; every later fetch, on every node,
     * just reads it. A rebuild running elsewhere does not block the read: the previous complete set is served.
     */
    private fun `render function findAll`() {

        append("""
            |
            |
            |    fun findAll(): List<${rowDtoDef.uqcn}> {
            |
            |        return this.populator.findAll()
            |
            |    }
            |""".trimMargin())

    }


    /**
     * Application start, and any repeated context-refresh event on the same node: idempotent. Eager mode makes sure the
     * map is populated, which is a no-op when it already is, by this node's row shape (a different shape stamp in
     * the map means it is rebuilt); lazy mode leaves it for the first fetch (a different shape stamp marks the map
     * unpopulated so that the first fetch rebuilds it). A same-shape join, restart or repeated event never wipes or
     * rebuilds a populated map. The only node of a fresh cluster finds an empty, unstamped map and so populates it
     * (eager) or leaves it empty (lazy), exactly as a single node always did.
     */
    private fun `render function onContextRefreshed`() {

        addImportRaw("org.springframework.context.event.ContextRefreshedEvent")
        addImportRaw("org.springframework.context.event.EventListener")

        append(
            $$"""
            |
            |
            |    @EventListener(ContextRefreshedEvent::class)
            |    fun onContextRefreshed() {
            |
            |        when (populationMode()) {
            |            PopulationMode.EAGER -> this.populator.onStart(true)
            |            PopulationMode.LAZY -> logger.info("Hazelcast map $$mapName will be populated by the first fetch")
            |        }
            |
            |    }
            |""".trimMargin())

    }


    /**
     * Refills the map from the database. The single rebuild entry point, also used by the rebuild service. It always
     * runs its own population, even when it had to wait behind another node's: the data then reflects the database as
     * of the call. A failure leaves the previous complete set served and is rethrown; a set larger than `maxRows`
     * is never truncated, and leaves the map empty and unpopulated for every node.
     */
    private fun `render function populate`() {

        append("""
            |
            |
            |    fun populate() {
            |
            |        this.populator.rebuild()
            |
            |    }
            |""".trimMargin())

    }


    /**
     * The after-commit auto-refresh hooks (ADR-0004): the listeners enlist ids with the collector, which calls
     * refreshByIds once the owning transaction has committed. A map that is not populated is left alone, and while a
     * population is running anywhere in the cluster the ids are recorded for it to replay.
     */
    private fun `render functions refreshByIds and deleteById`() {

        append("""
            |
            |
            |    override fun refreshByIds(ids: Collection<UUID>) {
            |
            |        this.populator.refreshByIds(ids)
            |
            |    }
            |
            |
            |    override fun deleteById(id: UUID) {
            |
            |        this.populator.deleteById(id)
            |
            |    }
            |""".trimMargin())

    }


    /**
     * The mode comes from the Searchable DTO's own declaration when it has one, otherwise from the global property.
     */
    private fun `render function populationMode`() {

        val override = searchableDtoDef.hazelcastMapDef?.populationMode

        if (override != null) {

            append("""
                |
                |
                |    private fun populationMode(): PopulationMode {
                |
                |        return PopulationMode.${override.name}
                |
                |    }
                |""".trimMargin())

        } else {

            append($$"""
                |
                |
                |    private fun populationMode(): PopulationMode {
                |
                |        return populationMode("maia.hazelcast.blotter.population-mode.${javaClass}")
                |            ?: populationMode(PopulationMode.POPULATION_MODE_PROPERTY)
                |            ?: PopulationMode.EAGER
                |
                |    }
                |
                |
                |    private fun populationMode(propertyName: String): PopulationMode? = this.props.getEnumOrNull(propertyName, PopulationMode::class.java)
                |""".trimMargin())

        }

    }


    private fun `render the maxRows function`() {

        val override = searchableDtoDef.hazelcastMapDef?.maxRows

        if (override != null) {

            append("""
                |
                |
                |    private fun maxRows(): Int {
                |
                |        return $override
                |
                |    }
                |""".trimMargin())

        } else {

            append($$"""
                |
                |
                |    private fun maxRows(): Int {
                |
                |        return maxRows("maia.hazelcast.blotter.max-rows.${javaClass}")
                |            ?: maxRows("maia.hazelcast.blotter.max-rows.default")
                |            ?: 10_000
                |
                |    }
                |
                |
                |    private fun maxRows(propertyName: String): Int? = this.props.getIntOrNull(propertyName)
                |""".trimMargin())

        }

    }


    override fun renderCompanionObject() {

        append("""
            |
            |
            |    private companion object {
            |
            |
            |        /** Identifies the row shape of ${rowDtoDef.uqcn}: a hash of its field names and types. */
            |        const val SHAPE_STAMP = "${shapeStamp()}"
            |
            |
            |    }
            |""".trimMargin())

    }


    /** A hash of the stored DTO's name (the compact type name) and the names, types and nullability of its fields, including those of embedded entity refs. */
    private fun shapeStamp(): String {

        val description = "${rowDtoDef.uqcn}|" + describe(rowDtoDef.dtoDef.allFieldsSorted)

        val digest = MessageDigest.getInstance("SHA-256").digest(description.toByteArray())

        return digest.take(8).joinToString("") { "%02x".format(it) }

    }


    private fun describe(fields: List<ClassFieldDef>): String {

        return fields.joinToString(";") { field ->

            val type = field.fieldType

            val nested = if (type is EntityRefFieldType) "{" + describe(type.entityRefDef.dtoDef.allFieldsSorted) + "}" else ""

            "${field.classFieldName}:${field.fqcn}:${field.nullable}$nested"

        }

    }


}
