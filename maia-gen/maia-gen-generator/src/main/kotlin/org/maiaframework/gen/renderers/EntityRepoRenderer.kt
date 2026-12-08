package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EffectiveRangeManagedBy
import org.maiaframework.gen.spec.definition.EffectiveRangeDateType
import org.maiaframework.gen.spec.definition.EntityFieldDef
import org.maiaframework.gen.spec.definition.EntityHierarchy
import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.IndexDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import java.time.Instant

class EntityRepoRenderer(
    private val entityHierarchy: EntityHierarchy
) : AbstractKotlinRenderer(
    entityHierarchy.entityDef.entityRepoClassDef
) {


    private val entityDef = entityHierarchy.entityDef


    private val cacheable = entityDef.cacheableDef != null


    private val primaryKeyFieldNamesAndTypesCsv = if (entityDef.hasCompositePrimaryKey) {
        "primaryKey: ${entityDef.entityPkClassDef.uqcn}"
    } else {
        fieldNamesAndTypesCsv(entityDef.primaryKeyClassFields)
    }


    private val primaryKeyFieldNamesCsv = if (entityDef.hasCompositePrimaryKey) {
        "primaryKey"
    } else {
        fieldNamesCsv(entityDef.primaryKeyClassFields)
    }


    init {

        addConstructorArg(aClassField("dao", entityDef.entityDaoFqcn).privat().build())

        if (cacheable) {
            addConstructorArg(aClassField("hazelcastInstance", Fqcns.HAZELCAST_INSTANCE).privat().build())
        }

        entityDef.primaryKeyClassFields.forEach { addImportFor(it.fieldType) }

    }


    override fun renderPreClassFields() {

        addImportFor(Fqcns.SLF4J_LOGGER_FACTORY)

        blankLine()
        blankLine()
        appendLine("    private val logger = LoggerFactory.getLogger(javaClass)")

        if (cacheable) {

            addImportFor(Fqcns.HAZELCAST_IMAP)

            val primaryKeyType = if (entityDef.hasCompositePrimaryKey) {
                entityDef.entityPkClassDef.uqcn.value
            } else {
                entityDef.primaryKeyClassFields.map { it.fieldType.unqualifiedToString }.first()
            }

            blankLine()
            blankLine()
            appendLine("    private val cache: IMap<$primaryKeyType, ${entityDef.entityUqcn}> = this.hazelcastInstance.getMap(\"${entityDef.entityCacheName}\")")

        }

    }


    override fun renderFunctions() {

        `render function findByPrimaryKeyOrNull`()
        `render function findByPrimaryKey`()
        `render function existsByPrimaryKey`()
        `render function findAllAsSequence`()
        `render function findAllPrimaryKeysAsSequence`()
        `render function findPrimaryKeysAsSequence`()
        `render function findAllEffective`()
        `render function currentDbTimestamp`()
        `render function findAllByFilter`()
        `render function findAllByFilterAsSequence`()
        `render finders for indexes`()
        `render existsBy functions`()
        `render function fetchForEdit`()
        `render function insert`()
        `render function bulkInsert`()
        `render function bulkInsertOfCsvRecords`()
        `render function setFields`()
        `render function bulkSetFields`()
        `render function closeEffectiveRange`()
        `render upsert for primary key`()
        `render upserts for indexes`()
        `render function deleteByPrimaryKey`()
        `render function deleteAll`()
        `render deleteBy for indexes`()
        `render function removeByPrimaryKey`()
        `render function entityRefFor`()

    }


    private fun `render function findByPrimaryKey`() {

        if (cacheable) {

            append(
                """
            |
            |
            |    fun findByPrimaryKey($primaryKeyFieldNamesAndTypesCsv): ${entityHierarchy.entityDef.entityUqcn} {
            |
            |        return cache[$primaryKeyFieldNamesCsv]
            |            ?: dao.findByPrimaryKey($primaryKeyFieldNamesCsv).also {
            |                cache[$primaryKeyFieldNamesCsv] = it
            |            }
            |
            |    }
            |""".trimMargin()
            )

        } else {

            append(
                """
            |
            |
            |    fun findByPrimaryKey($primaryKeyFieldNamesAndTypesCsv): ${entityHierarchy.entityDef.entityUqcn} {
            |
            |        return dao.findByPrimaryKey($primaryKeyFieldNamesCsv)
            |
            |    }
            |""".trimMargin()
            )

        }


    }


    private fun `render function findByPrimaryKeyOrNull`() {

        if (cacheable) {

            append(
                """
            |
            |
            |    fun findByPrimaryKeyOrNull($primaryKeyFieldNamesAndTypesCsv): ${entityHierarchy.entityDef.entityUqcn}? {
            |
            |        return cache[$primaryKeyFieldNamesCsv]
            |            ?: dao.findByPrimaryKeyOrNull($primaryKeyFieldNamesCsv).also { entity ->
            |                entity?.let { cache[$primaryKeyFieldNamesCsv] = it }
            |            }
            |
            |    }
            |""".trimMargin()
            )

        } else {

            append(
                """
            |
            |
            |    fun findByPrimaryKeyOrNull($primaryKeyFieldNamesAndTypesCsv): ${entityHierarchy.entityDef.entityUqcn}? {
            |
            |        return dao.findByPrimaryKeyOrNull($primaryKeyFieldNamesCsv)
            |
            |    }
            |""".trimMargin()
            )

        }


    }


    private fun `render function existsByPrimaryKey`() {

        val fieldNamesAndTypesCsv = fieldNamesAndTypesCsv(entityDef.primaryKeyClassFields)
        val fieldNamesCsv = fieldNamesCsv(entityDef.primaryKeyClassFields)

        append(
            """
            |
            |
            |    fun existsByPrimaryKey($fieldNamesAndTypesCsv): Boolean {
            |
            |        return dao.existsByPrimaryKey($fieldNamesCsv)
            |
            |    }
            |""".trimMargin()
        )

    }


    private fun `render function findAllAsSequence`() {

        append(
            """
            |
            |
            |    fun findAllAsSequence(): Sequence<${entityDef.entityUqcn}> {
            |    
            |        return this.dao.findAllAsSequence()
            |        
            |    }
            |""".trimMargin()
        )

    }


    private fun `render function findAllPrimaryKeysAsSequence`() {

        blankLine()
        blankLine()
        appendLine("    fun findAllPrimaryKeysAsSequence(): Sequence<${entityDef.primaryKeyType}> {")
        blankLine()
        appendLine("        return dao.findAllPrimaryKeysAsSequence()")
        blankLine()
        appendLine("    }")

    }


    private fun `render function findPrimaryKeysAsSequence`() {

        append("""
            |
            |
            |    fun findPrimaryKeysAsSequence(filter: ${this.entityDef.entityFilterClassDef.uqcn}): Sequence<${this.entityDef.primaryKeyType}> {
            |
            |        return dao.findPrimaryKeysAsSequence(filter)
            |
            |    }
            |""".trimMargin())

    }


    private fun `render finders for indexes`() {

        this.entityDef.databaseIndexDefs.filter { it.isUnique }.forEach { `render function findOneByForFields`(it.indexDef.entityFieldDefs) }
        this.entityDef.databaseIndexDefs.filter { it.isUnique == false }.forEach { `render function findBy for fields`(it.indexDef.entityFieldDefs) }

        if (this.entityDef.effectiveRangeDef != null) {
            this.entityDef.databaseIndexDefs.filter { it.isUnique == false }
                .forEach { `render function findEffectiveBy for fields`(it.indexDef.entityFieldDefs) }
        }

    }


    private fun `render function findBy for fields`(entityFieldDefs: List<EntityFieldDef>) {

        val classFieldDefs = entityFieldDefs.map { it.classFieldDef }
        val methodParameters = buildFunctionParameters(classFieldDefs)
        val fieldNames = classFieldDefs.map { it.classFieldName }.joinToString(", ")
        val fieldNamesAnded = fieldNamesAnded(classFieldDefs)

        blankLine()
        blankLine()

        if (entityFieldDefs.size > 1) {

            appendLine("    fun findBy${fieldNamesAnded}(")
            renderStrings(methodParameters, indent = 8)
            newLine()
            appendLine("    ): List<${entityDef.entityUqcn}> {")

        } else {

            appendLine("    fun findBy${fieldNamesAnded}(${methodParameters.first()}): List<${entityDef.entityUqcn}> {")

        }

        blankLine()
        appendLine("        return dao.findBy${fieldNamesAnded}($fieldNames)")
        blankLine()
        appendLine("    }")


    }


    private fun `render function findOneByForFields`(entityFieldDefs: List<EntityFieldDef>) {

        val classFieldDefs = entityFieldDefs.map { it.classFieldDef }
        val methodParameters = buildFunctionParameters(classFieldDefs)
        val fieldNamesAnded = fieldNamesAnded(classFieldDefs)
        val fieldNamesCsv = classFieldDefs.map { it.classFieldName }.joinToString(", ")

        blankLine()
        blankLine()

        if (entityFieldDefs.size > 1) {

            appendLine("    fun findOneOrNullBy$fieldNamesAnded(")
            renderStrings(methodParameters, indent = 8)
            newLine()
            appendLine("    ): ${entityDef.entityUqcn}? {")

        } else {

            appendLine("    fun findOneOrNullBy${fieldNamesAnded}(${methodParameters.first()}): ${entityDef.entityUqcn}? {")

        }

        blankLine()
        appendLine("        return dao.findOneOrNullBy${fieldNamesAnded}($fieldNamesCsv)")
        blankLine()
        appendLine("    }")
        blankLine()
        blankLine()

        if (entityFieldDefs.size > 1) {

            appendLine("    fun findOneBy${fieldNamesAnded}(")
            renderStrings(methodParameters, indent = 8)
            newLine()
            appendLine("    ): ${entityDef.entityUqcn} {")

        } else {

            appendLine("    fun findOneBy${fieldNamesAnded}(${methodParameters.first()}): ${entityDef.entityUqcn} {")

        }

        blankLine()
        appendLine("        return dao.findOneBy${fieldNamesAnded}($fieldNamesCsv)")
        blankLine()
        appendLine("    }")

    }


    private fun `render function findEffectiveBy for fields`(entityFieldDefs: List<EntityFieldDef>) {

        val classFieldDefs = entityFieldDefs.map { it.classFieldDef }
        val methodParameters = buildFunctionParameters(classFieldDefs)
        val fieldNamesCsv = classFieldDefs.map { it.classFieldName }.joinToString(", ")
        val fieldNamesAnded = fieldNamesAnded(classFieldDefs)

        val returnType = if (this.entityDef.hasSingleEffectiveRecord.value) {
            "${this.entityDef.entityUqcn.value}?"
        } else {
            "List<${this.entityDef.entityUqcn}>"
        }

        blankLine()
        blankLine()

        if (entityFieldDefs.size > 1) {

            appendLine("    fun findEffectiveBy${fieldNamesAnded}(")
            renderStrings(methodParameters, indent = 8)
            newLine()
            appendLine("    ): $returnType {")

        } else {

            appendLine("    fun findEffectiveBy${fieldNamesAnded}(${methodParameters.first()}): $returnType {")

        }

        blankLine()
        appendLine("        return dao.findEffectiveBy${fieldNamesAnded}(${fieldNamesCsv})")
        blankLine()
        appendLine("    }")


    }


    private fun `render existsBy functions`() {

        val uniqueIndexFields: List<List<EntityFieldDef>> = this.entityDef.databaseIndexDefs.filter { it.isUnique }.map { it.indexDef.entityFieldDefs }
        val foreignKeyFields: List<List<EntityFieldDef>> = this.entityDef.allForeignKeyEntityFieldDefs.map { listOf(it) }

        val fields = mutableSetOf<List<EntityFieldDef>>()

        uniqueIndexFields.forEach { fields.add(it) }
        foreignKeyFields.forEach { fields.add(it) }

        fields.forEach { `render function existsByForFields`(it) }

        this.entityDef.validatorUniqueIndexDefs.forEach { `render function existsByExcludingPrimaryKey`(it.indexDef.entityFieldDefs.map { f -> f.classFieldDef }, it.existsExcludingPrimaryKeyFunctionName) }

    }


    private fun `render function existsByExcludingPrimaryKey`(classFieldDefs: List<ClassFieldDef>, functionName: String) {

        val allFields = classFieldDefs + this.entityDef.primaryKeyClassFields
        val parameters = buildFunctionParameters(allFields)

        blankLine()
        blankLine()
        appendLine("    fun $functionName(")
        renderStrings(parameters, indent = 8)
        newLine()
        appendLine("    ): Boolean {")
        blankLine()
        appendLine("        return dao.$functionName(${fieldNamesCsv(allFields)})")
        blankLine()
        appendLine("    }")

    }


    private fun `render function existsByForFields`(entityFieldDefs: List<EntityFieldDef>) {

        val classFieldDefs = entityFieldDefs.map { it.classFieldDef }
        val methodParameters = buildFunctionParameters(classFieldDefs)
        val fieldNames = classFieldDefs.map { it.classFieldName }.joinToString(", ")
        val fieldNamesAnded = fieldNamesAnded(classFieldDefs)

        blankLine()
        blankLine()

        if (entityFieldDefs.size > 1) {

            appendLine("    fun existsBy${fieldNamesAnded}(")
            renderStrings(methodParameters, indent = 8)
            newLine()
            appendLine("    ): Boolean {")

        } else {

            appendLine("    fun existsBy$fieldNamesAnded(${methodParameters.first()}): Boolean {")

        }

        blankLine()
        appendLine("        return dao.existsBy${fieldNamesAnded}($fieldNames)")
        blankLine()
        appendLine("    }")

    }


    private fun `render function fetchForEdit`() {

        if (this.entityDef.isConcrete == false) {
            return
        }

        val fetchForEditDtoDef = this.entityDef.fetchForEditDtoDef
            ?: return

        addImportFor(fetchForEditDtoDef.dtoDef.fqcn)

        append("""
            |
            |
            |    fun fetchForEdit($primaryKeyFieldNamesAndTypesCsv): ${entityDef.fetchForEditDtoFqcn.uqcn} {
            |
            |        return this.dao.fetchForEdit($primaryKeyFieldNamesCsv)
            |
            |    }
            |""".trimMargin())

    }


    private fun `render function insert`() {

        append(
            """
            |
            |
            |    fun insert(entity: ${this.entityDef.entityUqcn}) {
            |
            |        logger.debug("insert {}", entity)
            |
            |        this.dao.insert(entity)
            |
            |    }
            |""".trimMargin()
        )

    }


    private fun `render function bulkInsert`() {

        blankLine()
        blankLine()
        appendLine("    fun bulkInsert(entities: List<${entityDef.entityUqcn}>) {")
        blankLine()
        appendLine("        this.dao.bulkInsert(entities)")
        blankLine()
        appendLine("    }")

    }


    private fun `render function bulkInsertOfCsvRecords`() {

        if (this.entityDef.isStagingEntity == false) {
            return
        }

        addImportFor<Instant>()
        addImportFor(Fqcns.MAIA_SQL_PARAMS)
        addImportFor(Fqcns.MAIA_CSV_PERSISTABLE_RECORD)

        blankLine()
        blankLine()
        appendLine("    fun bulkInsertOfCsvRecords(csvPersistableRecords: List<CsvPersistableRecord>) {")
        blankLine()
        appendLine("        dao.bulkInsertOfCsvRecords(csvPersistableRecords)")
        blankLine()
        appendLine("    }")

    }


    private fun `render function currentDbTimestamp`() {

        if (!this.entityDef.hasSystemManagedTimestampEffectiveRange()) {
            return
        }

        addImportFor<Instant>()
        blankLine()
        blankLine()
        appendLine("    fun currentDbTimestamp(): Instant {")
        blankLine()
        appendLine("        return this.dao.currentDbTimestamp()")
        blankLine()
        appendLine("    }")

    }


    private fun `render function findAllEffective`() {

        if (this.entityDef.allowFindAll.value == false || this.entityDef.effectiveRangeDef == null) {
            return
        }

        blankLine()
        blankLine()
        appendLine("    fun findAllEffective(): List<${entityDef.entityUqcn}> {")
        blankLine()
        appendLine("        return this.dao.findAllEffective()")
        blankLine()
        appendLine("    }")

    }


    private fun `render function findAllByFilter`() {

        blankLine()
        blankLine()
        appendLine("    fun findAllBy(filter: ${this.entityDef.entityFilterClassDef.uqcn}): List<${entityDef.entityUqcn}> {")
        blankLine()
        appendLine("        return this.dao.findAllBy(filter)")
        blankLine()
        appendLine("    }")

    }


    private fun `render function findAllByFilterAsSequence`() {

        if (this.entityDef.allowFindAll.value == false) {
            return
        }

        blankLine()
        blankLine()
        appendLine("    fun findAllByFilterAsSequence(filter: ${this.entityDef.entityFilterClassDef.uqcn}): Sequence<${entityDef.entityUqcn}> {")
        blankLine()
        appendLine("        return dao.findAllByFilterAsSequence(filter)")
        blankLine()
        appendLine("    }")

    }


    private fun `render function setFields`() {

        if (this.entityDef.hasNoModifiableFields()) {
            return
        }

        append(
            """
            |
            |
            |    fun setFields(updaters: List<${entityDef.entityUpdaterClassDef.uqcn}>) {
            |
            |        logger.debug("setFields {}", updaters)
            |
            |        this.bulkSetFields(updaters)
            |
            |    }
            |""".trimMargin()
        )

        if (cacheable) {

            val primaryKeyUpdaterFields = if (entityDef.hasCompositePrimaryKey) {
                "updater.primaryKey"
            } else {

                entityDef.primaryKeyClassFields.joinToString(", ") {
                    "updater.${it.classFieldName}"
                }

            }

            appendLine(
                $$"""
                |
                |
                |    fun setFields(updater: $${this.entityDef.entityUpdaterClassDef.uqcn}): Int {
                |
                |        logger.debug("setFields {}", updater)
                |
                |        val updatedCount = this.dao.setFields(updater)
                |
                |        if (updatedCount > 0) {
                |            this.cache.evict($$primaryKeyUpdaterFields)
                |        }
                |
                |        return updatedCount
                |
                |    }""".trimMargin()
            )

        } else {

            appendLine(
                """
                |
                |
                |    fun setFields(updater: ${this.entityDef.entityUpdaterClassDef.uqcn}): Int {
                |
                |        logger.debug("setFields {}", updater)
                |
                |        return this.dao.setFields(updater)
                |
                |    }""".trimMargin()
            )

        }

    }


    private fun `render function bulkSetFields`() {

        if (this.entityDef.hasNoModifiableFields()) {
            return
        }

        blankLine()
        blankLine()
        appendLine("    fun bulkSetFields(updaters: List<${entityDef.entityUpdaterClassDef.uqcn}>) {")
        blankLine()
        appendLine("        logger.debug(\"bulkSetFields {}\", updaters)")
        blankLine()

        if (cacheable) {

            val primaryKeyUpdaterFields = if (entityDef.hasCompositePrimaryKey) {
                "updater.primaryKey"
            } else {
                entityDef.primaryKeyClassFields.joinToString(", ") { "updater.${it.classFieldName}" }
            }

            appendLine("        try {")
            appendLine("            this.dao.bulkSetFields(updaters)")
            appendLine("        } finally {")
            appendLine("            updaters.forEach { updater -> this.cache.evict($primaryKeyUpdaterFields) }")
            appendLine("        }")

        } else {

            appendLine("        this.dao.bulkSetFields(updaters)")

        }

        blankLine()
        appendLine("    }")

    }


    private fun `render function closeEffectiveRange`() {

        if (!entityDef.isManyToManyJoinEntity) return
        if (entityDef.effectiveRangeDef?.managedBy != EffectiveRangeManagedBy.SYSTEM) return
        if (entityDef.effectiveRangeDef?.dateType != EffectiveRangeDateType.TIMESTAMP) return

        addImportFor(Fqcns.JAVA_UTIL_UUID)

        append("""
            |
            |
            |    fun closeEffectiveRange(id: UUID): Boolean {
            |
            |        logger.debug("closeEffectiveRange {}", id)
            |
            |        return this.dao.closeEffectiveRange(id)
            |
            |    }
            |""".trimMargin())

    }


    private fun `render upsert for primary key`() {

        if (this.entityDef.hasSurrogatePrimaryKey == false && this.entityDef.isHistoryEntity == false) {

            renderUpsertForUniqueFields(this.entityDef.primaryKeyFields)

        }

    }


    private fun `render upserts for indexes`() {

        if (this.entityDef.isHistoryEntity) {
            return
        }

        this.entityDef.databaseIndexDefs
            .filter { it.isUnique }
            .forEach { this.renderUpsertForUniqueFields(it.indexDef.entityFieldDefs) }

    }


    private fun renderUpsertForUniqueFields(entityFieldDefs: List<EntityFieldDef>) {

        if (this.entityDef.isModifiable) {
            `render upsert for unique fields for modifiable entity`(entityFieldDefs)
        } else {
            `render upsert for unique fields for unmodifiable entity`(entityFieldDefs)
        }


    }

    private fun `render upsert for unique fields for modifiable entity`(entityFieldDefs: List<EntityFieldDef>) {

        val uniqueFieldNamesAnded = fieldNamesAnded(entityFieldDefs.map { it.classFieldDef })

        val cacheKey = if (entityDef.hasCompositePrimaryKey) {
            "primaryKey"
        } else {
            entityDef.primaryKeyClassFields.map { it.classFieldName }.joinToString(", ")
        }

        blankLine()
        blankLine()
        appendLine("    fun upsertBy${uniqueFieldNamesAnded}(upsertEntity: ${this.entityDef.entityUqcn}): ${entityDef.entityUqcn} {")
        blankLine()
        appendLine($$"        logger.debug(\"upsert {}\", upsertEntity)")
        blankLine()

        if (cacheable) {
            appendLine("        val upsertedEntity = dao.upsertBy${uniqueFieldNamesAnded}(upsertEntity)")
            appendLine("        this.cache.evict(upsertedEntity.$cacheKey)")
            appendLine("        return upsertedEntity")
        } else {
            appendLine("        return dao.upsertBy${uniqueFieldNamesAnded}(upsertEntity)")
        }

        blankLine()
        appendLine("    }")

    }


    private fun `render upsert for unique fields for unmodifiable entity`(entityFieldDefs: List<EntityFieldDef>) {

        val uniqueFieldNamesAnded = fieldNamesAnded(entityFieldDefs.map { it.classFieldDef })

        blankLine()
        blankLine()
        appendLine("    fun upsertBy${uniqueFieldNamesAnded}(upsertEntity: ${this.entityDef.entityUqcn}): ${entityDef.primaryKeyType} {")
        blankLine()
        appendLine("        logger.debug(\"upsert {}\", upsertEntity)")
        blankLine()

        if (cacheable) {
            appendLine("        val pk = dao.upsertBy${uniqueFieldNamesAnded}(upsertEntity)")
            appendLine("        this.cache.evict(pk)")
            appendLine("        return pk")
        } else {
            appendLine("        return dao.upsertBy${uniqueFieldNamesAnded}(upsertEntity)")
        }

        blankLine()
        appendLine("    }")

    }


    private fun `render function deleteByPrimaryKey`() {

        if (this.entityDef.isNotDeletable) {
            return
        }

        if (cacheable) {
            append(
                """
            |
            |
            |    fun deleteByPrimaryKey($primaryKeyFieldNamesAndTypesCsv) {
            |
            |        this.dao.deleteByPrimaryKey($primaryKeyFieldNamesCsv)
            |        this.cache.evict($primaryKeyFieldNamesCsv)
            |
            |    }
            |""".trimMargin()
            )
        } else {
            append(
                """
            |
            |
            |    fun deleteByPrimaryKey($primaryKeyFieldNamesAndTypesCsv) {
            |
            |        this.dao.deleteByPrimaryKey($primaryKeyFieldNamesCsv)
            |
            |    }
            |""".trimMargin()
            )

        }

    }


    private fun `render function deleteAll`() {

        if (entityDef.isNotDeletable || entityDef.allowDeleteAll.value == false) {
            return
        }

        appendLine(
            """
            |
            |
            |    fun deleteAll() {
            |    
            |       this.dao.deleteAll()
            |       
            |    }""".trimMargin()
        )

    }


    private fun `render deleteBy for indexes`() {

        this.entityDef.uniqueIndexDefs.forEach { entityIndexDef -> `render function deleteByForIndex`(entityIndexDef.indexDef) }

    }


    private fun `render function deleteByForIndex`(indexDef: IndexDef) {

        if (this.entityDef.isNotDeletable) {
            return
        }

        if (indexDef.isForIdAndVersion) {
            return
        }

        val classFieldDefs = indexDef.entityFieldDefs.map { it.classFieldDef }
        val functionParameters = buildFunctionParameters(classFieldDefs).joinToString(", ") { it }
        val fieldNamesAnded = fieldNamesAnded(classFieldDefs)
        val fieldNamesCsv = classFieldDefs.map { it.classFieldName }.joinToString()

        appendLine(
            """
            |
            |
            |    fun deleteBy$fieldNamesAnded($functionParameters): Boolean {
            |
            |        return dao.deleteBy$fieldNamesAnded($fieldNamesCsv)
            |
            |    }""".trimMargin()
        )

    }


    private fun `render function removeByPrimaryKey`() {

        if (this.entityDef.isNotDeletable) {
            return
        }

        append(
            """
            |
            |
            |    fun removeByPrimaryKey($primaryKeyFieldNamesAndTypesCsv): ${this.entityDef.entityUqcn}? {
            |
            |        val found = findByPrimaryKeyOrNull($primaryKeyFieldNamesCsv)
            |       
            |        if (found != null) {
            |            deleteByPrimaryKey($primaryKeyFieldNamesCsv)
            |        }
            |       
            |        return found
            |
            |    }
            |""".trimMargin()
        )

    }


    private fun `render function entityRefFor`() {

        if (this.entityDef.hasRefDtoDef == false) {
            return
        }

        val entityRefDef = entityDef.entityRefDef
        addImportFor(entityRefDef.refDtoFqcn)

        append(
            """
            |
            |
            |    fun entityRefFor($primaryKeyFieldNamesAndTypesCsv): ${entityRefDef.dtoUqcn} {
            |
            |        val entity = findByPrimaryKey($primaryKeyFieldNamesCsv)
            |        return ${entityRefDef.constructionFrom("entity", "        ")}
            |
            |    }
            |""".trimMargin()
        )

    }


}
