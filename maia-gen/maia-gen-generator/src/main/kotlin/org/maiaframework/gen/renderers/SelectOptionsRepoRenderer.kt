package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.SelectOptionsDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField


/**
 * Renders the repo that owns the Hazelcast map of a Selectable Entity (ADR-0019): one RefDto per record, keyed by id.
 * As in [HazelcastBlotterRepoRenderer], the repo is wiring: `HazelcastClusterPopulator` owns the population protocol
 * (ADR-0008), and the population mode and lock lease come from the same properties as those of a Blotter.
 */
class SelectOptionsRepoRenderer(
    private val selectOptionsDef: SelectOptionsDef
) : AbstractKotlinRenderer(
    selectOptionsDef.repoClassDef
) {


    private val entityDef = selectOptionsDef.entityDef


    private val entityRefDef = selectOptionsDef.entityRefDef


    private val mapName = selectOptionsDef.hazelcastMapName


    init {

        addConstructorArg(aClassField("dao", entityDef.entityDaoFqcn).privat().build())
        addConstructorArg(aClassField("hazelcastInstance", Fqcns.HAZELCAST_INSTANCE).privat().build())
        addConstructorArg(aClassField("props", Fqcns.MAIA_PROPS).privat().build())
        addConstructorArg(aClassField("transactionManager", Fqcns.SPRING_PLATFORM_TRANSACTION_MANAGER).privat().build())

    }


    override fun renderPreClassFields() {

        addImportFor(Fqcns.MAIA_HAZELCAST_CLUSTER_POPULATOR)
        addImportFor(Fqcns.MAIA_SELECTABLE_ENTITY_TOO_LARGE_EXCEPTION)
        addImportFor(Fqcns.SPRING_TRANSACTION_TEMPLATE)

        append("""
            |
            |
            |    private val readOnlyTransaction = TransactionTemplate(transactionManager).apply { isReadOnly = true }
            |
            |
            |    private val populator = HazelcastClusterPopulator(
            |        hazelcastInstance = hazelcastInstance,
            |        mapName = "$mapName",
            |        declarationName = "${entityDef.entityBaseName}",
            |        shapeStamp = SHAPE_STAMP,
            |        maxRows = MAX_ROWS,
            |        idOf = { it.id },
            |        findAllAsSequence = { dao.findAllAsSequence().map { entityRefFor(it) } },
            |        findByIds = { ids -> dao.findAllByPrimaryKeys(ids.toList()).map { entityRefFor(it) } },
            |        inReadTransaction = { block -> readOnlyTransaction.executeWithoutResult { block() } },
            |        settings = HazelcastClusterPopulator.settingsFrom(props.getStringOrNull(HazelcastClusterPopulator.LOCK_LEASE_PROPERTY)),
            |        tooLargeException = ::SelectableEntityTooLargeException
            |    )
            |""".trimMargin())

    }


    override fun renderFunctions() {

        `render function findAll`()
        `render function populate`()
        `render function onContextRefreshed`()
        `render functions refreshByIds and deleteById`()
        `render function populationMode`()
        `render function entityRefFor`()

    }


    /** The populator checks the limit only when it fills the map, but refreshes can take a filled map past it. */
    private fun `render function findAll`() {

        append("""
            |
            |
            |    fun findAll(): List<${entityRefDef.dtoUqcn}> {
            |
            |        val entityRefs = this.populator.findAll()
            |
            |        if (entityRefs.size > MAX_ROWS) {
            |            throw SelectableEntityTooLargeException("${entityDef.entityBaseName}", MAX_ROWS)
            |        }
            |
            |        return entityRefs
            |
            |    }
            |""".trimMargin())

    }


    private fun `render function populate`() {

        append("""
            |
            |
            |    /** Refills the map from the database, always. */
            |    fun populate() {
            |
            |        this.populator.rebuild()
            |
            |    }
            |""".trimMargin())

    }


    /**
     * Eager mode fills the map at start; lazy mode leaves it for the first fetch. In both, a map that is already filled
     * is left alone unless it was filled with another shape of the RefDto.
     */
    private fun `render function onContextRefreshed`() {

        addImportRaw("org.springframework.context.event.ContextRefreshedEvent")
        addImportRaw("org.springframework.context.event.EventListener")

        append("""
            |
            |
            |    @EventListener(ContextRefreshedEvent::class)
            |    fun onContextRefreshed() {
            |
            |        this.populator.onStart(eager = populationMode() == PopulationMode.EAGER)
            |
            |    }
            |""".trimMargin())

    }


    /** The after-commit refresh hooks, as in [HazelcastBlotterRepoRenderer]. */
    private fun `render functions refreshByIds and deleteById`() {

        addImportFor(Fqcns.JAVA_UTIL_UUID)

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


    private fun `render function populationMode`() {

        addImportFor(Fqcns.MAIA_POPULATION_MODE)

        append("""
            |
            |
            |    private fun populationMode(): PopulationMode {
            |
            |        return populationMode("maia.hazelcast.blotter.population-mode.${selectOptionsDef.repoClassDef.fqcn}")
            |            ?: populationMode(PopulationMode.POPULATION_MODE_PROPERTY)
            |            ?: PopulationMode.EAGER
            |
            |    }
            |
            |
            |    private fun populationMode(propertyName: String): PopulationMode? = this.props.getEnumOrNull(propertyName, PopulationMode::class.java)
            |""".trimMargin())

    }


    private fun `render function entityRefFor`() {

        append("""
            |
            |
            |    private fun entityRefFor(entity: ${entityDef.entityUqcn}): ${entityRefDef.dtoUqcn} {
            |
            |        return ${entityRefDef.constructionFrom("entity", "        ")}
            |
            |    }
            |""".trimMargin())

    }


    override fun renderCompanionObject() {

        append("""
            |
            |
            |    private companion object {
            |
            |
            |        const val MAX_ROWS = ${selectOptionsDef.selectableDef.maxRows}
            |
            |
            |        /** Identifies the shape of ${entityRefDef.dtoUqcn}: a hash of its field names and types, and of the Entity fields they come from. */
            |        const val SHAPE_STAMP = "${shapeStampOf(selectOptionsDef)}"
            |
            |
            |    }
            |""".trimMargin())

    }


}
