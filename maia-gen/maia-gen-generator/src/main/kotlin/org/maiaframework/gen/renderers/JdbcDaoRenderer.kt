package org.maiaframework.gen.renderers

import org.maiaframework.domain.ChangeType
import org.maiaframework.gen.renderers.SqlParamFunctions.renderSqlParamAddValueFor
import org.maiaframework.gen.renderers.SqlParamFunctions.sqlParamAddFunctionName
import org.maiaframework.gen.renderers.SqlParamFunctions.sqlParamMapperFunction
import org.maiaframework.gen.spec.definition.EffectiveRangeDateType
import org.maiaframework.gen.spec.definition.EffectiveRangeManagedBy
import org.maiaframework.gen.schema.expected.IndexConditionSql
import org.maiaframework.gen.spec.definition.DatabaseIndexDef
import org.maiaframework.gen.spec.definition.IndexConditionDef
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityFieldDef
import org.maiaframework.gen.spec.definition.EntityHierarchy
import org.maiaframework.gen.spec.definition.EntityRefDef
import org.maiaframework.gen.spec.definition.ForeignKeyFieldDef
import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.IndexDef
import org.maiaframework.gen.spec.definition.RowMapperFunctions
import org.maiaframework.gen.spec.definition.lang.AnnotationDef
import org.maiaframework.gen.spec.definition.lang.BooleanFieldType
import org.maiaframework.gen.spec.definition.lang.BooleanTypeFieldType
import org.maiaframework.gen.spec.definition.lang.BooleanValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField
import org.maiaframework.gen.spec.definition.lang.ClassFieldName
import org.maiaframework.gen.spec.definition.lang.ConstructorArg
import org.maiaframework.gen.spec.definition.lang.DataClassFieldType
import org.maiaframework.gen.spec.definition.lang.UuidFieldType
import org.maiaframework.gen.spec.definition.lang.DoubleFieldType
import org.maiaframework.gen.spec.definition.lang.EnumFieldType
import org.maiaframework.gen.spec.definition.lang.EsDocFieldType
import org.maiaframework.gen.spec.definition.lang.ForeignKeyFieldType
import org.maiaframework.gen.spec.definition.lang.FieldType
import org.maiaframework.gen.spec.definition.lang.FqcnFieldType
import org.maiaframework.gen.spec.definition.lang.InstantFieldType
import org.maiaframework.gen.spec.definition.lang.BigDecimalFieldType
import org.maiaframework.gen.spec.definition.lang.IntFieldType
import org.maiaframework.gen.spec.definition.lang.IntTypeFieldType
import org.maiaframework.gen.spec.definition.lang.IntValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.JoinFetchDtoFieldType
import org.maiaframework.gen.spec.definition.lang.ListFieldType
import org.maiaframework.gen.spec.definition.lang.LocalDateFieldType
import org.maiaframework.gen.spec.definition.lang.LongFieldType
import org.maiaframework.gen.spec.definition.lang.LongTypeFieldType
import org.maiaframework.gen.spec.definition.lang.MapFieldType
import org.maiaframework.gen.spec.definition.lang.ObjectIdFieldType
import org.maiaframework.gen.spec.definition.lang.PeriodFieldType
import org.maiaframework.gen.spec.definition.lang.EntityRefFieldType
import org.maiaframework.gen.spec.definition.lang.RequestDtoFieldType
import org.maiaframework.gen.spec.definition.lang.SetFieldType
import org.maiaframework.gen.spec.definition.lang.SimpleResponseDtoFieldType
import org.maiaframework.gen.spec.definition.lang.StringFieldType
import org.maiaframework.gen.spec.definition.lang.StringTypeFieldType
import org.maiaframework.gen.spec.definition.lang.StringValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.UrlFieldType
import java.time.Instant

class JdbcDaoRenderer(
    private val entityHierarchy: EntityHierarchy
): AbstractKotlinRenderer(
    entityHierarchy.entityDef.daoClassDefToRender
) {


    companion object {

        /** The query for the refs of every record of a split Selectable Entity (ADR-0020), grouped by the reference that splits it. */
        fun findAllRefsByFunctionName(splitByFieldDef: EntityFieldDef) = "findAllRefsBy${splitByFieldDef.classFieldName.firstToUpper()}"

        /** That query for the records of given references only. */
        fun findRefsByFunctionName(splitByFieldDef: EntityFieldDef) = "findRefsBy${splitByFieldDef.classFieldName.firstToUpper()}"

    }


    private val entityDef = entityHierarchy.entityDef


    private val subtypeRowsCondition = entityHierarchy.subtypeRowsCondition()


    /** For a query with no other condition. */
    private val whereSubtypeRows = subtypeRowsCondition?.let { " where $it" }.orEmpty()


    private val andSubtypeRows = subtypeRowsCondition?.let { " and $it" }.orEmpty()


    /** The filter is in brackets because it may be a disjunction. */
    private val filterCondition = subtypeRowsCondition?.let { $$"($whereClause) and $$it" } ?: $$"$whereClause"


    private val primaryKeyFieldNames = if (entityDef.hasCompositePrimaryKey) {
        "primaryKey"
    } else {
        fieldNamesCsv(this.entityDef.primaryKeyClassFields)
    }


    private val primaryKeyNameAndType = if (entityDef.hasCompositePrimaryKey) {
        "primaryKey: ${entityDef.entityPkClassDef.uqcn}"
    } else {
        fieldNamesAndTypesCsv(this.entityDef.primaryKeyClassFields)
    }


    private val mapOfPrimaryKeyFields = "mapOf(${entityDef.primaryKeyClassFields.joinToString(", ") { "\"${it.classFieldName}\" to ${it.classFieldName}" }})"


    private val foreignKeyTableCount = entityDef.allForeignKeyEntityFieldDefs
        .distinctBy(referencedFieldOrTable())
        .groupBy { it.foreignKeyFieldDef!!.foreignEntityDef.schemaAndTableName }
        .mapValues { it.value.size }


    private fun referencedFieldOrTable(): (EntityFieldDef) -> String {
        return {
            it.foreignKeyFieldDef?.foreignKeyFieldName?.value ?: it.foreignKeyFieldDef!!.foreignEntityDef.schemaAndTableName
        }
    }


    private fun historizedForeignKeyFieldDefsFor(entityDef: EntityDef): List<EntityFieldDef> = entityDef.allForeignKeyEntityFieldDefs
        .filter { it.foreignKeyFieldDef!!.foreignEntityDef.withVersionHistory.value }


    private val historizedForeignKeyFieldDefs: List<EntityFieldDef> = historizedForeignKeyFieldDefsFor(entityDef)


    /** The other Entities whose DAOs are needed to look up versions. A Self-reference is looked up in this DAO. */
    private val historizedForeignEntityDefs: List<EntityDef> = (
        if (entityHierarchy.hasSubclasses()) {
            entityHierarchy.concreteEntityDefs.flatMap { historizedForeignKeyFieldDefsFor(it) }
        } else {
            historizedForeignKeyFieldDefs
        }
    ).map { it.foreignKeyFieldDef!! }
        .filterNot { it.isSelfReference }
        .map { it.foreignEntityDef }
        .distinct()


    /**
     * The expression for the version of the record that [fk] points at. A record that points at itself has the
     * version of the history row being written, which after a delete can no longer be read from the table.
     */
    private fun versionLookupFor(
        fk: EntityFieldDef,
        targetId: String,
        entity: String,
        version: String
    ): String {

        val foreignKeyFieldDef = fk.foreignKeyFieldDef!!

        return if (foreignKeyFieldDef.isSelfReference) {
            "if ($targetId == $entity.id) $version else this.findVersionByPrimaryKey($targetId)"
        } else {
            val daoRef = "this.${foreignKeyFieldDef.foreignEntityDef.entityBaseName.firstToLower()}Dao"
            "$daoRef.findVersionByPrimaryKey($targetId)"
        }

    }


    private fun versionLookupLinesFor(fkFieldDefs: List<EntityFieldDef>): String = fkFieldDefs.joinToString("\n") { fk ->
        val versionValName = "${fk.classFieldName}Version"
        if (fk.nullable) {
            "        val $versionValName = entity.${fk.classFieldName}?.let { ${versionLookupFor(fk, "it", "entity", "version")} }"
        } else {
            "        val $versionValName = ${versionLookupFor(fk, "entity.${fk.classFieldName}", "entity", "version")}"
        }
    }


    private fun versionArgsSuffixFor(fkFieldDefs: List<EntityFieldDef>): String = fkFieldDefs.joinToString("") { ", ${it.classFieldName}Version" }


    private fun versionArgsCsvSuffixFor(fkFieldDefs: List<EntityFieldDef>): String = fkFieldDefs.joinToString("") { fk ->
        val lookup = if (fk.nullable) {
            "it.${fk.classFieldName}?.let { id -> ${versionLookupFor(fk, "id", "it", "it.version")} }"
        } else {
            versionLookupFor(fk, "it.${fk.classFieldName}", "it", "it.version")
        }
        ", $lookup"
    }


    private fun versionParamsFor(fkFieldDefs: List<EntityFieldDef>): String = fkFieldDefs.joinToString("") { fk ->
        val type = if (fk.nullable) "Long?" else "Long"
        ",\n        ${fk.classFieldName}Version: $type"
    }


    init {

        addConstructorArg(aClassField("fieldConverter", entityDef.entityFieldConverterClassDef.fqcn).privat().build())

        addConstructorArg(aClassField("jdbcOps", Fqcns.MAIA_JDBC_OPS).privat().build())

        if (entityHierarchy.requiresJsonMapper) {
            addConstructorArg(aClassField("jsonFacade", Fqcns.MAIA_JSON_FACADE).privat().build())
            addConstructorArg(aClassField("jsonMapper", Fqcns.JACKSON_JSON_MAPPER).privat().build())
        }

        this.entityDef.configurableSchemaPropertyName?.let { propertyName ->

            val schemaNameClassFieldDef = aClassField("schemaName", Fqcns.STRING).privat().build()

            val annotationDefs = if (this.entityDef.daoHasSpringAnnotation.value) {
                listOf(AnnotationDef(Fqcns.SPRING_VALUE_ANNOTATION, value = { $$"\"\\${$$propertyName}\"" }))
            } else {
                emptyList()
            }

            addConstructorArg(ConstructorArg(schemaNameClassFieldDef, annotationDefs))

        }

        entityDef.historyEntityDef?.let {
            addConstructorArg(aClassField("historyDao", it.daoFqcn).privat().build())
        }

        if (entityDef.historyEntityDef != null) {
            historizedForeignEntityDefs.forEach { foreignEntityDef ->
                addConstructorArg(
                    aClassField("${foreignEntityDef.entityBaseName.firstToLower()}Dao", foreignEntityDef.daoFqcn).privat().build()
                )
            }
        }

        if (this.entityHierarchy.hasSubclasses()) {
            this.entityHierarchy.concreteEntityDefs.forEach { concreteEntityDef ->
                concreteEntityDef.historyEntityDef?.let { historyEntityDef ->
                    addConstructorArg(aClassField("${historyEntityDef.entityBaseName.firstToLower()}Dao", historyEntityDef.daoFqcn).privat().build())
                }
            }
        }

    }


    override fun renderPreClassFields() {

        addImportFor(this.entityDef.rowMapperClassDef.fqcn)

        val jsonMapperParameter = if (entityHierarchy.requiresJsonMapper) "jsonMapper" else ""

        append("""
            |
            |
            |    private val entityRowMapper = ${entityDef.rowMapperClassDef.uqcn}($jsonMapperParameter)
            |""".trimMargin())

        val primaryKeyRowMapperDef = this.entityDef.primaryKeyRowMapperDef

        if (primaryKeyRowMapperDef == null) {

            addImportFor(Fqcns.MAIA_JDBC_ROW_MAPPER)

            val primaryKeyField = entityDef.primaryKeyFields.first()

            blankLine()
            blankLine()
            appendLine("    private val primaryKeyRowMapper = MaiaRowMapper { rsa -> ${RowMapperFunctions.renderRowMapperField(
                primaryKeyField,
                resultSetFieldName = primaryKeyField.tableColumnName.value,
                nullable = primaryKeyField.nullable,
                indentSize = 0,
                orElseText = "",
                ::addImportFor,
            )} }")

        } else {

            addImportFor(primaryKeyRowMapperDef.classDef.fqcn)

            append("""
                |
                |
                |    private val primaryKeyRowMapper = ${primaryKeyRowMapperDef.classDef.uqcn}()
                |""".trimMargin())

        }

        if (entityDef.hasRefQueries) {

            val refRowMapperClassDef = entityDef.entityRefDef.rowMapperDef.classDef
            addImportFor(refRowMapperClassDef.fqcn)

            append("""
                |
                |
                |    private val refRowMapper = ${refRowMapperClassDef.uqcn}()
                |""".trimMargin())

        }

        entityDef.selectOptionsDef?.splitByFieldDef?.let { splitByFieldDef ->

            addImportFor(Fqcns.MAIA_JDBC_ROW_MAPPER)

            append("""
                |
                |
                |    private val ${refByRowMapperName(splitByFieldDef)} = MaiaRowMapper { rsa -> rsa.readUuid("${splitByFieldDef.tableColumnName}") to refRowMapper.mapRow(rsa) }
                |""".trimMargin())

        }

        if (this.entityDef.isModifiable == false && this.entityDef.isHistoryEntity == false && this.entityDef.uniqueIndexDefs.isNotEmpty()) {

            addImportFor(Fqcns.MAIA_JDBC_ROW_MAPPER)

            append("""
                |
                |
                |    private val idRowMapper = MaiaRowMapper { rs -> rs.readUuid("id") }
                |""".trimMargin())

        }

        if (entityDef.isConcrete && entityDef.entityCrudApiDef?.updateApiDef != null) {

            val hasManyToManyFields = entityDef.fetchForEditDtoDef?.rowMapperDef?.manyToManyFieldDefs?.isNotEmpty() == true
            val fetchForEditRowMapperArgs = buildList {
                if (hasManyToManyFields) add("this.jdbcOps")
                if (jsonMapperParameter.isNotEmpty()) add(jsonMapperParameter)
            }.joinToString(", ")

            append("""
                |
                |
                |    private val fetchForEditDtoRowMapper = ${entityDef.fetchForEditDtoRowMapperClassDef.uqcn}($fetchForEditRowMapperArgs)
                |""".trimMargin())

        }

    }


    override fun renderFunctions() {

        `render the insert function`()
        `render the bulkInsert function`()
        `render the bulkInsertOfCsvRecords function`()
        `render the insertHistory function`()
        `render the bulkInsertHistory function`()
        `render the history function`()
        `render the count function`()
        `render the countWithFilter function`()
        `render the findByPrimaryKey function`()
        `render the findByPrimaryKeyOrNull function`()
        `render the findAllByPrimaryKeys function`()
        `render the findRefByPrimaryKey function`()
        `render the findRefsByPrimaryKeys function`()
        `render the ref queries of a split Selectable Entity`()
        `render the findVersionByPrimaryKey function`()
        `render the existsByPrimaryKey function`()
        `render finders for indexes`()
        `render findAll`()
        `render findAllEffective`()
        `render currentDbTimestamp`()
        `render the findAllByFilter function`()
        `render the findAllByFilterAsSequence function`()
        `render the findPrimaryKeysAsSequence function`()
        `render the findAllPrimaryKeysAsSequence function`()
        `render the findAllByFilterAndPageRequest function`()
        `render the findAllAsSequence function`()
        `render the findAllRefsAsSequence function`()
        `render the existsBy functions`()
        `render the fetchForEdit function`()
        `render upsert for primary key`()
        `render upserts for indexes`()
        `render the setFields function`()
        `render the bulkSetFields function`()
        `render the closeEffectiveRange function`()
        `render the deleteByPrimaryKey function`()
        `render the deleteAll function`()
        `render deleteBy for indexes`()

    }


    private fun `render the insert function`() {

        addImportFor(Fqcns.MAIA_SQL_PARAMS)

        if (entityHierarchy.hasSubclasses()) {

            `render the insert function classes with subclasses`()

        } else {

            `render the insert function for leaf classes`()

        }

    }


    private fun `render the insert function classes with subclasses`() {

        append("""
            |
            |
            |    fun insert(entity: ${entityDef.entityUqcn}) {
            |
            |        when (entity) {
            |""".trimMargin()
        )

        entityHierarchy.concreteEntityDefs.forEach { entityDef ->
            addImportFor(entityDef.entityClassDef.fqcn)
            appendLine("            is ${entityDef.entityUqcn} -> insert${entityDef.entityUqcn}(entity)")
        }

        append("""
            |        }
            |
            |    }
            |""".trimMargin()
        )

        entityHierarchy.concreteEntityDefs.forEach { entityDef ->
            `render function insertSubclass`(entityDef)
        }

    }


    private fun `render the insert function for leaf classes`() {

        append("""
            |
            |
            |    fun insert(entity: ${entityDef.entityUqcn}) {
            |""".trimMargin()
        )

        renderFunctionInsertFor(entityDef)

        append("""
            |
            |    }
            |""".trimMargin()
        )

    }


    private fun `render function insertSubclass`(entityDef: EntityDef) {

        append("""
            |
            |
            |    private fun insert${entityDef.entityUqcn}(entity: ${entityDef.entityUqcn}) {
            |""".trimMargin())

        renderFunctionInsertFor(entityDef)

        append("""
            |
            |    }
            |""".trimMargin())

    }


    private fun renderFunctionInsertFor(entityDef: EntityDef) {

        blankLine()
        appendLine("        jdbcOps.update(")
        appendLine("            \"\"\"")
        appendLine("            insert into ${entityDef.schemaAndTableName} (")

        if (entityDef.typeDiscriminatorOrNull != null) {
            appendLine("                type_discriminator,")
        }

        renderStrings(entityDef.databaseColumnNames(), indent = 16)
        newLine()

        appendLine("            ) values (")

        if (entityDef.typeDiscriminatorOrNull != null) {

            if (entityHierarchy.hasSubclasses()) {
                appendLine("                :typeDiscriminator,")
            } else {
                appendLine("                '${entityDef.typeDiscriminator}',")
            }
        }

        val fieldNames = EffectiveTimestampRendererHelper.collapseEffectiveValuePlaceholders(
            entityDef,
            entityDef.allEntityFieldsSorted.filterNot { it.isDerived.value }.map { ":${it.classFieldName.value}" }
        )
        renderStrings(fieldNames, indent = 16)
        newLine()

        appendLine("            )")
        appendLine("            \"\"\".trimIndent(),")
        renderSqlParamsForEntity(entityDef, 12)
        appendLine("        )")

        if (entityDef.withVersionHistory.value) {
            addImportFor<ChangeType>()
            blankLine()
            appendLine("        insertHistory(entity, ChangeType.CREATE)")
        }
    }

    private fun `render the bulkInsert function`() {

        addImportFor(Fqcns.MAIA_SQL_PARAMS)

        blankLine()
        blankLine()
        appendLine("    fun bulkInsert(entities: List<${entityDef.entityUqcn}>) {")
        blankLine()
        appendLine("        jdbcOps.batchUpdate(")
        appendLine("            \"\"\"")
        appendLine("            insert into ${entityDef.schemaAndTableName} (")

        if (entityDef.typeDiscriminatorOrNull != null) {
            appendLine("                type_discriminator,")
        }

        renderStrings(entityDef.databaseColumnNames(), indent = 16)
        newLine()
        appendLine("            ) values (")

        if (entityDef.typeDiscriminatorOrNull != null) {

            if (entityHierarchy.hasSubclasses()) {
                appendLine("                :typeDiscriminator,")
            } else {
                appendLine("                '${entityDef.typeDiscriminator}',")
            }

        }

        val fieldNames = EffectiveTimestampRendererHelper.collapseEffectiveValuePlaceholders(
            entityDef,
            entityDef.allEntityFieldsSorted.filterNot { it.isDerived.value }.map { ":${it.classFieldName.value}" }
        )
        renderStrings(fieldNames, indent = 16)
        newLine()
        appendLine("            )")
        appendLine("            \"\"\".trimIndent(),")
        appendLine("            entities.map { entity ->")
        renderSqlParamsForEntity(entityDef, 16)
        appendLine("            }")
        appendLine("        )")

        if (entityDef.withVersionHistory.value) {
            blankLine()
            appendLine("        bulkInsertHistory(entities, ChangeType.CREATE)")
        }

        blankLine()
        appendLine("    }")

    }


    private fun `render the bulkInsertOfCsvRecords function`() {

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
        appendLine("        jdbcOps.batchUpdate(")
        appendLine("            \"\"\"")
        appendLine("            insert into ${entityDef.schemaAndTableName} (")

        if (entityDef.typeDiscriminatorOrNull != null) {
            appendLine("                type_discriminator,")
        }

        val databaseColumnNames = entityDef.allEntityFieldsSorted.filterNot { it.isDerived.value }.map { it.tableColumnName.value }
        renderStrings(databaseColumnNames, indent = 16)
        newLine()
        appendLine("            ) values (")

        if (entityDef.typeDiscriminatorOrNull != null) {

            if (entityHierarchy.hasSubclasses()) {
                appendLine("                :typeDiscriminator,")
            } else {
                appendLine("                '${entityDef.typeDiscriminator}',")
            }

        }

        val fieldNames = entityDef.allEntityFieldsSorted.filterNot { it.isDerived.value }.map { ":${it.tableColumnName}" }
        renderStrings(fieldNames, indent = 16)
        newLine()
        appendLine("            )")
        appendLine("            \"\"\".trimIndent(),")
        appendLine("            csvPersistableRecords.map { csvPersistableRecord ->")
        blankLine()
        appendLine("                val sqlParams = SqlParams()")
        addImportFor(Fqcns.MAIA_UUID_FACTORY)
        appendLine("                sqlParams.addValue(\"id\", UUIDFactory.newId())")
        appendLine("                sqlParams.addValue(\"created_timestamp\", Instant.now())")
        appendLine("                sqlParams.addValue(\"file_storage_id\", csvPersistableRecord.fileStorageId)")
        appendLine("                sqlParams.addValue(\"line_number\", csvPersistableRecord.lineNumber)")
        blankLine()
        appendLine("                csvPersistableRecord.fields.forEach { field ->")
        appendLine("                    sqlParams.addValue(field.tableColumnName, field.value)")
        appendLine("                }")
        blankLine()
        appendLine("                sqlParams")
        blankLine()
        appendLine("            }")
        appendLine("        )")

        if (entityDef.withVersionHistory.value) {
            blankLine()
            appendLine("        bulkInsertHistory(entities, ChangeType.CREATE)")
        }

        blankLine()
        appendLine("    }")

    }


    private fun `render the insertHistory function`() {

        if (entityDef.historyEntityDef == null) {
            return
        }

        addImportFor<ChangeType>()

        if (entityHierarchy.hasSubclasses()) {

            entityHierarchy.concreteEntityDefs.forEach { entityDef ->

                val fkFieldDefs = historizedForeignKeyFieldDefsFor(entityDef)
                val versionLookupLines = versionLookupLinesFor(fkFieldDefs)
                val versionArgsSuffix = versionArgsSuffixFor(fkFieldDefs)

                append("""
                    |
                    |
                    |    private fun insertHistory(entity: ${entityDef.entityUqcn}, changeType: ChangeType) {
                    |
                    |        insertHistory(entity, entity.version, changeType)
                    |
                    |    }
                    |
                    |
                    |    private fun insertHistory(entity: ${entityDef.entityUqcn}, version: Long, changeType: ChangeType) {
                    |
                    |""".trimMargin())

                if (versionLookupLines.isNotEmpty()) {
                    appendLine(versionLookupLines)
                    blankLine()
                }

                append("""
                    |        this.historyDao.insert(history(entity, version, changeType$versionArgsSuffix))
                    |
                    |    }
                    |""".trimMargin())

            }

        } else {

            val versionLookupLines = versionLookupLinesFor(historizedForeignKeyFieldDefs)
            val versionArgsSuffix = versionArgsSuffixFor(historizedForeignKeyFieldDefs)

            append("""
                |
                |
                |    private fun insertHistory(entity: ${entityDef.entityUqcn}, changeType: ChangeType) {
                |
                |        insertHistory(entity, entity.version, changeType)
                |
                |    }
                |
                |
                |    private fun insertHistory(entity: ${entityDef.entityUqcn}, version: Long, changeType: ChangeType) {
                |
                |""".trimMargin())

            if (versionLookupLines.isNotEmpty()) {
                appendLine(versionLookupLines)
                blankLine()
            }

            append("""
                |        this.historyDao.insert(history(entity, version, changeType$versionArgsSuffix))
                |
                |    }
                |""".trimMargin())

        }

    }


    private fun `render the bulkInsertHistory function`() {

        if (entityDef.historyEntityDef == null) {
            return
        }

        addImportFor<ChangeType>()

        if (entityHierarchy.hasSubclasses()) {

            // NOTE: both callers of this hierarchy-dispatch bulkInsertHistory pass entities whose
            // `.version` is ALREADY the target version to record in history - bulkInsert's freshly
            // constructed entities already carry their initial version (see CrudServiceRenderer's
            // `val version = 1L`), and bulkSetFields's entities are re-fetched post-UPDATE via
            // findAllByPrimaryKeys, so `.version` already reflects the incremented value. Do not
            // add `+ 1` here - that was a real bug (fixed once already; see git history) that silently
            // recorded the wrong version for every hierarchy entity's history rows. The non-hierarchy
            // bulkInsertHistory branch below, and single-row insertHistory, both correctly use
            // `.version`/`entity.version` as-is for the same reason - keep this branch consistent with them.

            blankLine()
            blankLine()
            appendLine("    private fun bulkInsertHistory(entities: List<${entityDef.entityUqcn}>, changeType: ChangeType) {")
            blankLine()
            appendLine("        val entitiesByType: Map<String, List<${entityDef.entityUqcn}>> = entities.groupBy { entity ->")
            appendLine("            when (entity) {")

            entityHierarchy.concreteEntityDefs.forEach { entityDef ->
                appendLine("                is ${entityDef.entityUqcn} -> \"${entityDef.typeDiscriminator}\"")
            }

            appendLine("                else -> throw RuntimeException(\"Not going to happen (tm)\")")
            appendLine("            }")
            appendLine("        }")

            entityHierarchy.concreteEntityDefs.forEach { entityDef ->

                val fkFieldDefs = historizedForeignKeyFieldDefsFor(entityDef)

                blankLine()
                appendLine("        val entities${entityDef.typeDiscriminator}: List<${entityDef.entityUqcn}> = entitiesByType[\"${entityDef.typeDiscriminator}\"] as? List<${entityDef.entityUqcn}> ?: emptyList()")

                if (fkFieldDefs.isEmpty()) {
                    appendLine("        val ${entityDef.historyEntityDef!!.entityUqcn.firstToLower()}List = entities${entityDef.typeDiscriminator}.map { history(it, it.version, changeType) }")
                } else {
                    val versionLookupsCsv = fkFieldDefs.joinToString(", ") { fk ->
                        val foreignEntityDef = fk.foreignKeyFieldDef!!.foreignEntityDef
                        val daoRef = "this.${foreignEntityDef.entityBaseName.firstToLower()}Dao"
                        if (fk.nullable) {
                            "it.${fk.classFieldName}?.let { id -> $daoRef.findVersionByPrimaryKey(id) }"
                        } else {
                            "$daoRef.findVersionByPrimaryKey(it.${fk.classFieldName})"
                        }
                    }
                    appendLine("        val ${entityDef.historyEntityDef!!.entityUqcn.firstToLower()}List = entities${entityDef.typeDiscriminator}.map { history(it, it.version, changeType, $versionLookupsCsv) }")
                }

                appendLine("        this.${entityDef.historyEntityDef!!.daoFqcn.uqcn.firstToLower()}.bulkInsert(${entityDef.historyEntityDef!!.entityUqcn.firstToLower()}List)")

            }

            blankLine()
            appendLine("    }")

        } else {

            val versionArgsSuffix = versionArgsCsvSuffixFor(historizedForeignKeyFieldDefs)

            append("""
                |
                |
                |    private fun bulkInsertHistory(entities: List<${entityDef.entityUqcn}>, changeType: ChangeType) {
                |
                |        val historyEntities = entities.map { history(it, it.version, changeType$versionArgsSuffix) }
                |        this.historyDao.bulkInsert(historyEntities)
                |
                |    }
                |""".trimMargin())

        }

    }


    private fun `render the history function`() {

        val historyEntityDef = this.entityDef.historyEntityDef
            ?: return

        addImportFor<ChangeType>()

        if (entityHierarchy.hasSubclasses()) {

            entityHierarchy.concreteEntityDefs.forEach { entityDef ->

                addImportFor(entityDef.historyEntityDef!!.entityFqcn)

                val versionParams = versionParamsFor(historizedForeignKeyFieldDefsFor(entityDef))

                blankLine()
                blankLine()
                appendLine("    private fun history(")
                appendLine("        entity: ${entityDef.entityUqcn},")
                appendLine("        version: Long,")
                appendLine("        changeType: ChangeType$versionParams")
                appendLine("    ): ${entityDef.historyEntityDef!!.entityUqcn} {")
                blankLine()

                if (entityDef.hasSurrogatePrimaryKey) {
                    appendLine("        val id = entity.id")
                }

                entityDef.allEntityFieldsSorted.filterNot { it.isPrimaryKey.isSurrogate || it.classFieldName == ClassFieldName.version }.forEach { fd ->
                    appendLine("        val ${fd.classFieldName} = entity.${fd.classFieldName}")
                }

                EntityRendererHelper.renderCallToEntityConstructor(entityDef.historyEntityDef!!, indentSize = 8, renderer = this)

                blankLine()
                appendLine("    }")

            }

        } else {

            val versionParams = versionParamsFor(historizedForeignKeyFieldDefs)

            blankLine()
            blankLine()
            appendLine("    private fun history(")
            appendLine("        entity: ${this.entityDef.entityUqcn},")
            appendLine("        version: Long,")
            appendLine("        changeType: ChangeType$versionParams")
            appendLine("    ): ${historyEntityDef.entityUqcn} {")
            blankLine()

            if (entityDef.hasSurrogatePrimaryKey) {
                appendLine("        val id = entity.id")
            }

            this.entityDef.allEntityFieldsSorted.filterNot { it.isPrimaryKey.isSurrogate || it.classFieldName == ClassFieldName.version }.forEach { fd ->
                appendLine("        val ${fd.classFieldName} = entity.${fd.classFieldName}")
            }

            EntityRendererHelper.renderCallToEntityConstructor(historyEntityDef, indentSize = 8, renderer = this)

            blankLine()
            appendLine("    }")

        }

    }


    private fun renderSqlParamsForEntity(
        entityDef: EntityDef,
        indentSize: Int
    ) {

        val indent = "".padStart(indentSize, ' ')

        appendLine("${indent}SqlParams().apply {")

        if (entityDef.typeDiscriminatorOrNull != null && entityHierarchy.hasSubclasses()) {
            addImportFor(entityDef.metaClassDef.fqcn)
            appendLine("$indent    addValue(\"typeDiscriminator\", ${entityDef.metaClassDef.uqcn}.TYPE_DISCRIMINATOR)")
        }

        `render SqlParams addValue lines for`("entity", entityDef, indentSize + 4)

        appendLine("$indent}")

    }


    private fun `render the findByPrimaryKey function`() {

        this.entityDef.primaryKeyClassFields.forEach { addImportFor(it.fieldType) }
        blankLine()
        blankLine()
        appendLine("    @Throws(EntityNotFoundException::class)")
        appendLine("    fun findByPrimaryKey($primaryKeyNameAndType): ${entityDef.entityUqcn} {")
        blankLine()
        appendLine("        return findByPrimaryKeyOrNull($primaryKeyFieldNames)")
        `render the throw if not found`()
        blankLine()
        appendLine("    }")

    }


    /** Completes a `return` of a query result that may be null. */
    private fun `render the throw if not found`() {

        addImportFor(Fqcns.MAIA_ENTITY_NOT_FOUND_EXCEPTION)
        addImportFor(Fqcns.MAIA_ENTITY_CLASS_AND_PK)

        appendLine("            ?: throw EntityNotFoundException(")
        appendLine("                EntityClassAndPk(")
        appendLine("                    ${entityDef.entityUqcn}::class.java,")
        appendLine("                    mapOf(")

        if (entityDef.hasCompositePrimaryKey) {

            this.entityDef.primaryKeyFields.forEach { field ->
                appendLine("                        \"${field.classFieldName}\" to primaryKey.${field.classFieldName},")
            }

        } else {

            this.entityDef.primaryKeyFields.forEach { field ->
                appendLine("                        \"${field.classFieldName}\" to ${field.classFieldName},")
            }

        }

        appendLine("                    )")
        appendLine("                ),")
        appendLine("                ${entityDef.metaClassDef.uqcn}.TABLE_NAME")
        appendLine("            )")

    }


    private fun `render the findByPrimaryKeyOrNull function`() {

        val fieldNamesAndTypesCsv = this.entityDef.primaryKeyFields.joinToString(", ") {
            "${it.classFieldName}: ${it.fieldType.unqualifiedToString}"
        }

        blankLine()
        blankLine()

        if (entityDef.hasCompositePrimaryKey) {
            appendLine("    fun findByPrimaryKeyOrNull(primaryKey: ${entityDef.entityPkClassDef.uqcn}): ${entityDef.entityUqcn}? {")
        } else {
            appendLine("    fun findByPrimaryKeyOrNull($fieldNamesAndTypesCsv): ${entityDef.entityUqcn}? {")
        }

        blankLine()
        `render the query by primary key`(EffectiveTimestampRendererHelper.selectStarClause(entityDef), "this.entityRowMapper")
        blankLine()
        appendLine("    }")


    }


    /** A `return` of the one row with the given primary key, or null. */
    private fun `render the query by primary key`(selectClause: String, rowMapper: String) {

        val whereClauseFields = this.entityDef.primaryKeyFields.joinToString(" and ") {
            "${it.tableColumnName} = :${it.classFieldName}"
        }

        appendLine("        return jdbcOps.queryForList(")
        appendLine("            \"$selectClause from ${this.entityDef.schemaAndTableName} where $whereClauseFields$andSubtypeRows\",")
        appendLine("            SqlParams().apply {")

        if (entityDef.hasCompositePrimaryKey) {

            this.entityDef.primaryKeyFields.forEach {
                renderSqlParamAddValueFor(it, "                ", entityParameterName = "primaryKey", 12, { line -> appendLine(line) })
            }

        } else {

            this.entityDef.primaryKeyFields.forEach {
                renderSqlParamAddValueFor(it, "                ", entityParameterName = null, 8, { line -> appendLine(line) })
            }

        }

        appendLine("            },")
        appendLine("            $rowMapper")
        appendLine("        ).firstOrNull()")

    }


    private fun `render the findRefByPrimaryKey function`() {

        if (entityDef.hasFindRefByPrimaryKeyQuery == false) {
            return
        }

        val entityRefDef = entityDef.entityRefDef
        addImportFor(entityRefDef.refDtoFqcn)
        addImportFor(Fqcns.MAIA_SQL_PARAMS)

        blankLine()
        blankLine()
        appendLine("    @Throws(EntityNotFoundException::class)")
        appendLine("    fun findRefByPrimaryKey($primaryKeyNameAndType): ${entityRefDef.dtoUqcn} {")
        blankLine()
        `render the query by primary key`(refSelectClause(), "this.refRowMapper")
        `render the throw if not found`()
        blankLine()
        appendLine("    }")

    }


    /** Selects only the columns that the RefDto row mapper reads. */
    private fun refSelectClause(): String {

        return "select ${entityDef.entityRefDef.tableColumnNames.joinToString(", ")}"

    }


    private fun `render the findAllByPrimaryKeys function`() {

        blankLine()
        blankLine()

        if (entityDef.hasCompositePrimaryKey) {

            appendLine("    fun findAllByPrimaryKeys(primaryKeys: List<${entityDef.entityPkClassDef.uqcn}>): List<${entityDef.entityUqcn}> {")
            blankLine()
            appendLine("        return primaryKeys.mapNotNull { findByPrimaryKeyOrNull(it) }")
            blankLine()
            appendLine("    }")

        } else {

            `render a query by primary keys`(
                "findAllByPrimaryKeys",
                entityDef.entityUqcn.value,
                EffectiveTimestampRendererHelper.selectStarClause(entityDef),
                "this.entityRowMapper"
            )

        }

    }


    private fun `render the findRefsByPrimaryKeys function`() {

        if (entityDef.hasRefListQueries == false) {
            return
        }

        val entityRefDef = entityDef.entityRefDef
        addImportFor(entityRefDef.refDtoFqcn)

        blankLine()
        blankLine()
        `render a query by primary keys`("findRefsByPrimaryKeys", entityRefDef.dtoUqcn.toString(), refSelectClause(), "this.refRowMapper")

    }


    /** The queries behind the lists of a split Selectable Entity (ADR-0020), whose foreign key refers to a UUID. */
    private fun `render the ref queries of a split Selectable Entity`() {

        val splitByFieldDef = entityDef.selectOptionsDef?.splitByFieldDef ?: return

        val entityRefDef = entityDef.entityRefDef
        val fieldName = splitByFieldDef.classFieldName
        val columnName = splitByFieldDef.tableColumnName
        val columnNames = (entityRefDef.tableColumnNames + columnName.value).distinct().joinToString(", ")
        val selectFrom = "select $columnNames from ${entityDef.schemaAndTableName}"
        val mapType = "Map<UUID, List<${entityRefDef.dtoUqcn}>>"
        val groupByReference = ".groupBy({ it.first }, { it.second })"

        addImportFor(entityRefDef.refDtoFqcn)
        addImportFor(Fqcns.JAVA_UTIL_UUID)
        addImportFor(Fqcns.MAIA_SQL_PARAMS)
        addImportFor(Fqcns.SQL_TYPES)

        append("""
            |
            |
            |    /** The Entity refs of all records, grouped by [${entityDef.entityUqcn}.$fieldName]. */
            |    fun ${findAllRefsByFunctionName(splitByFieldDef)}(): $mapType {
            |
            |        return this.jdbcOps.queryForSequence(
            |            "$selectFrom$whereSubtypeRows",
            |            SqlParams(),
            |            this.${refByRowMapperName(splitByFieldDef)}
            |        )$groupByReference
            |
            |    }
            |
            |
            |    /** The Entity refs of the records whose [${entityDef.entityUqcn}.$fieldName] is one of [ids], grouped by it. */
            |    fun ${findRefsByFunctionName(splitByFieldDef)}(ids: List<UUID>): $mapType {
            |
            |        if (ids.isEmpty()) {
            |            return emptyMap()
            |        }
            |
            |        return this.jdbcOps.queryForSequence(
            |            "$selectFrom where $columnName in (:ids)$andSubtypeRows",
            |            SqlParams().apply {
            |                addValue("ids", ids, Types.OTHER)
            |            },
            |            this.${refByRowMapperName(splitByFieldDef)}
            |        )$groupByReference
            |
            |    }
            |""".trimMargin())

    }


    private fun refByRowMapperName(splitByFieldDef: EntityFieldDef) = "refBy${splitByFieldDef.classFieldName.firstToUpper()}RowMapper"


    /** For an Entity with a single primary key field. */
    private fun `render a query by primary keys`(functionName: String, rowType: String, selectClause: String, rowMapper: String) {

        val pkField = entityDef.primaryKeyFields.single()
        val pkFieldType = pkField.fieldType

        addImportFor(pkFieldType)
        addImportFor(Fqcns.SQL_TYPES)

        val pkTypeName = pkFieldType.unqualifiedToString
        val sqlTypeName = pkFieldType.sqlType ?: "VARCHAR"
        val rawValueMappingExpression = `raw value mapping expression for`(pkFieldType)

        appendLine("    fun $functionName(ids: List<$pkTypeName>): List<$rowType> {")
        blankLine()
        appendLine("        if (ids.isEmpty()) {")
        appendLine("            return emptyList()")
        appendLine("        }")
        blankLine()
        appendLine("        return jdbcOps.queryForList(")
        appendLine("            \"$selectClause from ${entityDef.schemaAndTableName} where ${pkField.tableColumnName} in (:ids)$andSubtypeRows\",")
        appendLine("            SqlParams().apply {")
        appendLine("                addValue(\"ids\", ids.map { $rawValueMappingExpression }, Types.$sqlTypeName)")
        appendLine("            },")
        appendLine("            $rowMapper")
        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    /**
     * The expression (using `it` as the list element) that unwraps a primary key value's
     * underlying JDBC-compatible representation, for use inside `ids.map { ... }` when
     * binding a list of primary key values for an `in (:ids)` clause.
     */
    private fun `raw value mapping expression for`(fieldType: FieldType): String {

        return when (fieldType) {
            is BooleanFieldType -> "it"
            is BooleanTypeFieldType -> "it.value"
            is BooleanValueClassFieldType -> "it.value"
            is DataClassFieldType -> TODO("YAGNI?")
            is DoubleFieldType -> "it"
            is EnumFieldType -> "it.name"
            is EsDocFieldType -> TODO("YAGNI?")
            is ForeignKeyFieldType -> if (fieldType.pkFieldType is UuidFieldType) "it.toString()" else "it.value"
            is FqcnFieldType -> TODO("YAGNI?")
            is JoinFetchDtoFieldType -> TODO("YAGNI?")
            is EntityRefFieldType -> TODO("YAGNI?")
            is InstantFieldType -> TODO("YAGNI?")
            is IntFieldType -> "it"
            is BigDecimalFieldType -> "it"
            is IntTypeFieldType -> "it.value"
            is IntValueClassFieldType -> "it.value"
            is ListFieldType -> TODO("YAGNI?")
            is LocalDateFieldType -> TODO("YAGNI?")
            is LongFieldType -> "it"
            is LongTypeFieldType -> "it.value"
            is MapFieldType -> TODO("YAGNI?")
            is ObjectIdFieldType -> TODO("YAGNI?")
            is PeriodFieldType -> TODO("YAGNI?")
            is RequestDtoFieldType -> TODO("YAGNI?")
            is SetFieldType -> TODO("YAGNI?")
            is SimpleResponseDtoFieldType -> "it"
            is StringFieldType -> "it"
            is StringTypeFieldType -> "it.value"
            is StringValueClassFieldType -> "it.value"
            is UrlFieldType -> "it"
            is UuidFieldType -> "it"
        }

    }


    private fun `render the findVersionByPrimaryKey function`() {

        if (entityDef.withVersionHistory.value == false || entityDef.hasSurrogatePrimaryKey == false) {
            return
        }

        addImportFor(Fqcns.JAVA_UTIL_UUID)

        append("""
            |
            |
            |    fun findVersionByPrimaryKey(id: UUID): Long {
            |
            |        return jdbcOps.queryForLong(
            |            "select version from ${entityDef.schemaAndTableName} where id = :id$andSubtypeRows",
            |            SqlParams().apply {
            |                addValue("id", id)
            |            }
            |        )
            |
            |    }
            |""".trimMargin())

    }


    private fun `render the count function`() {

        blankLine()
        blankLine()
        appendLine("    fun count(): Long {")
        blankLine()
        appendLine("        return jdbcOps.queryForLong(")
        appendLine("            \"select count(*) from ${entityDef.schemaAndTableName}$whereSubtypeRows\",")
        appendLine("            SqlParams()")
        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    private fun `render the countWithFilter function`() {

        blankLine()
        blankLine()
        appendLine("    fun count(filter: ${this.entityDef.entityFilterClassDef.uqcn}): Long {")
        blankLine()
        appendLine("        val whereClause = filter.whereClause(this.fieldConverter)")
        appendLine("        val sqlParams = SqlParams()")
        blankLine()
        appendLine("        filter.populateSqlParams(sqlParams)")
        blankLine()
        appendLine("        return jdbcOps.queryForLong(")
        appendLine("            \"\"\"")
        appendLine("            select count(*) from ${entityDef.schemaAndTableName}")
        appendLine("            where $filterCondition")
        appendLine("            \"\"\".trimIndent(),")
        appendLine("            sqlParams")
        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    private fun `render findAll`() {

        if (this.entityDef.allowFindAll.value == false) {
            return
        }

        blankLine()
        blankLine()
        appendLine("    fun findAll(): List<${entityDef.entityUqcn}> {")
        blankLine()
        appendLine("        return this.jdbcOps.queryForList(")
        appendLine("            \"${EffectiveTimestampRendererHelper.selectStarClause(entityDef)} from ${entityDef.schemaAndTableName}$whereSubtypeRows\",")
        appendLine("            SqlParams(),")
        appendLine("            this.entityRowMapper")
        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    /**
     * System-managed effective ranges are compared with the database clock (`current_timestamp`), so the
     * timestamps they start from must come from that clock too, not from a JVM clock that may be skewed.
     */
    private fun `render currentDbTimestamp`() {

        if (!this.entityDef.hasSystemManagedTimestampEffectiveRange()) {
            return
        }

        addImportFor<Instant>()
        blankLine()
        blankLine()
        appendLine("    fun currentDbTimestamp(): Instant {")
        blankLine()
        appendLine("        return this.jdbcOps.queryForObjectOrNull(\"select clock_timestamp() as now\", SqlParams()) { rsa -> rsa.readInstant(\"now\") }!!")
        blankLine()
        appendLine("    }")

    }


    private fun `render findAllEffective`() {

        if (this.entityDef.allowFindAll.value == false || this.entityDef.effectiveRangeDef == null) {
            return
        }

        blankLine()
        blankLine()
        appendLine("    fun findAllEffective(): List<${entityDef.entityUqcn}> {")
        blankLine()
        appendLine("        return this.jdbcOps.queryForList(\"\"\"")

        if (this.entityDef.hasEffectiveTimestamps) {
            appendLine("            ${EffectiveTimestampRendererHelper.selectStarClause(entityDef)} from ${entityDef.schemaAndTableName}")
            appendLine("            where ${EffectiveTimestampRendererHelper.EFFECTIVE_RANGE_WHERE_CLAUSE}")
        } else {
            appendLine("            select * from ${entityDef.schemaAndTableName}")
            appendLine("            where effective_from <= current_timestamp")
            appendLine("            and (effective_to > current_timestamp or effective_to is null)")
        }

        `append the subtype rows clause`()
        appendLine("            \"\"\".trimIndent(),")
        appendLine("            SqlParams(),")
        appendLine("            this.entityRowMapper")
        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    private fun `render the findAllByFilter function`() {

        blankLine()
        blankLine()
        appendLine("    fun findAllBy(filter: ${this.entityDef.entityFilterClassDef.uqcn}): List<${entityDef.entityUqcn}> {")
        blankLine()
        appendLine("        val whereClause = filter.whereClause(this.fieldConverter)")
        appendLine("        val sqlParams = SqlParams()")
        blankLine()
        appendLine("        filter.populateSqlParams(sqlParams)")
        blankLine()
        appendLine("        return this.jdbcOps.queryForList(")
        if (entityDef.hasEffectiveTimestamps) {
            appendLine("            \"\"\"")
            appendLine("            select ")
            appendLine("                *,")
            appendLine("                lower(effective_range) as effective_from,")
            appendLine("                upper(effective_range) as effective_to")
            appendLine("            from ${entityDef.schemaAndTableName}")
            appendLine("            where $filterCondition")
            appendLine("            \"\"\".trimIndent(),")
        } else {
            appendLine($$"            \"$${EffectiveTimestampRendererHelper.selectStarClause(entityDef)} from $${entityDef.schemaAndTableName} where $$filterCondition\",")
        }
        appendLine("            sqlParams,")
        appendLine("            this.entityRowMapper")
        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    private fun `render the findAllByFilterAsSequence function`() {

        if (this.entityDef.allowFindAll.value == false) {
            return
        }

        blankLine()
        blankLine()
        appendLine("    fun findAllByFilterAsSequence(filter: ${this.entityDef.entityFilterClassDef.uqcn}): Sequence<${entityDef.entityUqcn}> {")
        blankLine()
        appendLine("        val whereClause = filter.whereClause(this.fieldConverter)")
        appendLine("        val sqlParams = SqlParams()")
        blankLine()
        appendLine("        filter.populateSqlParams(sqlParams)")
        blankLine()
        appendLine("        return this.jdbcOps.queryForSequence(")
        appendLine($$"            \"$${EffectiveTimestampRendererHelper.selectStarClause(entityDef)} from $${entityDef.schemaAndTableName} where $$filterCondition\",")
        appendLine("            sqlParams,")
        appendLine("            this.entityRowMapper")
        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    private fun `render the findPrimaryKeysAsSequence function`() {

        val primaryKeyTableColumnNames = this.entityDef.primaryKeyFields.map { it.tableColumnName }.joinToString(", ")
        val primaryKeyTypeUqcn = this.entityDef.primaryKeyType

        blankLine()
        blankLine()
        appendLine("    fun findPrimaryKeysAsSequence(filter: ${this.entityDef.entityFilterClassDef.uqcn}): Sequence<$primaryKeyTypeUqcn> {")
        blankLine()
        appendLine("        val whereClause = filter.whereClause(this.fieldConverter)")
        appendLine("        val sqlParams = SqlParams()")
        blankLine()
        appendLine("        filter.populateSqlParams(sqlParams)")
        blankLine()
        appendLine("        return this.jdbcOps.queryForSequence(")
        appendLine($$"            \"select $$primaryKeyTableColumnNames from $${entityDef.schemaAndTableName} where $$filterCondition\",")
        appendLine("            sqlParams,")

        if (entityDef.hasSurrogatePrimaryKey) {
            appendLine("            { rsa -> rsa.readUuid(\"id\") }")
        } else {
            appendLine("            this.primaryKeyRowMapper")
        }

        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    private fun `render the findAllByFilterAndPageRequest function`() {

        addImportFor(Fqcns.SPRING_PAGEABLE)

        blankLine()
        blankLine()
        appendLine("    fun findAllBy(filter: ${this.entityDef.entityFilterClassDef.uqcn}, pageable: Pageable): List<${entityDef.entityUqcn}> {")
        blankLine()
        appendLine("        val whereClause = filter.whereClause(this.fieldConverter)")
        appendLine("        val orderByClause = orderByClauseFor(pageable)")
        appendLine("        val limitClause = limitClauseFor(pageable)")
        appendLine("        val offsetClause = offsetClauseFor(pageable)")
        blankLine()
        appendLine("        val sqlParams = SqlParams()")
        blankLine()
        appendLine("        filter.populateSqlParams(sqlParams)")
        blankLine()
        appendLine("        return this.jdbcOps.queryForList(")
        if (entityDef.hasEffectiveTimestamps) {
            appendLine("            \"\"\"")
            appendLine("            select")
            appendLine("                *,")
            appendLine("                lower(effective_range) as effective_from,")
            appendLine("                upper(effective_range) as effective_to")
            appendLine("            from ${entityDef.schemaAndTableName}")
            appendLine("            where $filterCondition")
            appendLine($$"            $orderByClause")
            appendLine($$"            $limitClause")
            appendLine($$"            $offsetClause")
            appendLine("            \"\"\".trimIndent(),")
        } else {
            appendLine($$"            \"$${EffectiveTimestampRendererHelper.selectStarClause(entityDef)} from $${entityDef.schemaAndTableName} where $$filterCondition $orderByClause $limitClause $offsetClause\",")
        }
        appendLine("            sqlParams,")
        appendLine("            this.entityRowMapper")
        appendLine("        )")
        blankLine()
        appendLine("    }")
        blankLine()
        blankLine()
        appendLine("    private fun orderByClauseFor(pageable: Pageable): String {")
        blankLine()
        appendLine($$"        val properties = pageable.sort.map { \"${it.property} ${it.direction}\" }.joinToString(\", \")")
        appendLine($$"        return \"ORDER BY $properties\"")
        blankLine()
        appendLine("    }")
        blankLine()
        blankLine()
        appendLine("    private fun limitClauseFor(pageable: Pageable): String {")
        blankLine()
        appendLine($$"        return \"LIMIT ${pageable.pageSize}\"")
        blankLine()
        appendLine("    }")
        blankLine()
        blankLine()
        appendLine("    private fun offsetClauseFor(pageable: Pageable): String {")
        blankLine()
        appendLine($$"        return \"OFFSET ${pageable.offset}\"")
        blankLine()
        appendLine("    }")

    }


    private fun `render the findAllAsSequence function`() {

        blankLine()
        blankLine()
        appendLine("    fun findAllAsSequence(): Sequence<${entityDef.entityUqcn}> {")
        blankLine()
        appendLine("        return this.jdbcOps.queryForSequence(")
        if (entityDef.hasEffectiveTimestamps) {
            appendLine("            \"\"\"")
            appendLine("            select")
            appendLine("                *,")
            appendLine("                lower(effective_range) as effective_from,")
            appendLine("                upper(effective_range) as effective_to")
            appendLine("            from ${entityDef.schemaAndTableName}$whereSubtypeRows;")
            appendLine("            \"\"\".trimIndent(),")
        } else {
            appendLine("            \"${EffectiveTimestampRendererHelper.selectStarClause(entityDef)} from ${entityDef.schemaAndTableName}$whereSubtypeRows;\",")
        }
        appendLine("            SqlParams(),")
        appendLine("            this.entityRowMapper,")
        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    private fun `render the findAllRefsAsSequence function`() {

        if (entityDef.hasRefListQueries == false) {
            return
        }

        val entityRefDef = entityDef.entityRefDef
        addImportFor(entityRefDef.refDtoFqcn)
        addImportFor(Fqcns.MAIA_SQL_PARAMS)

        blankLine()
        blankLine()
        appendLine("    fun findAllRefsAsSequence(): Sequence<${entityRefDef.dtoUqcn}> {")
        blankLine()
        appendLine("        return this.jdbcOps.queryForSequence(")
        appendLine("            \"${refSelectClause()} from ${entityDef.schemaAndTableName}$whereSubtypeRows;\",")
        appendLine("            SqlParams(),")
        appendLine("            this.refRowMapper,")
        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    private fun `render the findAllPrimaryKeysAsSequence function`() {

        val primaryKeyColumnsCsv = entityDef.primaryKeyFields.map { it.tableColumnName }.joinToString(", ")

        blankLine()
        blankLine()
        appendLine("    fun findAllPrimaryKeysAsSequence(): Sequence<${entityDef.primaryKeyType}> {")
        blankLine()
        appendLine("        return this.jdbcOps.queryForSequence(")
        appendLine("            \"select $primaryKeyColumnsCsv from ${entityDef.schemaAndTableName}$whereSubtypeRows;\",")
        appendLine("            SqlParams(),")

        if (entityDef.hasSurrogatePrimaryKey) {
            appendLine("            { rsa -> rsa.readUuid(\"id\") }")
        } else {
            appendLine("            this.primaryKeyRowMapper")
        }

        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    private fun `render the deleteByPrimaryKey function`() {

        if (this.entityDef.isNotDeletable) {
            return
        }

        addImportFor(Fqcns.MAIA_ENTITY_NOT_FOUND_EXCEPTION)
        addImportFor(Fqcns.MAIA_ENTITY_CLASS_AND_PK)

        val fieldNamesCsv = this.entityDef.primaryKeyFields.map { it.classFieldName }.joinToString(", ")
        val fieldNamesAndTypesCsv = this.entityDef.primaryKeyFields.joinToString(", ") { "${it.classFieldName}: ${it.fieldType.unqualifiedToString}" }

        blankLine()
        blankLine()

        if (entityDef.hasCompositePrimaryKey) {
            appendLine("    fun deleteByPrimaryKey(primaryKey: ${entityDef.entityPkClassDef.uqcn}): Boolean {")
        } else {
            appendLine("    fun deleteByPrimaryKey($fieldNamesAndTypesCsv): Boolean {")
        }

        blankLine()

        if (entityDef.hasCompositePrimaryKey) {
            appendLine("        val existingEntity = findByPrimaryKeyOrNull(primaryKey) ?: return false")
        } else {
            appendLine("        val existingEntity = findByPrimaryKeyOrNull($fieldNamesCsv) ?: return false")
        }

        blankLine()
        appendLine("        val deletedCount = this.jdbcOps.update(")
        appendLine("            \"delete from ${entityDef.schemaAndTableName} where ${this.entityDef.primaryKeyFields.joinToString(" and ") { "${it.tableColumnName} = :${it.classFieldName}" }}$andSubtypeRows\",")
        appendLine("            SqlParams().apply {")

        if (entityDef.hasCompositePrimaryKey) {

            this.entityDef.primaryKeyFields.forEach {
                renderSqlParamAddValueFor(it, "                ", entityParameterName = "primaryKey", 8, { line -> appendLine(line) })
            }

        } else {

            this.entityDef.primaryKeyFields.forEach {
                renderSqlParamAddValueFor(it, "                ", entityParameterName = null, 8, { line -> appendLine(line) })
            }

        }

        appendLine("            }")
        appendLine("        )")

        if (entityDef.withVersionHistory.value) {

            blankLine()
            appendLine("        if (deletedCount > 0) {")
            blankLine()

            if (entityHierarchy.hasSubclasses()) {

                appendLine("            when (existingEntity) {")

                entityHierarchy.concreteEntityDefs.forEach { concreteEntityDef ->

                    appendLine("                is ${concreteEntityDef.entityUqcn} -> insertHistory(existingEntity, existingEntity.version + 1, ChangeType.DELETE)")

                }

                appendLine("            }")
                blankLine()
                appendLine("            return true")
                blankLine()
                appendLine("        } else {")
                blankLine()
                appendLine("            return false")
                blankLine()
                appendLine("        }")

            } else {

                appendLine("            insertHistory(existingEntity, existingEntity.version + 1, ChangeType.DELETE)")
                appendLine("        }")
                blankLine()
                appendLine("        return deletedCount > 0")

            }

        } else {

            blankLine()
            appendLine("        return deletedCount > 0")

        }

        blankLine()
        appendLine("    }")
        blankLine()
        blankLine()

        if (entityDef.hasCompositePrimaryKey) {
            appendLine("    fun removeByPrimaryKey(primaryKey: ${entityDef.entityPkClassDef.uqcn}): ${entityDef.entityUqcn}? {")
        } else {
            appendLine("    fun removeByPrimaryKey($fieldNamesAndTypesCsv): ${entityDef.entityUqcn}? {")
        }

        blankLine()

        if (entityDef.hasCompositePrimaryKey) {
            appendLine("        val found = findByPrimaryKeyOrNull(primaryKey)")
        } else {
            appendLine("        val found = findByPrimaryKeyOrNull($fieldNamesCsv)")
        }

        blankLine()
        appendLine("        if (found != null) {")

        if (entityDef.hasCompositePrimaryKey) {
            appendLine("            deleteByPrimaryKey(primaryKey)")
        } else {
            appendLine("            deleteByPrimaryKey($fieldNamesCsv)")
        }

        appendLine("        }")
        blankLine()
        appendLine("        return found")
        blankLine()
        appendLine("    }")

    }


    private fun `render the deleteAll function`() {

        if (entityDef.isNotDeletable || entityDef.allowDeleteAll.value == false) {
            return
        }

        blankLine()
        blankLine()
        appendLine("    fun deleteAll() {")
        appendLine("        this.jdbcOps.update(\"delete from ${entityDef.schemaAndTableName}$whereSubtypeRows\")")
        appendLine("    }")

    }


    private fun `render deleteBy for indexes`() {

        this.entityDef.indexDefs.filter { it.isUnique }.forEach { `render function deleteByForIndex`(it) }

    }


    private fun `render function deleteByForIndex`(indexDef: IndexDef) {

        if (this.entityDef.isNotDeletable) {
            return
        }

        if (indexDef.isForIdAndVersion) {
            return
        }

        val classFieldDefs = indexDef.entityFieldDefs.map { it.classFieldDef }
        val functionParameters = buildLookupParameters(indexDef).joinToString(", ") { it }
        val fieldNamesAnded = indexDef.lookupName
        val fieldNamesCsv = classFieldDefs.map { it.classFieldName }.joinToString()

        val typeDiscriminatorClause = uniqueLookupTypeClause()?.let { " and $it" }.orEmpty()

        val whereClause = indexDef.entityFieldDefs.joinToString(" and ") { equalsClause(it, indexDef) } + typeDiscriminatorClause

        append("""
            |
            |
            |    fun deleteBy$fieldNamesAnded($functionParameters): Boolean {
            |
            |        val existingEntity = findOneOrNullBy$fieldNamesAnded($fieldNamesCsv) ?: return false
            |
            |        val deletedCount = this.jdbcOps.update(
            |            "delete from ${entityDef.schemaAndTableName} where $whereClause",
            |            SqlParams().apply {
            |""".trimMargin()
        )

        indexDef.entityFieldDefs.forEach { classFieldDef ->
            renderSqlParamAddValueFor(classFieldDef, "                ", entityParameterName = null, 8, { line -> appendLine(line) })
        }

        append("""
            |            }
            |        )
            |""".trimMargin()
        )

        if (entityDef.withVersionHistory.value) {

            blankLine()
            appendLine("        if (deletedCount > 0) {")
            blankLine()

            if (entityHierarchy.hasSubclasses()) {

                appendLine("            when (existingEntity) {")

                entityHierarchy.concreteEntityDefs.forEach { concreteEntityDef ->

                    appendLine("                is ${concreteEntityDef.entityUqcn} -> insertHistory(existingEntity, existingEntity.version + 1, ChangeType.DELETE)")

                }

                appendLine("            }")
                blankLine()
                appendLine("            return true")
                blankLine()
                appendLine("        } else {")
                blankLine()
                appendLine("            return false")
                blankLine()
                appendLine("        }")

            } else {

                appendLine("            insertHistory(existingEntity, existingEntity.version + 1, ChangeType.DELETE)")
                appendLine("        }")
                blankLine()
                appendLine("        return deletedCount > 0")

            }

        } else {

            blankLine()
            appendLine("        return deletedCount > 0")

        }

        blankLine()
        appendLine("    }")

    }


    private fun `render the existsByPrimaryKey function`() {

        val fieldNamesAndTypesCsv = fieldNamesAndTypesCsv(this.entityDef.primaryKeyClassFields)
        val whereClause = this.entityDef.primaryKeyFields.joinToString(" and ") { "${it.tableColumnName} = :${it.classFieldName}" }

        append(
            """
            |
            |
            |    fun existsByPrimaryKey($fieldNamesAndTypesCsv): Boolean {
            |
            |        val count = jdbcOps.queryForInt(
            |            "select count(*) from ${this.entityDef.schemaAndTableName} where $whereClause$andSubtypeRows",
            |            SqlParams().apply {
            |""".trimMargin()
        )

        this.entityDef.primaryKeyFields.forEach { field ->
            renderSqlParamAddValueFor(field, "                ", entityParameterName = null, 12, { line -> appendLine(line) })
        }

        append("""
            |           }
            |        )
            |       
            |        return count > 0
            |       
            |    }
            |""".trimMargin()
        )

    }


    private fun `render finders for indexes`() {

        this.entityDef.indexDefs.filter { it.isUnique }.forEach { `render function findOneByForFields`(it) }
        this.entityDef.databaseIndexDefs.filter { it.isUnique == false }.forEach { `render function findBy for fields`(it.indexDef.entityFieldDefs) }

        if (this.entityDef.effectiveRangeDef != null) {
            this.entityDef.databaseIndexDefs.filter { it.isUnique == false }.forEach { `render function findEffectiveBy for fields`(it.indexDef.entityFieldDefs) }
        }

    }


    private fun `render function findOneByForFields`(indexDef: IndexDef) {

        val entityFieldDefs = indexDef.entityFieldDefs
        val classFieldDefs = entityFieldDefs.map { it.classFieldDef }
        val methodParameters = buildLookupParameters(indexDef)
        val fieldNamesAnded = indexDef.lookupName
        val fieldNamesCsv = classFieldDefs.map { it.classFieldName }.joinToString()
        val columnClauses = buildColumnClauses(entityFieldDefs)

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
        `render the condition requirement`(indexDef, argumentPrefix = "")
        appendLine("        return jdbcOps.queryForList(")
        appendLine("            \"\"\"")
        appendLine("            ${EffectiveTimestampRendererHelper.selectStarClause(entityDef)} from ${entityDef.schemaAndTableName}")

        appendWhereOrAndClauses(entityFieldDefs, indexDef)

        uniqueLookupTypeClause()?.let { appendLine("            and $it") }

        appendLine("            \"\"\".trimIndent(),")
        appendLine("            SqlParams().apply {")

        entityFieldDefs.forEach { entityFieldDef ->
            renderSqlParamAddValueFor(entityFieldDef, "            ", entityParameterName = null, 8, { line -> appendLine(line) })
        }

        appendLine("            },")
        appendLine("            this.entityRowMapper")
        appendLine("        ).firstOrNull()")
        blankLine()
        appendLine("    }")
        blankLine()
        blankLine()
        appendLine("    @Throws(EntityNotFoundException::class)")

        if (entityFieldDefs.size > 1) {

            appendLine("    fun findOneBy${fieldNamesAnded}(")
            renderStrings(methodParameters, indent = 8)
            newLine()
            appendLine("    ): ${entityDef.entityUqcn} {")

        } else {

            appendLine("    fun findOneBy${fieldNamesAnded}(${methodParameters.first()}): ${entityDef.entityUqcn} {")

        }

        blankLine()
        appendLine("        return findOneOrNullBy${fieldNamesAnded}($fieldNamesCsv)")
        appendLine("            ?: throw EntityNotFoundException(\"No record with column $columnClauses found in table ${entityDef.schemaAndTableName}.\", ${entityDef.metaClassDef.uqcn}.TABLE_NAME)")
        blankLine()
        appendLine("    }")

    }


    private fun buildColumnClauses(entityFieldDefs: List<EntityFieldDef>): List<String> {

        return entityFieldDefs.map { $$"$${it.tableColumnName} = $$${it.classFieldName}" }

    }


    private fun `render function findBy for fields`(entityFieldDefs: List<EntityFieldDef>) {

        val classFieldDefs = entityFieldDefs.map { it.classFieldDef }
        val methodParameters = buildFunctionParameters(classFieldDefs)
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
        appendLine("        return jdbcOps.queryForList(")
        appendLine("            \"\"\"")
        appendLine("            ${EffectiveTimestampRendererHelper.selectStarClause(entityDef)} from ${this.entityDef.schemaAndTableName}")

        appendWhereOrAndClauses(entityFieldDefs)
        `append the subtype rows clause`()

        appendLine("            \"\"\".trimIndent(),")
        appendLine("            SqlParams().apply {")

        entityFieldDefs.forEach { entityFieldDef ->
            renderSqlParamAddValueFor(entityFieldDef, "                ", entityParameterName = null, indentSize = 8, { line -> appendLine(line) })
        }

        appendLine("            },")
        appendLine("            this.entityRowMapper")
        appendLine("        )")
        blankLine()
        appendLine("    }")


    }


    private fun `render function findEffectiveBy for fields`(entityFieldDefs: List<EntityFieldDef>) {

        val classFieldDefs = entityFieldDefs.map { it.classFieldDef }
        val methodParameters = buildFunctionParameters(classFieldDefs)
        val fieldNamesAnded = fieldNamesAnded(classFieldDefs)

        val returnType = if (this.entityDef.hasSingleEffectiveRecord.value) {
            "${this.entityDef.entityUqcn.value}?"
        } else {
            "List<${this.entityDef.entityUqcn}>"
        }

        val queryFunction = if (this.entityDef.hasSingleEffectiveRecord.value) {
            "queryForObjectOrNull"
        } else {
            "queryForList"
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
        appendLine("        return jdbcOps.$queryFunction(")
        appendLine("            \"\"\"")
        if (this.entityDef.hasEffectiveTimestamps) {
            appendLine("            select ")
            appendLine("                *,")
            appendLine("                lower(effective_range) as effective_from,")
            appendLine("                upper(effective_range) as effective_to")
            appendLine("            from ${this.entityDef.schemaAndTableName}")
        } else {
            appendLine("            ${EffectiveTimestampRendererHelper.selectStarClause(entityDef)} from ${this.entityDef.schemaAndTableName}")
        }

        appendWhereOrAndClauses(entityFieldDefs)
        `append the subtype rows clause`()

        if (this.entityDef.hasEffectiveTimestamps) {
            appendLine("            and ${EffectiveTimestampRendererHelper.EFFECTIVE_RANGE_WHERE_CLAUSE}")
        } else {
            appendLine("            and effective_from <= current_timestamp")
            appendLine("            and (effective_to > current_timestamp or effective_to is null)")
        }

        appendLine("            \"\"\".trimIndent(),")
        appendLine("            SqlParams().apply {")

        entityFieldDefs.forEach { entityFieldDef ->
            appendLine("                ${sqlParamAddFunctionName(entityFieldDef.fieldType)}(\"${entityFieldDef.classFieldName}\", ${entityFieldDef.classFieldName})")
        }

        appendLine("            },")
        appendLine("            this.entityRowMapper")
        appendLine("        )")
        blankLine()
        appendLine("    }")


    }


    private fun `render the existsBy functions`() {

        val uniqueIndexes = this.entityDef.indexDefs.filter { it.isUnique }.map { ExistsBy(it.lookupName, it.entityFieldDefs, it) }
        val foreignKeys = this.entityDef.allForeignKeyEntityFieldDefs.map {
            ExistsBy(fieldNamesAnded(listOf(it.classFieldDef)), listOf(it), indexDef = null)
        }

        (uniqueIndexes + foreignKeys)
            .distinctBy { it.lookupName }
            .forEach { `render function existsByForFields`(it.lookupName, it.entityFieldDefs, it.indexDef) }

        this.entityDef.validatorUniqueIndexDefs.forEach { `render function existsByExcludingPrimaryKey`(it) }

    }


    /** An existsBy function to render. [indexDef] is null for that of a foreign key. */
    private data class ExistsBy(val lookupName: String, val entityFieldDefs: List<EntityFieldDef>, val indexDef: IndexDef?)


    /**
     * Like existsBy, but ignores the row with the given primary key, so an Entity never collides with itself.
     * A composite primary key is excluded as a whole.
     */
    private fun `render function existsByExcludingPrimaryKey`(databaseIndexDef: DatabaseIndexDef) {

        val indexDef = databaseIndexDef.indexDef
        val entityFieldDefs = indexDef.entityFieldDefs
        val parameters = buildLookupParameters(indexDef) + buildFunctionParameters(this.entityDef.primaryKeyClassFields)
        val primaryKeyColumns = this.entityDef.primaryKeyFields.joinToString(" and ") { "${it.tableColumnName} = :${it.classFieldName}" }

        blankLine()
        blankLine()
        appendLine("    fun ${databaseIndexDef.existsExcludingPrimaryKeyFunctionName}(")
        renderStrings(parameters, indent = 8)
        newLine()
        appendLine("    ): Boolean {")
        blankLine()
        `render no clash outside the condition`(indexDef)
        appendLine("        val count = jdbcOps.queryForInt(")
        appendLine("            \"\"\"")
        appendLine("            select count(*)")
        appendLine("            from ${this.entityDef.schemaAndTableName}")

        appendWhereOrAndClauses(entityFieldDefs, indexDef)
        uniqueLookupTypeClause()?.let { appendLine("            and $it") }

        appendLine("            and not ($primaryKeyColumns)")
        appendLine("            \"\"\".trimIndent(),")
        appendLine("            SqlParams().apply {")

        (entityFieldDefs + this.entityDef.primaryKeyFields).forEach { entityFieldDef ->
            renderSqlParamAddValueFor(entityFieldDef, "                ", entityParameterName = null, 8, { line -> appendLine(line) })
        }

        appendLine("            }")
        appendLine("        )")
        blankLine()
        appendLine("        return count > 0")
        blankLine()
        appendLine("    }")

    }


    private fun `render function existsByForFields`(lookupName: String, entityFieldDefs: List<EntityFieldDef>, indexDef: IndexDef?) {

        val methodParameters = indexDef?.let { buildLookupParameters(it) } ?: buildFunctionParameters(entityFieldDefs.map { it.classFieldDef })

        blankLine()
        blankLine()

        if (entityFieldDefs.size > 1) {

            appendLine("    fun existsBy${lookupName}(")
            renderStrings(methodParameters, indent = 8)
            newLine()
            appendLine("    ): Boolean {")

        } else {

            appendLine("    fun existsBy$lookupName(${methodParameters.first()}): Boolean {")

        }

        blankLine()
        `render no clash outside the condition`(indexDef)
        appendLine("        val count = jdbcOps.queryForInt(")
        appendLine("            \"\"\"")
        appendLine("            select count(*)")
        appendLine("            from ${this.entityDef.schemaAndTableName}")

        appendWhereOrAndClauses(entityFieldDefs, indexDef)
        val typeClause = if (indexDef == null) subtypeRowsCondition else uniqueLookupTypeClause()
        typeClause?.let { appendLine("            and $it") }

        appendLine("            \"\"\".trimIndent(),")
        appendLine("            SqlParams().apply {")

        entityFieldDefs.forEach { entityFieldDef ->
            renderSqlParamAddValueFor(entityFieldDef, "                ", entityParameterName = null, 8, { line -> appendLine(line) })
        }

        appendLine("            }")
        appendLine("        )")
        blankLine()
        appendLine("        return count > 0")
        blankLine()
        appendLine("    }")

    }


    private fun appendWhereOrAndClauses(entityFieldDefs: List<EntityFieldDef>, indexDef: IndexDef? = null) {

        entityFieldDefs.forEachIndexed { index, entityFieldDef ->
            val whereOrAnd = if (index == 0) "where" else "and"
            appendLine("            $whereOrAnd ${equalsClause(entityFieldDef, indexDef)}")
        }

    }


    /**
     * Compares a column with its parameter as the Database Index does: a lowercased field ignores case on both sides, and a
     * null matches a null if the Database Index treats nulls as equal.
     */
    private fun equalsClause(entityFieldDef: EntityFieldDef, indexDef: IndexDef?): String {

        val parameter = ":${entityFieldDef.classFieldName}"

        return "${indexedExpression(entityFieldDef, indexDef)} ${equalsOperator(entityFieldDef, indexDef)} ${asIndexed(parameter, entityFieldDef, indexDef)}"

    }


    private fun equalsOperator(entityFieldDef: EntityFieldDef, indexDef: IndexDef?): String =
        if (indexDef?.matchesNull(entityFieldDef) == true) "is not distinct from" else "="


    /** Fails a lookup told of a value outside the Database Index condition, where rows may share values. */
    private fun `render the condition requirement`(indexDef: IndexDef?, argumentPrefix: String) {

        val conditionDef = indexDef?.conditionDef ?: return
        val argument = "$argumentPrefix${conditionDef.entityFieldDef.classFieldName}"
        val values = conditionDef.enumValueNames.joinToString(", ")

        appendLine("        require(${conditionTest(conditionDef, argument)}) {")
        appendLine("            \"${conditionDef.entityFieldDef.classFieldName} must be one of $values, as Database Index ${indexDef.indexName} covers no other rows. It was ${'$'}{$argument}.\"")
        appendLine("        }")
        blankLine()

    }


    private fun `render no clash outside the condition`(indexDef: IndexDef?) {

        val conditionDef = indexDef?.conditionDef ?: return

        appendLine("        if (!(${conditionTest(conditionDef, conditionDef.entityFieldDef.classFieldName.value)})) {")
        appendLine("            return false")
        appendLine("        }")
        blankLine()

    }


    private fun conditionTest(conditionDef: IndexConditionDef, argument: String): String {

        val fieldType = conditionDef.entityFieldDef.classFieldDef.fieldType
        addImportFor(fieldType)
        val constants = conditionDef.enumValueNames.joinToString(", ") { "${conditionDef.entityFieldDef.classFieldDef.fqcn.uqcn}.$it" }

        return "$argument in setOf($constants)"

    }


    /**
     * A unique Database Index in a hierarchy also covers the type discriminator, so each type may hold the same value. Its
     * lookups match the exact type, as rows of a descendant could otherwise match too. An abstract subtype has no type of its
     * own, so its lookups match the rows of its descendants.
     */
    private fun uniqueLookupTypeClause(): String? =
        entityDef.typeDiscriminatorOrNull?.let { "type_discriminator = '$it'" } ?: subtypeRowsCondition


    private fun `append the subtype rows clause`() {

        subtypeRowsCondition?.let { appendLine("            and $it") }

    }


    /**
     * A subclass's Database Indexes also cover the type discriminator, so their upserts must conflict on it too.
     * The primary key ([indexDef] is null) does not cover it.
     */
    private fun discriminatorConflictColumns(indexDef: IndexDef?): List<String> =
        if (indexDef != null && isInHierarchy()) listOf("type_discriminator") else emptyList()


    private fun isInHierarchy(): Boolean = entityHierarchy.hasSubclasses() || !entityDef.isRootEntity


    /** A primary key is unique across the hierarchy, so the row clashed with may belong to another subclass. */
    private fun mayClashWithAnotherSubclass(indexDef: IndexDef?): Boolean =
        indexDef == null && isInHierarchy()


    /** No row comes back when the clash is with another subclass's row, which the upsert leaves alone. */
    private fun `render the move to the upserted row`(mayClashWithSubclass: Boolean) {

        if (mayClashWithSubclass) {
            addImportFor(Fqcns.SPRING_DUPLICATE_KEY_EXCEPTION)
            appendLine("                if (!rs.next()) {")
            appendLine("                    throw DuplicateKeyException(\"The primary key is already used by another subclass than ${entityDef.entityUqcn}\")")
            appendLine("                }")
        } else {
            appendLine("                rs.next()")
        }

    }


    /** The column, or the expression over it, that the Database Index covers. */
    private fun indexedExpression(entityFieldDef: EntityFieldDef, indexDef: IndexDef?): String =
        asIndexed(entityFieldDef.tableColumnName.value, entityFieldDef, indexDef)


    /** Applies to [sql] what the Database Index applies to the field's column. */
    private fun asIndexed(sql: String, entityFieldDef: EntityFieldDef, indexDef: IndexDef?): String =
        if (indexDef?.isLowercased(entityFieldDef) == true) "lower($sql)" else sql


    /** Postgres picks a partial Database Index to conflict on only if its condition is given too. */
    private fun conflictTarget(columnsAndExpressions: List<String>, indexDef: IndexDef?): String {

        val condition = indexDef?.let { IndexConditionSql.of(it) }?.let { " where $it" }.orEmpty()

        return "(${columnsAndExpressions.joinToString(", ")})$condition"

    }


    private fun `render upserts for indexes`() {

        if (this.entityDef.isHistoryEntity || isAbstractWithSubclasses()) {
            return
        }

        this.entityDef.indexDefs
            .filter { it.isUnique }
            .forEach { this.renderUpsertForUniqueFields(it.entityFieldDefs, it) }

    }


    private fun `render upsert for primary key`() {

        if (this.entityDef.hasSurrogatePrimaryKey == false && this.entityDef.isHistoryEntity == false && !isAbstractWithSubclasses()) {

            renderUpsertForUniqueFields(this.entityDef.primaryKeyFields)

        }

    }


    /** An upsert writes this Entity's columns and type discriminator only, so it would store a subclass as this Entity. */
    private fun `render the subclass rejection`() {

        val subclassDefs = entityHierarchy.concreteEntityDefs.filter { it.entityUqcn != entityDef.entityUqcn }

        if (subclassDefs.isEmpty()) return

        subclassDefs.forEach { addImportFor(it.entityClassDef.fqcn) }
        val isNoSubclass = subclassDefs.joinToString(" && ") { "upsertEntity !is ${it.entityUqcn}" }

        appendLine("        require($isNoSubclass) {")
        appendLine("            \"A subclass of ${entityDef.entityUqcn} can only be upserted by its own DAO\"")
        appendLine("        }")
        blankLine()

    }


    /**
     * Such a DAO has no upsert: it could write only its own columns and no type discriminator, so only the DAOs of
     * the concrete subclasses can upsert.
     */
    private fun isAbstractWithSubclasses(): Boolean =
        entityHierarchy.hasSubclasses() && entityDef.typeDiscriminatorOrNull == null


    /** [indexDef] is null when the unique fields are those of the primary key. */
    private fun renderUpsertForUniqueFields(entityFieldDefs: List<EntityFieldDef>, indexDef: IndexDef? = null) {

        if (this.entityDef.isModifiable) {
            `render upsert by unique fields if entity is modifiable`(entityFieldDefs, indexDef)
        } else {
            `render upsert by unique fields if entity is unmodifiable`(entityFieldDefs, indexDef)
        }

    }


    private fun `render upsert by unique fields if entity is modifiable`(entityFieldDefs: List<EntityFieldDef>, indexDef: IndexDef?) {

        addImportFor(Fqcns.JDBC_PREPARED_STATEMENT)
        addImportFor(Fqcns.MAIA_RESULT_SET_ADAPTER)

        val uniqueFieldColumnNames = entityFieldDefs.map { indexedExpression(it, indexDef) } + discriminatorConflictColumns(indexDef)
        val uniqueFieldNamesAnded = indexDef?.lookupName ?: fieldNamesAnded(entityFieldDefs.map { it.classFieldDef })

        blankLine()
        blankLine()
        appendLine("    fun upsertBy${uniqueFieldNamesAnded}(upsertEntity: ${this.entityDef.entityUqcn}): ${entityDef.entityUqcn} {")
        blankLine()
        `render the condition requirement`(indexDef, argumentPrefix = "upsertEntity.")
        `render the subclass rejection`()
        // History records which happened, which only the database knows: a new row has no updating transaction (xmax).
        val recordsHistory = entityDef.withVersionHistory.value
        val result = if (recordsHistory) "(persistedEntity, isInserted)" else "persistedEntity"

        appendLine("        val $result = jdbcOps.execute(")
        appendLine("            \"\"\"")
        appendLine("            insert into ${entityDef.schemaAndTableName} (")

        if (entityDef.typeDiscriminatorOrNull != null) {
            appendLine("                type_discriminator,")
        }

        val fieldCollectionNames = entityDef.allEntityFieldsSorted.map { entityFieldDef -> entityFieldDef.tableColumnName.value }
        renderStrings(fieldCollectionNames, indent = 16)
        newLine()

        appendLine("            ) values (")

        if (entityDef.typeDiscriminatorOrNull != null) {

            if (entityHierarchy.hasSubclasses()) {
                appendLine("                :typeDiscriminator,")
            } else {
                appendLine("                '${entityDef.typeDiscriminator}',")
            }

        }

        val fieldNames = entityDef.allEntityFieldsSorted.map { entityFieldDef -> ":" + entityFieldDef.classFieldName.value }
        renderStrings(fieldNames, indent = 16)
        newLine()

        appendLine("            )")
        appendLine("            on conflict ${conflictTarget(uniqueFieldColumnNames, indexDef)}")
        appendLine("            do update set")

        val modifiableFields = entityDef.allModifiableFieldDef.sorted().map { "${it.tableColumnName} = :${it.classFieldName}" }

        renderStrings(modifiableFields, indent = 16)

        if (entityDef.versioned.value) {
            append(",")
            newLine()
            appendLine("                version = ${entityDef.schemaAndTableName}.version + 1")
        } else {
            newLine()
        }

        val mayClashWithSubclass = mayClashWithAnotherSubclass(indexDef)

        if (mayClashWithSubclass) {
            appendLine("            where ${entityDef.schemaAndTableName}.type_discriminator = '${entityDef.typeDiscriminator}'")
        }

        appendLine(if (recordsHistory) "            returning *, (xmax = 0) as is_inserted;" else "            returning *;")
        appendLine("            \"\"\".trimIndent(),")
        appendLine("            SqlParams().apply {")

        val indentSize = 16

        if (entityDef.typeDiscriminatorOrNull != null && entityHierarchy.hasSubclasses()) {
            addImportFor(entityDef.metaClassDef.fqcn)
            appendLine("                addValue(\"typeDiscriminator\", \"${entityDef.typeDiscriminator}\")")
        }

        `render SqlParams addValue lines for`("upsertEntity", entityDef, indentSize)

        appendLine("            },")
        appendLine("            { ps: PreparedStatement ->")
        appendLine("                val rs = ps.executeQuery()")
        `render the move to the upserted row`(mayClashWithSubclass)
        if (recordsHistory) {
            appendLine("                val rsa = ResultSetAdapter(rs)")
            appendLine("                entityRowMapper.mapRow(rsa) to rsa.readBoolean(\"is_inserted\")")
        } else {
            appendLine("                entityRowMapper.mapRow(ResultSetAdapter(rs))")
        }
        appendLine("            }")

        appendLine(if (recordsHistory) "        )!!" else "        )")

        if (recordsHistory) {
            blankLine()

            appendLine("        val changeType = if (isInserted) ChangeType.CREATE else ChangeType.UPDATE")

            if (entityHierarchy.hasSubclasses()) {

                blankLine()
                appendLine("        when (persistedEntity) {")

                entityHierarchy.concreteEntityDefs.forEach { concreteEntityDef ->

                    appendLine("            is ${concreteEntityDef.entityUqcn} -> insertHistory(persistedEntity, persistedEntity.version, changeType)")

                }

                appendLine("        }")

            } else {

                appendLine("        insertHistory(persistedEntity, persistedEntity.version, changeType)")

            }

        }

        blankLine()
        appendLine("        return persistedEntity!!")
        blankLine()
        appendLine("    }")

    }


    private fun `render upsert by unique fields if entity is unmodifiable`(entityFieldDefs: List<EntityFieldDef>, indexDef: IndexDef?) {

        addImportFor(Fqcns.JDBC_PREPARED_STATEMENT)
        addImportFor(Fqcns.MAIA_RESULT_SET_ADAPTER)
        addImportFor(Fqcns.MAIA_JDBC_ROW_MAPPER)

        val uniqueFieldColumnNames = entityFieldDefs.map { indexedExpression(it, indexDef) } + discriminatorConflictColumns(indexDef)
        val uniqueFieldNamesAnded = indexDef?.lookupName ?: fieldNamesAnded(entityFieldDefs.map { it.classFieldDef })

        val primaryKeyColumnNames = entityDef.primaryKeyFields.map { it.tableColumnName.value }
        val keyColumns = primaryKeyColumnNames.joinToString(", ")

        blankLine()
        blankLine()
        appendLine("    fun upsertBy${uniqueFieldNamesAnded}(upsertEntity: ${this.entityDef.entityUqcn}): ${entityDef.primaryKeyType} {")
        blankLine()
        `render the condition requirement`(indexDef, argumentPrefix = "upsertEntity.")
        `render the subclass rejection`()
        appendLine("        return jdbcOps.execute(")
        appendLine("            \"\"\"")
        appendLine("            with input_rows(")

        val discriminatorColumns = listOfNotNull(entityDef.typeDiscriminatorOrNull?.let { "type_discriminator" })
        val discriminatorValues = listOfNotNull(entityDef.typeDiscriminatorOrNull?.let { "'$it'" })

        val fieldCollectionNames = discriminatorColumns + entityDef.allEntityFieldsSorted.map { entityFieldDef -> entityFieldDef.tableColumnName.value }
        renderStrings(fieldCollectionNames, indent = 16)
        newLine()

        appendLine("            ) as (")
        appendLine("                values (")

        val fieldNames = entityDef.allEntityFieldsSorted.map { entityFieldDef -> "cast(:" + entityFieldDef.classFieldName.value + " as ${FieldTypeRendererHelper.determineSqlDataType(entityFieldDef.fieldType)})" }
        renderStrings(discriminatorValues + fieldNames, indent = 20)
        newLine()

        appendLine("                )")
        appendLine("            )")
        appendLine("            , ins as (")
        appendLine("                insert into ${entityDef.schemaAndTableName} (")

        renderStrings(fieldCollectionNames, indent = 20)
        newLine()

        appendLine("                )")
        appendLine("                select * from input_rows")
        appendLine("                on conflict ${conflictTarget(uniqueFieldColumnNames, indexDef)} do nothing")
        appendLine("                returning $keyColumns")
        appendLine("            )")
        appendLine("            select 'i' as source, $keyColumns")
        appendLine("            from ins")
        appendLine("            union all")
        appendLine("            select 's' as source, ${primaryKeyColumnNames.joinToString(", ") { "c.$it" }}")
        appendLine("            from input_rows")
        if (indexDef != null && (indexDef.hasLowercasedFields || indexDef.nullsEqual)) {

            // "using" takes plain column names only and never matches nulls, so these are compared in an "on".
            val joinClauses = entityFieldDefs.map { field ->
                val column = field.tableColumnName.value
                "${asIndexed("c.$column", field, indexDef)} ${equalsOperator(field, indexDef)} ${asIndexed("input_rows.$column", field, indexDef)}"
            } + discriminatorConflictColumns(indexDef).map { "c.$it = input_rows.$it" }

            appendLine("            join ${entityDef.schemaAndTableName} c on ${joinClauses.joinToString(" and ")};")

        } else {

            // The key's conflict target leaves out the discriminator, which the join needs so as to find only this Entity's row.
            val joinColumns = uniqueFieldColumnNames + listOfNotNull("type_discriminator".takeIf { mayClashWithAnotherSubclass(indexDef) })

            appendLine("            join ${entityDef.schemaAndTableName} c using (${joinColumns.joinToString(", ")});")

        }
        appendLine("            \"\"\".trimIndent(),")
        appendLine("            SqlParams().apply {")

        val indentSize = 12

        `render SqlParams addValue lines for`("upsertEntity", entityDef, indentSize)

        appendLine("            },")
        appendLine("            { ps: PreparedStatement ->")
        appendLine("                val rs = ps.executeQuery()")
        `render the move to the upserted row`(mayClashWithAnotherSubclass(indexDef))
        appendLine("                primaryKeyRowMapper.mapRow(ResultSetAdapter(rs))")
        appendLine("            }")
        appendLine("        )!!")
        blankLine()
        appendLine("    }")

    }


    private fun `render the fetchForEdit function`() {

        if (this.entityDef.isConcrete == false || this.entityDef.crudDef.crudOperationDefs.updateOperationDef == null) {
            return
        }

        val selectColumns = entityDef.allEntityFieldsSorted.flatMap { entityFieldDef ->

            val foreignKeyFieldDef = entityFieldDef.foreignKeyFieldDef

//            if (
//                foreignKeyFieldDef == null
//                || (entityFieldDef.classFieldDef.isModifiableBySystem == false && entityFieldDef.classFieldDef.isEditableByUser.value == false)
//            ) {

            if (foreignKeyFieldDef == null) {

                listOf("${entityDef.schemaAndTableName}.${entityFieldDef.tableColumnName} as ${entityFieldDef.classFieldName}")

            } else {

                val foreignKeyEntity = foreignKeyFieldDef.foreignEntityDef

                val tableOrAlias = if (needsJoinAlias(foreignKeyFieldDef)) {
                    joinAliasFor(foreignKeyFieldDef)
                } else {
                    foreignKeyEntity.schemaAndTableName
                }

                val entityRefDef = foreignKeyEntityRefDef(foreignKeyEntity, entityFieldDef)

                listOfNotNull(
                    "$tableOrAlias.id as ${foreignKeyFieldDef.foreignKeyFieldName}Id",
                    "$tableOrAlias.${entityRefDef.displayNameEntityFieldDef.tableColumnName} as ${foreignKeyFieldDef.foreignKeyFieldName}Name",
                    entityRefDef.shortcodeEntityFieldDef?.let { "$tableOrAlias.${it.tableColumnName} as ${foreignKeyFieldDef.foreignKeyFieldName}Shortcode" }
                )

            }

        }

        val joinClauses = entityDef.allForeignKeyEntityFieldDefs.map { entityFieldDef ->

            val foreignKeyFieldDef = entityFieldDef.foreignKeyFieldDef!!
            val foreignEntityDef = foreignKeyFieldDef.foreignEntityDef

            // A record without the optional target must still be found.
            val join = if (entityFieldDef.nullable) "left join" else "join"

            if (needsJoinAlias(foreignKeyFieldDef)) {

                val alias = joinAliasFor(foreignKeyFieldDef)

                """$join ${foreignEntityDef.schemaAndTableName} $alias
                on $alias.id = ${entityDef.schemaAndTableName}.${entityFieldDef.tableColumnName}
                """.trimIndent()

            } else {

                """$join ${foreignEntityDef.schemaAndTableName}
                on ${foreignEntityDef.schemaAndTableName}.id = ${entityDef.schemaAndTableName}.${entityFieldDef.tableColumnName}
                """.trimIndent()

            }

        }

        addImportFor(entityDef.fetchForEditDtoFqcn)

        blankLine()
        blankLine()
        appendLine("    fun fetchForEdit($primaryKeyNameAndType): ${entityDef.fetchForEditDtoFqcn.uqcn} {")
        blankLine()
        appendLine("        return this.jdbcOps.queryForList(")
        appendLine("            \"\"\"")
        appendLine("            select")
        renderStrings(selectColumns, indent = 16)
        newLine()
        appendLine("            from ${entityDef.schemaAndTableName}")
        joinClauses.forEach { appendLine("            $it") }

        val primaryKeyClauses = entityDef.primaryKeyFields.joinToString(" and ") { entityFieldDef ->
            "${entityDef.schemaAndTableName}.${entityFieldDef.tableColumnName} = :${entityFieldDef.classFieldName}"
        }

        appendLine("            where $primaryKeyClauses")
        entityHierarchy.subtypeRowsCondition("${entityDef.schemaAndTableName}.type_discriminator")?.let { appendLine("            and $it") }
        appendLine("            \"\"\",")
        appendLine("            SqlParams().apply {")

        if (entityDef.hasCompositePrimaryKey) {
            entityDef.primaryKeyFields.forEach { entityFieldDef ->
                renderSqlParamAddValueFor(entityFieldDef, "                ", entityParameterName = "primaryKey", 12, { line -> appendLine(line) })
            }
        } else {
            entityDef.primaryKeyFields.forEach { entityFieldDef ->
                renderSqlParamAddValueFor(entityFieldDef, "                ", entityParameterName = null, 12, { line -> appendLine(line) })
            }
        }

        appendLine("            },")
        appendLine("            this.fetchForEditDtoRowMapper")
        appendLine("        ).firstOrNull()")

        if (entityDef.hasCompositePrimaryKey) {
            val mapOfPkFieldsFromPk = "mapOf(${entityDef.primaryKeyClassFields.joinToString(", ") { "\"${it.classFieldName}\" to primaryKey.${it.classFieldName}" }})"
            appendLine("            ?: throw EntityNotFoundException(EntityClassAndPk(${entityDef.entityUqcn}::class.java, $mapOfPkFieldsFromPk), ${entityDef.metaClassDef.uqcn}.TABLE_NAME)")
        } else {
            appendLine("            ?: throw EntityNotFoundException(EntityClassAndPk(${entityDef.entityUqcn}::class.java, $mapOfPrimaryKeyFields), ${entityDef.metaClassDef.uqcn}.TABLE_NAME)")
        }

        blankLine()
        appendLine("    }")

    }


    /** A link to the same table, by a Self-reference or to a subtype of the same hierarchy, always needs an alias. */
    private fun needsJoinAlias(foreignKeyFieldDef: ForeignKeyFieldDef): Boolean {

        return foreignKeyFieldDef.foreignEntityDef.schemaAndTableName == entityDef.schemaAndTableName
                || (foreignKeyTableCount[foreignKeyFieldDef.foreignEntityDef.schemaAndTableName] ?: 0) > 1

    }


    private fun joinAliasFor(foreignKeyFieldDef: ForeignKeyFieldDef): String {

        return "${foreignKeyFieldDef.foreignKeyFieldName.toSnakeCase()}_${foreignKeyFieldDef.foreignEntityDef.tableName}"

    }


    private fun foreignKeyEntityRefDef(
        foreignKeyEntity: EntityDef,
        entityFieldDef: EntityFieldDef
    ): EntityRefDef {

        try {
            return foreignKeyEntity.entityRefDef
        } catch (e: IllegalArgumentException) {
            throw IllegalStateException("Foreign key field $entityFieldDef references an Entity that does not have an entityRefDef", e)
        }

    }


    private fun `render the setFields function`() {

        if (this.entityDef.hasNoModifiableFields()) {
            return
        }

        addImportFor(Fqcns.MAIA_FIELD_UPDATE)

        blankLine()
        blankLine()
        appendLine("    fun setFields(updaters: List<${entityDef.entityUpdaterClassDef.uqcn}>) {")
        blankLine()
        appendLine("        updaters.forEach { setFields(it) }")
        blankLine()
        appendLine("    }")
        blankLine()
        blankLine()
        appendLine("    fun setFields(updater: ${entityDef.entityUpdaterClassDef.uqcn}): Int {")
        blankLine()
        appendLine("        val sql = StringBuilder()")
        appendLine("        val sqlParams = SqlParams()")
        blankLine()
        appendLine("        sql.append(\"update ${entityDef.schemaAndTableName} set \")")
        blankLine()
        if (entityDef.hasEffectiveTimestamps) {

            addImportFor<Instant>()

            appendLine("        val effectiveFromUpdate = updater.fields.find { it.classFieldName == \"effectiveFrom\" }")
            appendLine("        val effectiveToUpdate = updater.fields.find { it.classFieldName == \"effectiveTo\" }")
            blankLine()
            appendLine("        val fieldClauses = updater.fields")
            appendLine("            .filterNot { it.classFieldName == \"effectiveFrom\" || it.classFieldName == \"effectiveTo\" }")

            if (entityDef.versioned.value) {
                appendLine("            .plus(FieldUpdate(\"version_incremented\", \"version\", updater.version + 1))")
            }

            appendLine("            .map { field ->")
            blankLine()
            appendLine("                addField(field, sqlParams)")
            appendLine($$"                \"${field.dbColumnName} = :${field.classFieldName}\"")
            blankLine()
            appendLine("            }")
            appendLine("            .plus(")
            appendLine("                when {")
            appendLine("                    effectiveFromUpdate != null && effectiveToUpdate != null -> {")
            appendLine("                        sqlParams.addValue(\"effectiveFrom\", effectiveFromUpdate.value as Instant?)")
            appendLine("                        sqlParams.addValue(\"effectiveTo\", effectiveToUpdate.value as Instant?)")
            appendLine("                        listOf(\"effective_range = tstzrange(:effectiveFrom, :effectiveTo)\")")
            appendLine("                    }")
            appendLine("                    effectiveFromUpdate != null -> {")
            appendLine("                        sqlParams.addValue(\"effectiveFrom\", effectiveFromUpdate.value as Instant?)")
            appendLine("                        listOf(\"effective_range = tstzrange(:effectiveFrom, upper(effective_range))\")")
            appendLine("                    }")
            appendLine("                    effectiveToUpdate != null -> {")
            appendLine("                        sqlParams.addValue(\"effectiveTo\", effectiveToUpdate.value as Instant?)")
            appendLine("                        listOf(\"effective_range = tstzrange(lower(effective_range), :effectiveTo)\")")
            appendLine("                    }")
            appendLine("                    else -> emptyList()")
            appendLine("                }")
            appendLine("            )")
            appendLine("            .joinToString(\", \")")

        } else {

            appendLine("        val fieldClauses = updater.fields")

            if (entityDef.versioned.value) {
                appendLine("            .plus(FieldUpdate(\"version_incremented\", \"version\", updater.version + 1))")
            }

            appendLine("            .map { field ->")
            blankLine()
            appendLine("                addField(field, sqlParams)")
            appendLine($$"                \"${field.dbColumnName} = :${field.classFieldName}\"")
            blankLine()
            appendLine("            }.joinToString(\", \")")

        }
        blankLine()
        appendLine("        sql.append(fieldClauses)")
        appendLine("        sql.append(\" where ${this.entityDef.primaryKeyFields.joinToString(" and ") { "${it.tableColumnName} = :${it.classFieldName}" }}$andSubtypeRows\")")

        if (entityDef.versioned.value) {
            appendLine("        sql.append(\" and version = :version\")")
        }

        blankLine()

        if (entityDef.hasCompositePrimaryKey) {

            entityDef.primaryKeyFields.forEach {
                append("        sqlParams.")
                renderSqlParamAddValueFor(it, "", entityParameterName = "updater.primaryKey", 0, { line -> appendLine(line) })
            }

        } else {

            entityDef.primaryKeyFields.forEach {
                append("        sqlParams.")
                renderSqlParamAddValueFor(it, "", entityParameterName = "updater", 0, { line -> appendLine(line) })
            }

        }

        if (entityDef.versioned.value) {
            append("""
                |
                |        sqlParams.addValue("version", updater.version)
                |        sqlParams.addValue("version_incremented", updater.version + 1)
                |""".trimMargin())
        }

        blankLine()

        if (entityDef.withVersionHistory.value) {

            addImportFor(Fqcns.MAIA_JDBC_OPTIMISTIC_LOCKING_EXCEPTION)

            val primaryKeyName = "primaryKeyMap"

            appendLine("        val updateCount = this.jdbcOps.update(sql.toString(), sqlParams)")
            blankLine()
            appendLine("        if (updateCount == 0) {")
            blankLine()
            appendLine("            throw OptimisticLockingException(${entityDef.metaClassDef.uqcn}.TABLE_NAME, updater.$primaryKeyName, updater.version)")
            blankLine()
            appendLine("        } else {")
            blankLine()

            val updaterPrimaryKeyFieldsCsv = this.entityDef.primaryKeyClassFields.joinToString(", ") { "updater.${it.classFieldName}" }

            if (entityDef.hasCompositePrimaryKey) {
                appendLine("            val updatedEntity = findByPrimaryKey(updater.primaryKey)")
            } else {
                appendLine("            val updatedEntity = findByPrimaryKey($updaterPrimaryKeyFieldsCsv)")
            }

            if (entityHierarchy.hasSubclasses()) {

                blankLine()
                appendLine("            when (updatedEntity) {")

                entityHierarchy.concreteEntityDefs.forEach { concreteEntityDef ->

                    appendLine("                is ${concreteEntityDef.entityUqcn} -> insertHistory(updatedEntity, ChangeType.UPDATE)")

                }

                appendLine("            }")

            } else {

                appendLine("            insertHistory(updatedEntity, ChangeType.UPDATE)")

            }

            blankLine()
            appendLine("        }")
            blankLine()
            appendLine("        return updateCount")

        } else if (entityDef.versioned.value) {

            addImportFor(Fqcns.MAIA_JDBC_OPTIMISTIC_LOCKING_EXCEPTION)

            val primaryKeyName = "primaryKeyMap"

            appendLine("        val updateCount = this.jdbcOps.update(sql.toString(), sqlParams)")
            blankLine()
            appendLine("        if (updateCount == 0) {")
            blankLine()
            appendLine("            throw OptimisticLockingException(${entityDef.metaClassDef.uqcn}.TABLE_NAME, updater.$primaryKeyName, updater.version)")
            blankLine()
            appendLine("        }")
            blankLine()
            appendLine("        return updateCount")

        } else {

            appendLine("        return this.jdbcOps.update(sql.toString(), sqlParams)")

        }

        blankLine()
        appendLine("    }")
        blankLine()
        blankLine()
        appendLine("    private fun addField(field: FieldUpdate, sqlParams: SqlParams) {")
        blankLine()
        appendLine("        when (field.classFieldName) {")

        this.entityDef.allEntityFieldsSorted
            .filter { it.classFieldDef.isModifiableBySystem || it.classFieldDef.isEditableByUser.value }
            .filterNot {
                entityDef.hasEffectiveTimestamps
                        && (it.classFieldName == ClassFieldName.effectiveFrom || it.classFieldName == ClassFieldName.effectiveTo)
            }
            .forEach { entityFieldDef ->

                val classFieldDef = entityFieldDef.classFieldDef
                val fieldType = classFieldDef.fieldType

                addImportFor(fieldType)

                val classFieldName = entityFieldDef.classFieldName
                val sqlParamsAddFunc = sqlParamAddFunctionName(fieldType)
                val sqlParamsMapperFunc = sqlParamMapperFunction(fieldType)
                val fieldValueAsClause = fieldValueAsClauseFor(classFieldDef)

                appendLine("            \"${classFieldName}\" -> sqlParams.$sqlParamsAddFunc(\"$classFieldName\", $fieldValueAsClause)$sqlParamsMapperFunc")

            }

        appendLine("        }")
        blankLine()
        appendLine("    }")

    }


    private fun `render the bulkSetFields function`() {

        if (entityDef.hasNoModifiableFields()) {
            return
        }

        val needsOutcomeTracking = entityDef.versioned.value || entityDef.withVersionHistory.value
        val pkField = if (entityDef.hasCompositePrimaryKey) null else entityDef.primaryKeyFields.single()

        addImportFor(Fqcns.MAIA_FIELD_UPDATE)

        blankLine()
        blankLine()
        appendLine("    fun bulkSetFields(updaters: List<${entityDef.entityUpdaterClassDef.uqcn}>) {")
        blankLine()
        appendLine("        val groups = updaters.groupBy { updater -> updater.fields.map { it.classFieldName }.toSet() }")

        if (entityDef.versioned.value) {
            addImportFor(Fqcns.MAIA_JDBC_BULK_OPTIMISTIC_LOCKING_EXCEPTION)
            appendLine("        val failedUpdaters = mutableListOf<${entityDef.entityUpdaterClassDef.uqcn}>()")
        }

        if (entityDef.withVersionHistory.value) {

            if (entityDef.hasCompositePrimaryKey) {

                appendLine("        val updatedPrimaryKeys = mutableListOf<${entityDef.entityPkClassDef.uqcn}>()")

            } else {

                // NOTE: do not hardcode UUID here. This expresses the non-composite primary
                // key's actual Kotlin type, the exact same way `render the findAllByPrimaryKeys
                // function`() does for its `ids: List<X>` parameter, so the two stay consistent
                // for entities whose single PK field isn't UUID-typed (e.g. EmailAddress,
                // or a String value-class PK).
                val pkFieldType = pkField!!.fieldType
                addImportFor(pkFieldType)
                val pkTypeName = pkFieldType.unqualifiedToString

                appendLine("        val updatedIds = mutableListOf<$pkTypeName>()")

            }

        }

        blankLine()
        appendLine("        groups.values.forEach { group ->")
        blankLine()
        appendLine("            val representative = group.first()")
        appendLine("            val sql = StringBuilder()")
        appendLine("            sql.append(\"update ${entityDef.schemaAndTableName} set \")")
        blankLine()

        if (entityDef.hasEffectiveTimestamps) {

            addImportFor<Instant>()
            appendLine("            val effectiveFromUpdate = representative.fields.find { it.classFieldName == \"effectiveFrom\" }")
            appendLine("            val effectiveToUpdate = representative.fields.find { it.classFieldName == \"effectiveTo\" }")
            blankLine()
            appendLine("            val fieldClauses = representative.fields")
            appendLine("                .filterNot { it.classFieldName == \"effectiveFrom\" || it.classFieldName == \"effectiveTo\" }")

            if (entityDef.versioned.value) {
                appendLine("                .plus(FieldUpdate(\"version_incremented\", \"version\", 0))")
            }

            appendLine("                .map { field -> \"\${field.dbColumnName} = :\${field.classFieldName}\" }")
            appendLine("                .plus(")
            appendLine("                    when {")
            appendLine("                        effectiveFromUpdate != null && effectiveToUpdate != null -> listOf(\"effective_range = tstzrange(:effectiveFrom, :effectiveTo)\")")
            appendLine("                        effectiveFromUpdate != null -> listOf(\"effective_range = tstzrange(:effectiveFrom, upper(effective_range))\")")
            appendLine("                        effectiveToUpdate != null -> listOf(\"effective_range = tstzrange(lower(effective_range), :effectiveTo)\")")
            appendLine("                        else -> emptyList()")
            appendLine("                    }")
            appendLine("                )")
            appendLine("                .joinToString(\", \")")

        } else {

            appendLine("            val fieldClauses = representative.fields")

            if (entityDef.versioned.value) {
                appendLine("                .plus(FieldUpdate(\"version_incremented\", \"version\", 0))")
            }

            appendLine("                .joinToString(\", \") { field -> \"\${field.dbColumnName} = :\${field.classFieldName}\" }")

        }

        blankLine()
        appendLine("            sql.append(fieldClauses)")
        appendLine("            sql.append(\" where ${entityDef.primaryKeyFields.joinToString(" and ") { "${it.tableColumnName} = :${it.classFieldName}" }}$andSubtypeRows\")")

        if (entityDef.versioned.value) {
            appendLine("            sql.append(\" and version = :version\")")
        }

        blankLine()
        appendLine("            val sqlParamsList = group.map { updater ->")
        appendLine("                val sqlParams = SqlParams()")
        appendLine("                updater.fields.forEach { field -> addField(field, sqlParams) }")

        if (entityDef.hasEffectiveTimestamps) {
            appendLine("                val effectiveFrom = updater.fields.find { it.classFieldName == \"effectiveFrom\" }")
            appendLine("                val effectiveTo = updater.fields.find { it.classFieldName == \"effectiveTo\" }")
            appendLine("                effectiveFrom?.let { sqlParams.addValue(\"effectiveFrom\", it.value as Instant?) }")
            appendLine("                effectiveTo?.let { sqlParams.addValue(\"effectiveTo\", it.value as Instant?) }")
        }

        blankLine()

        if (entityDef.hasCompositePrimaryKey) {

            entityDef.primaryKeyFields.forEach {
                append("                sqlParams.")
                renderSqlParamAddValueFor(it, "", entityParameterName = "updater.primaryKey", 0, { line -> appendLine(line) })
            }

        } else {

            append("                sqlParams.")
            renderSqlParamAddValueFor(pkField!!, "", entityParameterName = "updater", 0, { line -> appendLine(line) })

        }

        if (entityDef.versioned.value) {
            appendLine("                sqlParams.addValue(\"version\", updater.version)")
            appendLine("                sqlParams.addValue(\"version_incremented\", updater.version + 1)")
        }

        appendLine("                sqlParams")
        appendLine("            }")
        blankLine()

        if (needsOutcomeTracking) {

            appendLine("            val updateCounts = this.jdbcOps.batchUpdate(sql.toString(), sqlParamsList)")
            blankLine()
            appendLine("            group.forEachIndexed { i, updater ->")
            appendLine("                if (updateCounts[i] == 0) {")

            if (entityDef.versioned.value) {
                appendLine("                    failedUpdaters.add(updater)")
            }

            appendLine("                } else {")

            if (entityDef.withVersionHistory.value) {

                if (entityDef.hasCompositePrimaryKey) {
                    appendLine("                    updatedPrimaryKeys.add(updater.primaryKey)")
                } else {
                    appendLine("                    updatedIds.add(updater.${pkField!!.classFieldName})")
                }

            }

            appendLine("                }")
            appendLine("            }")

        } else {

            appendLine("            this.jdbcOps.batchUpdate(sql.toString(), sqlParamsList)")

        }

        blankLine()
        appendLine("        }")

        if (entityDef.withVersionHistory.value) {

            blankLine()

            if (entityDef.hasCompositePrimaryKey) {
                appendLine("        val updatedEntities = findAllByPrimaryKeys(updatedPrimaryKeys)")
            } else {
                appendLine("        val updatedEntities = findAllByPrimaryKeys(updatedIds)")
            }

            addImportFor<ChangeType>()
            appendLine("        bulkInsertHistory(updatedEntities, ChangeType.UPDATE)")

        }

        if (entityDef.versioned.value) {

            blankLine()
            appendLine("        if (failedUpdaters.isNotEmpty()) {")

            val primaryKeyExpr = if (entityDef.hasCompositePrimaryKey) "it.primaryKey" else "it.${pkField!!.classFieldName}"
            appendLine("            throw BulkOptimisticLockingException(${entityDef.metaClassDef.uqcn}.TABLE_NAME, failedUpdaters.map { $primaryKeyExpr to it.version })")
            appendLine("        }")

        }

        blankLine()
        appendLine("    }")

    }


    private fun fieldValueAsClauseFor(classFieldDef: ClassFieldDef): String {

        val fieldType = classFieldDef.fieldType
        val q = if (classFieldDef.nullable) "?" else ""

        return when (fieldType) {
            is BooleanFieldType -> "field.value as ${fieldType.unqualifiedToString}"
            is BooleanTypeFieldType -> fieldValueAsClauseForValueWrapper(classFieldDef)
            is BooleanValueClassFieldType -> fieldValueAsClauseForValueWrapper(classFieldDef)
            is DataClassFieldType -> TODO()
            is DoubleFieldType -> TODO()
            is EnumFieldType -> "field.value as ${fieldType.unqualifiedToString}${q}"
            is EsDocFieldType -> TODO()
            is ForeignKeyFieldType -> when (fieldType.pkFieldType) {
                is StringTypeFieldType -> fieldValueAsClauseForValueWrapper(classFieldDef)
                is UuidFieldType -> "field.value as UUID${q}"
                else -> TODO("FK to non-UUID, non-String PK not yet supported")
            }
            is FqcnFieldType -> TODO()
            is JoinFetchDtoFieldType -> TODO("YAGNI?")
            is EntityRefFieldType -> TODO()
            is InstantFieldType -> "field.value as ${fieldType.unqualifiedToString}${q}"
            is IntFieldType -> "field.value as ${fieldType.unqualifiedToString}${q}"
            is BigDecimalFieldType -> "field.value as ${fieldType.unqualifiedToString}${q}"
            is IntTypeFieldType -> fieldValueAsClauseForValueWrapper(classFieldDef)
            is IntValueClassFieldType -> fieldValueAsClauseForValueWrapper(classFieldDef)
            is ListFieldType -> fieldValueAsClauseForListFieldType(fieldType, q)
            is LocalDateFieldType -> "field.value as LocalDate$q"
            is LongFieldType -> "field.value as Long${q}"
            is LongTypeFieldType -> fieldValueAsClauseForValueWrapper(classFieldDef)
            is MapFieldType -> "this.jsonMapper.writeValueAsString(field.value as Map<*, *>${q})"
            is ObjectIdFieldType -> TODO()
            is PeriodFieldType -> "field.value as Period${q}"
            is RequestDtoFieldType -> TODO()
            is SetFieldType -> TODO()
            is SimpleResponseDtoFieldType -> TODO()
            is StringFieldType -> "field.value as ${fieldType.unqualifiedToString}${q}"
            is StringTypeFieldType -> "field.value as ${fieldType.unqualifiedToString}${q}"
            is StringValueClassFieldType -> fieldValueAsClauseForValueWrapper(classFieldDef)
            is UrlFieldType -> TODO()
            is UuidFieldType -> "field.value as UUID${q}"
        }

    }


    private fun fieldValueAsClauseForValueWrapper(classFieldDef: ClassFieldDef): String {

        return if (classFieldDef.nullable) {

            "(field.value as ${classFieldDef.unqualifiedToString})?.value"

        } else {

            "(field.value as ${classFieldDef.unqualifiedToString}).value"

        }

    }


    private fun fieldValueAsClauseForListFieldType(listFieldType: ListFieldType, q: String): String {

        val parameterFieldType = listFieldType.parameterFieldType

        return when(parameterFieldType) {
            is BooleanFieldType -> TODO()
            is BooleanTypeFieldType -> TODO()
            is BooleanValueClassFieldType -> TODO()
            is DataClassFieldType -> "this.jsonMapper.writeValueAsString(field.value as List<${parameterFieldType.uqcn}>${q})"
            is DoubleFieldType -> TODO()
            is EnumFieldType -> "field.value as List<${parameterFieldType.unqualifiedToString}>"
            is EsDocFieldType -> TODO()
            is ForeignKeyFieldType -> TODO()
            is FqcnFieldType -> TODO()
            is JoinFetchDtoFieldType -> TODO("YAGNI?")
            is EntityRefFieldType -> TODO()
            is InstantFieldType -> TODO()
            is IntFieldType -> TODO()
            is BigDecimalFieldType -> TODO()
            is IntTypeFieldType -> TODO()
            is IntValueClassFieldType -> TODO()
            is ListFieldType -> TODO()
            is LocalDateFieldType -> TODO()
            is LongFieldType -> TODO()
            is LongTypeFieldType -> TODO()
            is MapFieldType -> TODO()
            is ObjectIdFieldType -> TODO()
            is PeriodFieldType -> TODO()
            is RequestDtoFieldType -> TODO()
            is SetFieldType -> TODO()
            is SimpleResponseDtoFieldType -> TODO()
            is StringFieldType -> "field.value as List<String>"
            is StringTypeFieldType -> TODO()
            is StringValueClassFieldType -> "field.value as List<${parameterFieldType.unqualifiedToString}>"
            is UrlFieldType -> TODO()
            is UuidFieldType -> TODO()
        }

    }


    private fun `render SqlParams addValue lines for`(
        entityParameterName: String,
        entityDef: EntityDef,
        indentSize: Int
    ) {

        val indent = "".padEnd(indentSize, ' ')

        entityDef.allEntityFieldsSorted.forEach { entityFieldDef ->

            renderSqlParamAddValueFor(entityFieldDef, indent, entityParameterName, indentSize, { line -> appendLine(line) })

        }

    }


    private fun `render the closeEffectiveRange function`() {

        if (!entityDef.isManyToManyJoinEntity) return
        if (entityDef.effectiveRangeDef?.managedBy != EffectiveRangeManagedBy.SYSTEM) return
        if (entityDef.effectiveRangeDef?.dateType != EffectiveRangeDateType.TIMESTAMP) return

        addImportFor(Fqcns.JAVA_UTIL_UUID)

        blankLine()
        blankLine()
        appendLine("    fun closeEffectiveRange(id: UUID): Boolean {")
        blankLine()
        appendLine("        val updatedCount = this.jdbcOps.update(")
        appendLine("            \"\"\"")
        appendLine("            update ${entityDef.schemaAndTableName}")
        appendLine("            set effective_range = tstzrange(lower(effective_range), now())")
        appendLine("            where id = :id")
        appendLine("            \"\"\".trimIndent(),")
        appendLine("            SqlParams().apply {")
        appendLine("                addValue(\"id\", id)")
        appendLine("            }")
        appendLine("        )")
        blankLine()
        appendLine("        return updatedCount > 0")
        blankLine()
        appendLine("    }")

    }


    private fun EntityDef.databaseColumnNames(): List<String> = EffectiveTimestampRendererHelper.collapseEffectiveColumns(
        this,
        allEntityFieldsSorted
            .filterNot { it.isDerived.value }
            .map { it.tableColumnName.value }
    )


}
