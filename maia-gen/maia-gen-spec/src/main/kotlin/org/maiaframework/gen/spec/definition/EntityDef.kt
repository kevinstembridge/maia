package org.maiaframework.gen.spec.definition


import org.maiaframework.domain.persist.SchemaName
import org.maiaframework.domain.persist.SortDirection
import org.maiaframework.domain.types.TypeDiscriminator
import org.maiaframework.gen.spec.definition.builders.ClassDefBuilder.Companion.aClassDef
import org.maiaframework.gen.spec.definition.flags.AllowDeleteAll
import org.maiaframework.gen.spec.definition.flags.AllowFindAll
import org.maiaframework.gen.spec.definition.flags.DaoHasSpringAnnotation
import org.maiaframework.gen.spec.definition.flags.Deletable
import org.maiaframework.gen.spec.definition.flags.EntityDaoHasSpringAnnotation
import org.maiaframework.gen.spec.definition.flags.HasSingleEffectiveRecord
import org.maiaframework.gen.spec.definition.flags.IsDeltaEntity
import org.maiaframework.gen.spec.definition.flags.IsDeltaField
import org.maiaframework.gen.spec.definition.flags.IsDeltaKey
import org.maiaframework.gen.spec.definition.flags.IsDerived
import org.maiaframework.gen.spec.definition.flags.IsPrimaryKey
import org.maiaframework.gen.spec.definition.flags.Versioned
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.flags.WithHandCodedDao
import org.maiaframework.gen.spec.definition.flags.WithHandCodedEntityDao
import org.maiaframework.gen.spec.definition.flags.WithVersionHistory
import org.maiaframework.gen.spec.definition.jdbc.TableColumnName
import org.maiaframework.gen.spec.definition.lang.ClassDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField
import org.maiaframework.gen.spec.definition.lang.ClassFieldName
import org.maiaframework.gen.spec.definition.lang.ClassType
import org.maiaframework.gen.spec.definition.lang.EnumFieldType
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import org.maiaframework.gen.spec.definition.lang.ForeignKeyFieldType
import org.maiaframework.gen.spec.definition.lang.Fqcn
import org.maiaframework.gen.spec.definition.lang.Nullability
import org.maiaframework.gen.spec.definition.lang.PackageName
import org.maiaframework.gen.spec.definition.lang.ParameterizedType
import org.maiaframework.gen.spec.definition.lang.Uqcn
import org.maiaframework.jdbc.JdbcCompatibleType
import org.maiaframework.jdbc.TableName
import java.util.Objects


class EntityDef(
    val entityBaseName: EntityBaseName,
    tableNameOrNull: TableName?,
    val schemaName: SchemaName,
    val configurableSchemaPropertyName: ConfigurableSchemaPropertyName?,
    val packageName: PackageName,
    val description: Description?,
    val moduleName: ModuleName?,
    val isDeltaEntity: IsDeltaEntity,
    val entityFieldsNotInherited: List<EntityFieldDef>,
    val superclassEntityDef: EntityDef?,
    private val isAbstract: Boolean,
    val typeDiscriminatorOrNull: TypeDiscriminator?,
    withHandCodedDao: WithHandCodedDao,
    withHandCodedEntityDao: WithHandCodedEntityDao,
    val deletable: Deletable,
    val daoHasSpringAnnotation: DaoHasSpringAnnotation,
    val entityDaoHasSpringAnnotation: EntityDaoHasSpringAnnotation,
    val allowDeleteAll: AllowDeleteAll,
    val allowFindAll: AllowFindAll,
    private val providedIndexDefs: List<IndexDef>,
    val crudDef: CrudDef,
    val withVersionHistory: WithVersionHistory,
    versioned: Versioned,
    val isHistoryEntity: Boolean,
    /**
     * If an entity is referenced by a foreign key field in some other entity, then when
     * we create or edit instances of that entity we will need to display a dropdown field
     * that allows the user to select a value for the foreign entity. That dropdown will
     * be backed by the id of the entity, and it will show a display name. The code
     * generator needs to know the name of the entity field that will be used as the
     * display name in those dropdowns.
     */
    private val displayNameFieldForEntityRef: String? = null,
    val stagingEntityFieldDefs: List<DataRowStagingEntityFieldDef> = emptyList(),
    val effectiveRangeDef: EffectiveRangeDef?,
    val cacheableDef: CacheableDef?,
    val angularFormSystem: AngularFormSystem,
    val isManyToManyJoinEntity: Boolean = false,
    val historyBlotterConfig: EntityHistoryBlotterConfig = EntityHistoryBlotterConfig.DEFAULT,
    /**
     * Optional. The name of the entity field to expose as `shortcode` in the EntityRef DTO.
     * Requires [displayNameFieldForEntityRef].
     */
    private val shortcodeFieldForEntityRef: String? = null,
    /** Opt-in: generate an Entity validator. Only concrete, non-history Entities are eligible. */
    val withEntityValidator: WithEntityValidator = WithEntityValidator.FALSE,
    /** The Conditional presence rules the Entity validator checks. Empty unless the Entity opts in to one. */
    val conditionalPresenceRuleDefs: List<ConditionalPresenceRuleDef> = emptyList(),
    /** The Shared reference rules the Entity validator checks. Empty unless the Entity opts in to one. */
    val sharedReferenceRuleDefs: List<SharedReferenceRuleDef> = emptyList(),
    /** Set if this is a Selectable Entity. The builder checks that the Entity can be one. */
    val selectableDef: SelectableDef? = null
) {


    // Must run before any property below reads the EntityDef a Self-reference points at.
    init {
        entityFieldsNotInherited.forEach { it.foreignKeyFieldDef?.target?.bind(this) }
    }


    /**
     * The foreign keys of this Entity to check before a [referencedEntityDef] is deleted: every Self-reference,
     * otherwise only the first foreign key to that Entity, even if there are more.
     */
    fun selfReferencesOrFirstForeignKeyTo(referencedEntityDef: EntityDef): List<EntityFieldDef> {

        val foreignKeys = allForeignKeyEntityFieldDefs
            .filter { it.foreignKeyFieldDef!!.foreignEntityDef.entityBaseName == referencedEntityDef.entityBaseName }

        return foreignKeys.filter { it.foreignKeyFieldDef!!.isSelfReference }
            .ifEmpty { foreignKeys.take(1) }

    }


    val idField: ClassFieldDef by lazy {

        if (hasCompositePrimaryKey) {

            aClassField("id", FieldTypes.string)
                .displayName("ID")
                .description("The encoded composite primary key for this entity")
                .unique()
                .build()

        } else {

            primaryKeyFields.first().classFieldDef.convertToUnmodifiable()

        }

    }



    val entityUqcn = Uqcn("${entityBaseName}Entity")


    val entityCacheName = entityUqcn.toSnakeCase()


    val entityFqcn = packageName.uqcn(entityUqcn)


    val tableName: TableName = initTableName(tableNameOrNull)


    val schemaAndTableName: String = if (this.configurableSchemaPropertyName == null) {
        "${schemaName}.${tableName}".lowercase()
    } else {
        $$"$schemaName.$${tableName.value.lowercase()}"
    }


    val superEntityBaseName: EntityBaseName = superclassEntityDef?.superEntityBaseName ?: entityBaseName


    val entityClassDef = aClassDef(this.entityFqcn)
        .withAbstract(isAbstract)
        .withFieldDefsNotInherited(this.entityFieldsNotInherited.map { it.classFieldDef })
        .withSuperclass(initSuperclassDef(superclassEntityDef))
        .build()


    val metaClassDef = aClassDef(this.entityFqcn.withSuffix("Meta"))
        .ofType(ClassType.OBJECT)
        .build()


    val stagingEntityExtensionsClassDef = aClassDef(this.entityFqcn.withSuffix("Extensions"))
        .ofType(ClassType.OBJECT)
        .build()


    val entityFilterClassDef = aClassDef(this.entityFqcn.withSuffix("Filter"))
        .ofType(ClassType.INTERFACE)
        .build()


    val entityFiltersClassDef = aClassDef(this.entityFqcn.withSuffix("Filters"))
        .ofType(ClassType.CLASS)
        .build()


    val entityUpdaterClassDef = aClassDef(this.entityFqcn.withSuffix("Updater"))
        .ofType(ClassType.DATA_CLASS)
        .build()


    val entityFieldConverterClassDef = aClassDef(this.entityFqcn.withSuffix("FieldConverter"))
        .withInterface(ParameterizedType(Fqcns.ENTITY_FIELD_CONVERTER))
        .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)
        .build()


    val foreignKeyReferencesEndpointClassDef =
        aClassDef(packageName.uqcn("${entityBaseName}CheckForeignKeyReferencesEndpoint"))
            .withClassAnnotation(AnnotationDefs.SPRING_REST_CONTROLLER)
            .build()


    val foreignKeyReferencesServiceClassDef =
        aClassDef(packageName.uqcn("${entityBaseName}ForeignKeyReferencesService"))
            .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)
            .build()


    val versioned: Versioned = superclassEntityDef?.versioned ?: versioned


    val daoFqcn: Fqcn = packageName.uqcn("${entityBaseName}Dao")


    val entityDaoFqcn: Fqcn = packageName.uqcn("${entityBaseName}Dao")


    val repoFqcn: Fqcn = packageName.uqcn("${entityBaseName}Repo")


    val entityRepoFqcn: Fqcn = packageName.uqcn("${entityBaseName}Repo")


    val entityRepoClassDef = aClassDef(entityRepoFqcn)
        .withClassAnnotation(AnnotationDefs.SPRING_REPOSITORY)
        .build()


    val fetchForEditDtoFqcn = packageName.uqcn("${entityBaseName}FetchForEditDto")


    private val rowMapperFqcn = packageName.uqcn("${entityBaseName}EntityRowMapper")


    private val fetchForEditDtoRowMapperFqcn = fetchForEditDtoFqcn.withSuffix("RowMapper")


    val daoIndexCreatorClassDef = aClassDef(this.daoFqcn.withSuffix("IndexCreator"))
        .withClassAnnotation(AnnotationDefs.SPRING_REPOSITORY)
        .build()


    val entityDaoClassDefToRender: ClassDef


    val daoClassDefToRender: ClassDef


    private val entityFieldsInherited: List<EntityFieldDef> = this.superclassEntityDef?.allEntityFields.orEmpty()


    val allEntityFields: List<EntityFieldDef> = listOf(this.entityFieldsNotInherited, this.entityFieldsInherited).flatten()


    val allEntityFieldsSorted: List<EntityFieldDef> = allEntityFields.sorted()


    val allClassFields: List<ClassFieldDef> = allEntityFields
        .asSequence()
        .map { it.classFieldDef }
        .toList()


    val allClassFieldsSorted: List<ClassFieldDef> = allClassFields.sorted()


    val entityPkClassDef = aClassDef(this.entityFqcn.withSuffix("Pk"))
        .withFieldDefsNotInherited(this.allEntityFields.filter { it.isPrimaryKey.value }.map { it.classFieldDef })
        .ofType(ClassType.DATA_CLASS)
        .build()


    val hasAnyMatSelectFields = allEntityFields.any { it.fieldType is EnumFieldType }


    val enumsForMatSelectFields = allEntityFields.filter { it.fieldType is EnumFieldType }.map { (it.fieldType as EnumFieldType).enumDef }


    val typeDiscriminator: TypeDiscriminator
        get() = this.typeDiscriminatorOrNull
            ?: throw RuntimeException("Expected entity to have a type discriminator: ${this.entityBaseName}")


    val isRootEntity = this.superclassEntityDef == null


    val isConcrete: Boolean = this.isAbstract == false


    val hasRefDtoDef = this.displayNameFieldForEntityRef != null


    /**
     * True if a create endpoint for this entity can return the EntityRef DTO instead of
     * a bare `{id}` EntityCreatedResponseDto.
     */
    val createReturnsEntityRef: Boolean
        get() = this.hasRefDtoDef && this.primaryKeyFields.size == 1


    /** The lists of Selectable Entities are read with ref queries on the DAO, which select only the columns of the Entity ref. */
    val hasRefListQueries: Boolean
        get() = this.selectableDef != null && this.selectableDef.by == null


    /** Those queries for a split Selectable Entity (ADR-0020), which also select the foreign key that splits it. */
    val hasSplitRefListQueries: Boolean
        get() = this.selectableDef?.by != null


    /** A cacheable Entity has no such query, because its Entity ref is read from the Entity held in the cache. */
    val hasFindRefByPrimaryKeyQuery: Boolean
        get() = this.hasRefDtoDef && this.cacheableDef == null


    val hasRefQueries: Boolean
        get() = this.hasRefListQueries || this.hasSplitRefListQueries || this.hasFindRefByPrimaryKeyQuery


    val entityRefDef: EntityRefDef
        get() {

            requireNotNull(this.displayNameFieldForEntityRef) { "displayNameFieldForEntityRef for entity $entityBaseName must not be null if entityRefDef is required." }

            if (primaryKeyFields.size > 1) {
                throw ModelDefinitionException("YAGNI: EntityRef DTOs are not yet supported for Entities with composite primary keys")
            }

            val primaryKeyEntityFieldDef = primaryKeyFields.firstOrNull()
                ?: throw RuntimeException("Entity $entityBaseName has no primary key field")

            val displayNameEntityFieldDef = findFieldByName(this.displayNameFieldForEntityRef)

            val shortcodeEntityFieldDef = this.shortcodeFieldForEntityRef?.let { findFieldByName(it) }

            return EntityRefDef(
                packageName,
                DtoBaseName(entityBaseName.value),
                primaryKeyEntityFieldDef,
                displayNameEntityFieldDef,
                entityRepoClassDef,
                shortcodeEntityFieldDef
            )

        }


    /** What serves the list of this Entity's records, or null if it is not a Selectable Entity. */
    val selectOptionsDef: SelectOptionsDef? by lazy { this.selectableDef?.let { SelectOptionsDef(this, it) } }


    /**
     * The field whose record decides which list is offered for [fieldDef], a foreign key to a split Selectable Entity
     * (ADR-0020): the one that a Shared reference rule names together with it, and by which that Entity is split. Null if
     * there is no such rule, or if [fieldDef] is not picked from such a list.
     */
    fun selectSourceFieldDefFor(fieldDef: EntityFieldDef): EntityFieldDef? {

        val splitByFieldName = fieldDef.foreignKeyFieldDef?.splitSelectOptionsDef?.splitByFieldDef?.classFieldName ?: return null

        return this.sharedReferenceRuleDefs
            .firstOrNull { it.fieldDef.classFieldName == fieldDef.classFieldName && it.sharedFieldDef.classFieldName == splitByFieldName }
            ?.sharedFieldDef

    }


    private val joinFetchDtoDefsByAssociation: Map<ManyToManyEntityDef, JoinFetchDtoDef> by lazy {
        manyToManyAssociations
            .filter { it.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP }
            .associateWith { m2m ->
                val otherSide = m2m.otherSideFrom(this)
                val thisSideFieldName = m2m.idFieldName(this)
                val extraFields = m2m.entityDef.allFieldsRequiredInCreateRequest
                    .filterNot { it.classFieldDef.classFieldName.value == thisSideFieldName }
                    .filterNot { it.classFieldDef.classFieldName.value == otherSide.fieldName }
                    .filterNot { it.classFieldDef.classFieldName.value == "effectiveFrom" }
                    .filterNot { it.classFieldDef.classFieldName.value == "effectiveTo" }
                    .map { it.classFieldDef }
                JoinFetchDtoDef(
                    packageName = this.packageName,
                    otherSideDisplayName = otherSide.displayName.replace(" ", ""),
                    displayNameTableColumnName = otherSide.entityDef.entityRefDef.displayNameEntityFieldDef.tableColumnName.value,
                    joinEntitySchemaAndTableName = m2m.entityDef.schemaAndTableName,
                    otherSideIdTableColumnName = m2m.idTableColumnName(otherSide.entityDef),
                    thisSideIdTableColumnName = m2m.idTableColumnName(this),
                    otherSideEntitySchemaAndTableName = otherSide.entityDef.schemaAndTableName,
                    extraFields = extraFields,
                )
            }
    }


    val joinFetchDtoDefs: List<JoinFetchDtoDef> by lazy {
        joinFetchDtoDefsByAssociation.values.toList()
    }


    fun joinFetchDtoDefFor(m2m: ManyToManyEntityDef): JoinFetchDtoDef? = joinFetchDtoDefsByAssociation[m2m]


    private val fetchForEditManyToManyFieldDefs: List<ManyToManySearchableDtoFieldDef> by lazy {

        this.manyToManyAssociations.map { manyToManyEntityDef ->
            val otherSide = manyToManyEntityDef.otherSideFrom(this)
            val fieldName = manyToManyEntityDef.fetchForEditFieldNameFor(this)
            val fieldType = if (manyToManyEntityDef.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP) {
                val joinFetchDtoDef = joinFetchDtoDefsByAssociation[manyToManyEntityDef]!!
                FieldTypes.list(FieldTypes.joinFetchDto(joinFetchDtoDef))
            } else {
                FieldTypes.list(FieldTypes.entityRef(otherSide.entityDef.entityRefDef))
            }
            val classFieldDef = aClassField(fieldName, fieldType).build()
            ManyToManySearchableDtoFieldDef(classFieldDef, manyToManyEntityDef, null, Nullability.NOT_NULLABLE)
        }

    }


    val fetchForEditDtoDef: FetchForEditDtoDef? by lazy {
        if (crudDef.crudOperationDefs.updateOperationDef != null) {
            FetchForEditDtoDef(
                packageName,
                entityBaseName,
                moduleName,
                allEntityFieldsSorted,
                fetchForEditManyToManyFieldDefs,
                this
            )
        } else {
            null
        }
    }


    val hazelcastSerializerClassDef = aClassDef(packageName.uqcn(entityBaseName.withSuffix("Serializer").value))
        .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)
        .withInterface(ParameterizedTypes.hazelcastCompactSerializer(ParameterizedType(entityFqcn)))
        .build()


    val hazelcastPrimaryKeySerializerClassDef = aClassDef(packageName.uqcn(entityBaseName.withSuffix("PkSerializer").value))
        .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)
        .withInterface(ParameterizedTypes.hazelcastCompactSerializer(ParameterizedType(entityPkClassDef.fqcn)))
        .build()


    val primaryKeyFields: List<EntityFieldDef> = allEntityFields.filter { it.isPrimaryKey.value }


    val primaryKeyFieldsSorted: List<EntityFieldDef> = primaryKeyFields.sorted()


    val primaryKeyClassFields: List<ClassFieldDef> = allEntityFields
        .filter { it.isPrimaryKey.value }
        .map { it.classFieldDef }
        .sortedBy { it.classFieldName }


    val hasSurrogatePrimaryKey = isSurrogatePrimaryKey(primaryKeyFields)


    val hasCompositePrimaryKey = primaryKeyFields.size > 1


    val primaryKeyType = if (hasCompositePrimaryKey) {
        entityPkClassDef.uqcn.value
    } else {
        primaryKeyClassFields.map { it.fieldType.unqualifiedToString }.first()
    }


    val versionField: EntityFieldDef? = findFieldByNameOrNull(ClassFieldName.version.value)


    val isStagingEntity: Boolean = this.stagingEntityFieldDefs.isNotEmpty()


    val hasEffectiveTimestamps: Boolean = this.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP


    /** True when the system, not the caller, stamps the start of the timestamp effective range. */
    fun hasSystemManagedTimestampEffectiveRange(): Boolean {

        return this.hasEffectiveTimestamps && this.effectiveRangeDef?.managedBy == EffectiveRangeManagedBy.SYSTEM

    }


    val hasSingleEffectiveRecord: HasSingleEffectiveRecord = this.effectiveRangeDef?.hasSingleEffectiveRecord ?: HasSingleEffectiveRecord.FALSE


    val allTypeaheadFields: List<EntityFieldDef>
        get() = allEntityFields.filter { it.typeaheadDef != null }


    val allForeignKeyEntityFieldDefs: List<EntityFieldDef>
        get() = allEntityFields.filter { it.fieldType is ForeignKeyFieldType }


    val allTypeaheadDefs: List<TypeaheadDef>
        get() = allEntityFields.mapNotNull { it.typeaheadDef }


    val allDeltaKeyFields: List<EntityFieldDef>
        get() = allEntityFields.filter { it.isDeltaKey.value }


    val allDeltaFields: List<EntityFieldDef>
        get() = allEntityFields.filter { it.isDeltaField.value }


    val allModifiableFieldDef: List<EntityFieldDef>
        get() = allEntityFields.filter { it.classFieldDef.isModifiableBySystem || it.classFieldDef.isEditableByUser.value }


    val allFieldsForEntityUpdaters: List<EntityFieldDef>
        get() = allEntityFields
            .filter { it.classFieldDef.isModifiableBySystem || it.classFieldDef.isEditableByUser.value }
            .filterNot { it.classFieldDef.classFieldName == ClassFieldName.version }


    val allUnmodifiableFieldDef: List<EntityFieldDef>
        get() = allEntityFields.filter { fieldDef -> (fieldDef.classFieldDef.isModifiableBySystem == false && fieldDef.classFieldDef.isEditableByUser.value == false) }


    val allUserEditableFields: List<EntityFieldDef>
        get() = allEntityFields.filter { it.classFieldDef.isEditableByUser.value }


    /**
     * These are the fields that must be provided by the user who is creating the new record.
     * It does not include those fields that must be determined on the back end.
     */
    val allFieldsRequiredInCreateRequest: List<EntityFieldDef>
        get() = allEntityFieldsSorted
            .asSequence()
            .filterNot(byName(ClassFieldName.id))
            .filterNot(byName(ClassFieldName.createdById))
            .filterNot(byName(ClassFieldName.createdByUsername))
            .filterNot(byName(ClassFieldName.createdTimestamp))
            .filterNot(byName(ClassFieldName.lastModifiedById))
            .filterNot(byName(ClassFieldName.lastModifiedByUsername))
            .filterNot(byName(ClassFieldName.lastModifiedTimestamp))
            .filterNot(byName(ClassFieldName.lifecycleState))
            .filterNot(byName(ClassFieldName.version))
            .toList()


    val isNotDeletable: Boolean = this.deletable.value == false


    val isDeletable: Boolean = this.deletable.value


    val isModifiable: Boolean = this.entityClassDef.isModifiable


    val historyEntityDef: EntityDef? = if (withVersionHistory.value) {

        val historyEntityBaseName = entityBaseName.withSuffix("History")
        val historyTableName = tableName.withSuffix("_history")

        val historyFieldDefs = entityFieldsNotInherited
            .asSequence()
            .map { fd ->

                val isPrimaryKey = if (
                    fd.isPrimaryKey.value
                    || fd.classFieldDef.classFieldName == ClassFieldName.version
                ) {
                    IsPrimaryKey(value = true, isSurrogate = false)
                } else {
                    IsPrimaryKey.FALSE
                }

                EntityFieldDef(
                    historyEntityBaseName,
                    packageName,
                    fd.classFieldDef.convertToUnmodifiable().convertToNotUnique().convertToNotCreatable(),
                    fd.dbColumnFieldDef.tableColumnName,
                    withExistsEndpoint = false,
                    IsDeltaKey.FALSE,
                    isPrimaryKey,
                    IsDeltaField.TRUE,
                    fd.isDerived,
                    fd.isHardcoded,
                    fd.dbColumnFieldDef.fieldReaderParameterizedType,
                    fd.dbColumnFieldDef.fieldWriterParameterizedType
                )

            }
            .plus(
                entityFieldsNotInherited
                    .asSequence()
                    .filter { it.foreignKeyFieldDef?.foreignEntityDef?.withVersionHistory?.value == true }
                    .map { fd ->
                        foreignKeyVersionFieldDef(
                            foreignKeyFieldName = fd.classFieldName,
                            fkNullability = fd.nullability,
                            entityBaseName = historyEntityBaseName,
                            packageName = packageName
                        )
                    }
            )
            .plus(if (isRootEntity) changeTypeFieldDef(historyEntityBaseName, packageName) else null)
            .filterNotNull()
            .toList()

        val historyEntityIndexDefs = providedIndexDefs
            .filterNot { it.isMatchedByName }
            .map { it.asNonUnique().withNamePrefix("hist") }

        EntityDef(
            allowDeleteAll = AllowDeleteAll.FALSE,
            allowFindAll = AllowFindAll.FALSE,
            angularFormSystem = this.angularFormSystem,
            cacheableDef = null,
            tableNameOrNull = historyTableName,
            configurableSchemaPropertyName = null,
            crudDef = CrudDef.EMPTY,
            daoHasSpringAnnotation = this.daoHasSpringAnnotation,
            deletable = Deletable.FALSE,
            description = null,
            entityBaseName = historyEntityBaseName,
            entityDaoHasSpringAnnotation = this.entityDaoHasSpringAnnotation,
            entityFieldsNotInherited = historyFieldDefs,
            effectiveRangeDef = this.effectiveRangeDef?.copy(hasSingleEffectiveRecord = HasSingleEffectiveRecord.FALSE),
            isAbstract = this.isAbstract,
            isDeltaEntity = IsDeltaEntity.FALSE,
            isHistoryEntity = true,
            moduleName = this.moduleName,
            packageName = this.packageName,
            providedIndexDefs = historyEntityIndexDefs,
            schemaName = this.schemaName,
            stagingEntityFieldDefs = emptyList(),
            superclassEntityDef = this.superclassEntityDef?.historyEntityDef,
            typeDiscriminatorOrNull = this.typeDiscriminatorOrNull,
            versioned = Versioned.FALSE,
            withHandCodedDao = WithHandCodedDao.FALSE,
            withHandCodedEntityDao = WithHandCodedEntityDao.FALSE,
            withVersionHistory = WithVersionHistory.FALSE,
            isManyToManyJoinEntity = this.isManyToManyJoinEntity,
        )

    } else {
        null
    }


    val historyBlotterDef: EntityHistoryBlotterDef? =
        if (withVersionHistory.value && !isHistoryEntity) EntityHistoryBlotterDef(this)
        else null


    /** Every Database Index declared on this Entity: what the table must have. */
    val indexDefs: List<IndexDef> = providedIndexDefs //initIndexDefs()


    private fun initIndexDefs(): List<IndexDef> {

        return if (versioned.value) {

            val idField = findFieldByName(ClassFieldName.id.value)

            val idAndVersionIndexFieldDefs = listOf(
                IndexFieldDef(idField, SortDirection.desc),
                IndexFieldDef(versionFieldDef(this.entityBaseName, this.packageName), SortDirection.desc)
            )

            val idAndVersionIndexDef = IndexDef(entityBaseName, null, idAndVersionIndexFieldDefs, isUnique = true, isSparse = false)

            providedIndexDefs.plus(idAndVersionIndexDef)

        } else {

            providedIndexDefs

        }

    }


    /** Every Database Index, with the names of what is generated for it. */
    val databaseIndexDefs: List<DatabaseIndexDef>
        get() = indexDefs.map { DatabaseIndexDef(
            it,
            this.packageName,
            DatabaseIndexBaseName(this.entityBaseName.value),
            this.moduleName,
            crudAngularComponentNames.serviceName,
            crudAngularComponentNames.serviceTypescriptImport
        ) }


    val uniqueIndexDefs: List<DatabaseIndexDef>
        get() = databaseIndexDefs.filter { it.isUnique }


    val multiFieldUniqueIndexDefs: List<DatabaseIndexDef>
        get() = indexDefs
            .filter { it.isMultiField }
            .filter { it.isUnique }
            .filter { it.isForIdAndVersion == false }
            .map { DatabaseIndexDef(
                it,
                this.packageName,
                DatabaseIndexBaseName(this.entityBaseName.value),
                this.moduleName,
                crudAngularComponentNames.serviceName,
                crudAngularComponentNames.serviceTypescriptImport
            ) }


    val rowMapperClassDef = aClassDef(this.rowMapperFqcn)
        .withInterface(ParameterizedType(Fqcns.MAIA_JDBC_ROW_MAPPER, ParameterizedType(this.entityFqcn)))
        .build()


    val fetchForEditDtoRowMapperClassDef = aClassDef(this.fetchForEditDtoRowMapperFqcn)
        .withInterface(ParameterizedType(Fqcns.MAIA_JDBC_ROW_MAPPER, ParameterizedType(this.fetchForEditDtoFqcn)))
        .build()


    val primaryKeyRowMapperDef = if (hasCompositePrimaryKey) {
        RowMapperDef(
            entityPkClassDef.fqcn,
            this.primaryKeyFieldsSorted.map { EntityFieldRowMapperFieldDef(it.classFieldName, it, it.tableColumnName.value) },
            entityPkClassDef.rowMapperClassDef,
            isForEditDto = false,
            compositeIdFields = emptyList()
        )
    } else {
        null
    }


    val crudAngularComponentBaseName = AngularComponentBaseName("${this.entityBaseName}Crud")


    val crudAngularComponentNames = AngularComponentNames(this.packageName, crudAngularComponentBaseName.value)


    val deleteDialogComponentNames = AngularComponentNames(this.packageName, "${this.entityBaseName}EntityDeleteDialog")


    val crudServiceClassDef: ClassDef


    val crudNotifierClassDef: ClassDef


    val crudEndpointClassDef = aClassDef(packageName.uqcn("${entityBaseName}CrudEndpoint"))
        .withClassAnnotation(AnnotationDefs.SPRING_REST_CONTROLLER)
        .build()


    val crudListenerClassDef = aClassDef(packageName.uqcn("${entityBaseName}CrudListener"))
        .ofType(ClassType.INTERFACE)
        .build()


    val hasEntityValidator: Boolean = withEntityValidator.value


    val entityValidatorClassDef = aClassDef(packageName.uqcn("${entityBaseName}Validator"))
        .build()


    /**
     * The unique indexes the Entity validator checks through a generated unique-value lookup. Empty
     * unless the Entity has an Entity validator.
     */
    val validatorUniqueIndexDefs: List<DatabaseIndexDef>
        get() = if (hasEntityValidator) {
            databaseIndexDefs.filter { it.isUnique && it.isNotIdAndVersionIndex }
        } else {
            emptyList()
        }


    /** The domain-layer interface answering "does any row other than this primary key hold this value?". */
    fun uniqueLookupClassDef(databaseIndexDef: DatabaseIndexDef) =
        aClassDef(packageName.uqcn("${entityBaseName}${databaseIndexDef.lookupName}Lookup"))
            .ofType(ClassType.INTERFACE)
            .build()


    /**
     * "isTaken", unless another lookup of this Entity takes the same parameter types: one class implements them all,
     * so those are told apart by name.
     */
    fun uniqueLookupFunctionName(databaseIndexDef: DatabaseIndexDef): String {

        fun parameterTypes(indexDef: IndexDef) = indexDef.classFieldDefs.map { it.fqcn }

        val types = parameterTypes(databaseIndexDef.indexDef)
        val isShared = validatorUniqueIndexDefs.count { parameterTypes(it.indexDef) == types } > 1

        return if (isShared) "isTakenBy${databaseIndexDef.lookupName}" else "isTaken"

    }


    /**
     * The parameter list of a unique-value lookup's function: the Database Index's fields, then the primary key to
     * exclude. Shared by the lookup interface and its repo-layer implementation so they cannot drift apart.
     */
    fun uniqueLookupParameters(databaseIndexDef: DatabaseIndexDef): String {

        val fieldParameters = databaseIndexDef.indexDef.let { indexDef -> indexDef.entityFieldDefs.joinToString("") { "${it.classFieldName}: ${indexDef.lookupParameterType(it)}, " } }
        return "${fieldParameters}excludingPrimaryKey: ${this.primaryKeyType}?"

    }


    /** The constructor parameter name the validator and the CRUD service use for a unique-value lookup. */
    fun uniqueLookupFieldName(databaseIndexDef: DatabaseIndexDef): String =
        databaseIndexDef.lookupName.replaceFirstChar { it.lowercase() } + "Lookup"


    /** The repo-layer Spring bean implementing every unique-value lookup of this Entity. */
    val uniqueLookupsImplClassDef: ClassDef
        get() = aClassDef(packageName.uqcn("${entityBaseName}UniqueLookups"))
            .withClassAnnotation(AnnotationDefs.SPRING_REPOSITORY)
            .withInterfaces(*validatorUniqueIndexDefs.map { ParameterizedType(uniqueLookupClassDef(it).fqcn) }.toTypedArray())
            .build()


    /**
     * The foreign key fields the Entity validator checks through a generated foreign-key-exists lookup. Empty unless
     * the Entity has an Entity validator.
     */
    val validatorForeignKeyFieldDefs: List<EntityFieldDef>
        get() = if (hasEntityValidator) allForeignKeyEntityFieldDefs else emptyList()


    /** The domain-layer interface answering "does the row this foreign key points at exist?". */
    fun foreignKeyExistsLookupClassDef(field: EntityFieldDef) =
        aClassDef(packageName.uqcn("${entityBaseName}${field.classFieldName.value.replaceFirstChar { it.uppercase() }}ExistsLookup"))
            .ofType(ClassType.INTERFACE)
            .build()


    /** The constructor parameter name the validator and the CRUD service use for a foreign-key-exists lookup. */
    fun foreignKeyExistsLookupFieldName(field: EntityFieldDef): String =
        "${field.classFieldName.value}ExistsLookup"


    /** The name of the function of a foreign-key-exists lookup, such as `countryExists`. */
    fun foreignKeyExistsLookupFunctionName(field: EntityFieldDef): String =
        "${field.classFieldName.value}Exists"


    /** The domain-layer interface answering "which shared record does the record this foreign key points at refer to?". */
    fun sharedReferenceLookupClassDef(rule: SharedReferenceRuleDef) =
        aClassDef(packageName.uqcn("${entityBaseName}${rule.lookupFunctionName.replaceFirstChar { it.uppercase() }}Lookup"))
            .ofType(ClassType.INTERFACE)
            .build()


    /** The constructor parameter name the validator and the CRUD service use for a Shared reference lookup. */
    fun sharedReferenceLookupFieldName(rule: SharedReferenceRuleDef): String =
        "${rule.lookupFunctionName}Lookup"


    /**
     * Every lookup the Entity validator takes through its constructor, which the CRUD service takes too in order to
     * pass it on. Empty unless the Entity has an Entity validator.
     */
    val validatorLookupDefs: List<ValidatorLookupDef>
        get() = validatorUniqueIndexDefs.map { ValidatorLookupDef(uniqueLookupFieldName(it), uniqueLookupClassDef(it)) } +
                validatorForeignKeyFieldDefs.map { ValidatorLookupDef(foreignKeyExistsLookupFieldName(it), foreignKeyExistsLookupClassDef(it)) } +
                sharedReferenceRuleDefs.map { ValidatorLookupDef(sharedReferenceLookupFieldName(it), sharedReferenceLookupClassDef(it)) }


    /** The repo-layer Spring bean implementing every foreign-key-exists and Shared reference lookup of this Entity. */
    val foreignKeyLookupsImplClassDef: ClassDef
        get() = aClassDef(packageName.uqcn("${entityBaseName}ForeignKeyLookups"))
            .withClassAnnotation(AnnotationDefs.SPRING_REPOSITORY)
            .withInterfaces(
                *validatorForeignKeyFieldDefs.map { ParameterizedType(foreignKeyExistsLookupClassDef(it).fqcn) }.toTypedArray(),
                *sharedReferenceRuleDefs.map { ParameterizedType(sharedReferenceLookupClassDef(it).fqcn) }.toTypedArray()
            )
            .build()


    private var _manyToManyAssociations: List<ManyToManyEntityDef> = emptyList()


    val manyToManyAssociations: List<ManyToManyEntityDef>
        get() = _manyToManyAssociations


    internal fun initManyToManyAssociations(associations: List<ManyToManyEntityDef>) {
        check(_manyToManyAssociations.isEmpty()) { "manyToManyAssociations already initialized on $entityBaseName" }
        _manyToManyAssociations = associations
    }


    val entityCrudApiDef = initCrudApiDef()


    private fun initCrudApiDef(): EntityCrudApiDef? {

        val createApiDef = this.crudDef.crudOperationDefs.createOperationDef?.crudApiDef?.let { EntityCreateApiDef(this, it, this.moduleName, this.angularFormSystem) }

        val updateApiDef = this.crudDef.crudOperationDefs.updateOperationDef?.crudApiDef?.let {
            if (this.entityClassDef.isModifiable == false && this.isAbstract == false) {
                throw RuntimeException("Entity $entityBaseName is declared with a Update API but has no modifiable fields.")
            }
            EntityUpdateApiDef(this, it, this.moduleName, this.angularFormSystem)
        }

        val deleteApiDef = this.crudDef.crudOperationDefs.deleteOperationDef?.crudApiDef?.let {
            if (this.deletable.value == false) {
                throw RuntimeException("Entity $entityBaseName is declared with a Delete API but is not marked as deletable.")
            }
            EntityDeleteApiDef(this, it, this.moduleName)
        }

        val entityCrudApiDef = EntityCrudApiDef(
            this,
            createApiDef,
            updateApiDef,
            deleteApiDef,
            this.crudDef.crudOperationDefs.superclassCrudApiDef
        )

        return if (entityCrudApiDef.isEmpty) {
            null
        } else {
            entityCrudApiDef
        }

    }


    private val modulePath = if (moduleName == null) "" else "${moduleName.value}/"


    val checkForeignKeyReferencesDialogComponentNames =
        AngularComponentNames(packageName, "${entityBaseName}CheckForeignKeyReferencesDialog")


    val checkForeignKeyReferencesEndpointUrl = "/api/$modulePath${entityBaseName.toKebabCase()}/check_foreign_references"


    val createEntityPageUrl = "/$modulePath${entityBaseName.toKebabCase()}/create"


    val viewEntityPageUrl = "/$modulePath${entityBaseName.toKebabCase()}/view"


    val editEntityPageUrl = "/$modulePath${entityBaseName.toKebabCase()}/edit"


    init {

        displayNameFieldForEntityRef?.let { findFieldByNameOrNull(it)
            ?: throw IllegalStateException("displayNameFieldForEntityRef references a non-existent field $displayNameFieldForEntityRef on entity $entityBaseName")
        }

        shortcodeFieldForEntityRef?.let {
            check(displayNameFieldForEntityRef != null) { "shortcodeFieldForEntityRef requires displayNameFieldForEntityRef on entity $entityBaseName" }
            findFieldByNameOrNull(it)
                ?: throw IllegalStateException("shortcodeFieldForEntityRef references a non-existent field $it on entity $entityBaseName")
        }

        if (hasEntityValidator) {
            check(!this.isAbstract) { "Entity $entityBaseName cannot opt in to an Entity validator because it is abstract: only concrete Entities get a validator." }
            check(!this.isHistoryEntity) { "Entity $entityBaseName cannot opt in to an Entity validator because it is a history Entity." }
        }

        if (withHandCodedDao.value) {
            this.daoClassDefToRender = aClassDef(daoFqcn.withPrefix("Abstract"))
                .withAbstract(true)
                .build()

        } else {

            val classDefBuilder = aClassDef(daoFqcn)

            if (daoHasSpringAnnotation.value) {
                classDefBuilder.withClassAnnotation(AnnotationDefs.SPRING_REPOSITORY)
            }

            this.daoClassDefToRender = classDefBuilder.build()

        }

        if (withHandCodedEntityDao.value) {
            this.entityDaoClassDefToRender = aClassDef(entityDaoFqcn.withPrefix("Abstract"))
                .withAbstract(true)
                .build()

        } else {

            val classDefBuilder = aClassDef(entityDaoFqcn)

            if (entityDaoHasSpringAnnotation.value) {
                classDefBuilder.withClassAnnotation(AnnotationDefs.SPRING_REPOSITORY)
            }

            this.entityDaoClassDefToRender = classDefBuilder.build()

        }

        val crudServiceClassDefBuilder = aClassDef(packageName.uqcn(crudAngularComponentNames.serviceName))
            .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)

        this.crudServiceClassDef = crudServiceClassDefBuilder.build()

        val crudNotifierClassDefBuilder = aClassDef(packageName.uqcn(crudAngularComponentNames.notifierName))
            .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)

        if (this.crudDef.withCrudListener.value) {
            crudNotifierClassDefBuilder.withInterfaces(
                ParameterizedTypes.SPRING_APPLICATION_CONTEXT_AWARE,
                ParameterizedTypes.SPRING_INITIALIZING_BEAN
            )
        }

        this.crudNotifierClassDef = crudNotifierClassDefBuilder.build()

    }


    private fun initTableName(providedTableName: TableName?): TableName {

        return this.superclassEntityDef?.tableName
                ?: providedTableName
                ?: defaultTableName(this.entityBaseName)

    }


    private fun initSuperclassDef(superclassEntityDef: EntityDef?): ClassDef? {

        return superclassEntityDef?.entityClassDef

    }


    override fun equals(other: Any?): Boolean {

        if (this === other) {
            return true
        }

        if (other == null || javaClass != other.javaClass) {
            return false
        }

        val entityDef = other as EntityDef?
        return entityBaseName == entityDef!!.entityBaseName

    }


    override fun hashCode(): Int {

        return Objects.hash(entityBaseName)

    }


    override fun toString(): String {

        return "EntityDef{" + this.entityBaseName + "}"

    }


    fun isSubclassOf(entityDef: EntityDef): Boolean {

        return this.superclassEntityDef?.let { superclassEntityDef -> superclassEntityDef == entityDef } ?: false

    }


    fun hasModifiableFields(): Boolean {

        return allEntityFieldsSorted.any { it.classFieldDef.isModifiableBySystem || it.classFieldDef.isEditableByUser.value}

    }


    fun hasNoModifiableFields(): Boolean {

        return hasModifiableFields() == false

    }


    private fun byName(fieldName: ClassFieldName): (EntityFieldDef) -> Boolean {

        return { fieldDef -> fieldDef.classFieldDef.classFieldName == fieldName }

    }


    fun findFieldByName(fieldName: String): EntityFieldDef {

        return findFieldByNameOrNull(fieldName)
            ?: throw IllegalArgumentException("No field named '$fieldName' is defined on entity '${this.entityBaseName}' with fields ${this.allEntityFieldsSorted.map { it.classFieldName }}")

    }


    fun findUniqueDatabaseIndexDefFor(classFieldName: ClassFieldName): DatabaseIndexDef? {

        return this.databaseIndexDefs
            .filter { it.isUnique }
            .filter { it.withExistsEndpoint }
            .filterNot { it.isMultiField }
            .find { field ->
                field.indexDef.classFieldDefs.first().classFieldName == classFieldName
            }

    }


    fun findFieldByNameOrNull(fieldName: String): EntityFieldDef? {

        return allEntityFieldsSorted.firstOrNull { it.classFieldDef.classFieldName.value == fieldName }

    }


    val hasAnyMapFields = allEntityFieldsSorted.any { it.classFieldDef.isMap }


    val hasAnyJsonFields: Boolean
        get() = allEntityFieldsSorted.any { it.classFieldDef.fieldType.jdbcCompatibleType == JdbcCompatibleType.jsonb }


    fun findFieldByPath(fieldPath: FieldPath): EntityAndField {

        return getEntityFieldByPath(fieldPath, this, null)

    }


    fun findFieldByPathOrNull(fieldPath: FieldPath): EntityAndField? {

        return getEntityFieldByPathOrNull(fieldPath, this, null)

    }


    private fun getEntityFieldByPath(
        fieldPath: FieldPath,
        entityDef: EntityDef,
        referencedEntityField: EntityAndField?
    ): EntityAndField {

        val fieldName = fieldPath.head()
        val entityFieldDef = entityDef.findFieldByName(fieldName)

        return if (fieldPath.isJustOneField()) {
            EntityAndField(entityDef, entityFieldDef, referencedEntityField)
        } else {

            val fieldType = entityFieldDef.fieldType

            val foreignKeyEntityDef = if (fieldType is ForeignKeyFieldType) {
                fieldType.foreignKeyFieldDef.foreignEntityDef
            } else {
                throw RuntimeException("Entity field $fieldName on Entity ${entityDef.entityBaseName} does not reference a foreign key entity. fieldPath=$fieldPath")
            }

            getEntityFieldByPath(
                fieldPath.tail(),
                foreignKeyEntityDef,
                EntityAndField(entityDef, entityFieldDef, referencedEntityField)
            )

        }

    }


    private fun getEntityFieldByPathOrNull(
        fieldPath: FieldPath,
        entityDef: EntityDef,
        referencedEntityField: EntityAndField?
    ): EntityAndField? {

        val fieldName = fieldPath.head()
        val entityFieldDef = entityDef.findFieldByNameOrNull(fieldName)
            ?: return null

        return if (fieldPath.isJustOneField()) {
            EntityAndField(entityDef, entityFieldDef, referencedEntityField)
        } else {

            val fieldType = entityFieldDef.fieldType

            val foreignKeyEntityDef = if (fieldType is ForeignKeyFieldType) {
                fieldType.foreignKeyFieldDef.foreignEntityDef
            } else {
                throw RuntimeException("Entity field $fieldName on Entity ${entityDef.entityBaseName} does not reference a foreign key entity. fieldPath=$fieldPath")
            }

            getEntityFieldByPathOrNull(
                fieldPath.tail(),
                foreignKeyEntityDef,
                EntityAndField(entityDef, entityFieldDef, referencedEntityField)
            )

        }

    }


    fun foreignKeyFieldForBaseName(entityBaseName: EntityBaseName): EntityFieldDef {

        return this.allEntityFieldsSorted.firstOrNull { it.foreignKeyFieldDef?.foreignEntityBaseName == entityBaseName }
            ?: throw IllegalArgumentException("On entity $entityBaseName, no foreign key field references entity with base name $entityBaseName")

    }


    fun fieldPathOf(path: String): String {

        return "${entityBaseName}.$path"

    }


    val hasCreatedByIdField: Boolean
        get() = hasFieldNamed(ClassFieldName.createdById)


    val hasCreatedByUsernameField: Boolean
        get() = hasFieldNamed(ClassFieldName.createdByUsername)


    val hasLastModifiedByIdField: Boolean
        get() = hasFieldNamed(ClassFieldName.lastModifiedById)


    val hasLastModifiedByUsernameField: Boolean
        get() = hasFieldNamed(ClassFieldName.lastModifiedByUsername)


    val hasVersionField: Boolean
        get() = hasFieldNamed(ClassFieldName.version)


    val hasLastModifiedTimestampField: Boolean
        get() = hasFieldNamed(ClassFieldName.lastModifiedTimestamp)


    val hasLifecycleStateField: Boolean
        get() = hasFieldNamed(ClassFieldName.lifecycleState)


    fun hasFieldNamed(classFieldName: ClassFieldName): Boolean {

        return allClassFieldsSorted.any { it.classFieldName == classFieldName }

    }


    fun hasNoFieldNamed(classFieldName: ClassFieldName): Boolean {

        return allClassFieldsSorted.none { it.classFieldName == classFieldName }

    }


    fun isPrimaryKey(classFieldName: ClassFieldName): Boolean {

        return primaryKeyFields.any { it.classFieldName == classFieldName }

    }


    companion object {


        /** The table name of an Entity that neither declares one nor inherits its superclass's. */
        fun defaultTableName(entityBaseName: EntityBaseName) = TableName(entityBaseName.toSnakeCase())


        fun isSurrogatePrimaryKey(primaryKeyFields: List<EntityFieldDef>): Boolean =
            primaryKeyFields.size == 1 && primaryKeyFields.first().isPrimaryKey.isSurrogate


        fun idFieldDef(
            entityBaseName: EntityBaseName,
            packageName: PackageName
        ): EntityFieldDef {

            return EntityFieldDef(
                entityBaseName,
                packageName,
                aClassField(
                    ClassFieldName.id,
                    fieldType = FieldTypes.uuid
                ) {
                    displayName("ID")
                    notCreatableByUser()
                }.build(),
                TableColumnName.id,
                isDeltaKey = IsDeltaKey.FALSE,
                isDeltaField = IsDeltaField.FALSE,
                isPrimaryKey = IsPrimaryKey.SURROGATE,
                isDerived = IsDerived.FALSE,
            )

        }


        fun createdTimestampFieldDef(
            entityBaseName: EntityBaseName,
            packageName: PackageName
        ): EntityFieldDef {

            return EntityFieldDef(
                entityBaseName,
                packageName,
                aClassField(
                    ClassFieldName.createdTimestamp,
                    fieldType = FieldTypes.instant
                ) {
                    displayName("Created At")
                    notCreatableByUser()
                }.build(),
                TableColumnName.createdTimestamp,
            )

        }


        fun versionFieldDef(
            entityBaseName: EntityBaseName,
            packageName: PackageName
        ): EntityFieldDef {

            return EntityFieldDef(
                entityBaseName,
                packageName,
                aClassField(
                    ClassFieldName.version,
                    fieldType = FieldTypes.long
                ) {
                    displayName("Version")
                    notCreatableByUser()
                }.build(),
                TableColumnName.version,
            )

        }


        fun changeTypeFieldDef(entityBaseName: EntityBaseName, packageName: PackageName): EntityFieldDef {

            return EntityFieldDef(
                entityBaseName,
                packageName,
                aClassField(
                    ClassFieldName.changeType,
                    fieldType = FieldTypes.enum(EnumDefs.CHANGE_TYPE_ENUM_DEF),
                ) {
                    displayName("Change Type")
                    lengthConstraint(max = 10)
                    notCreatableByUser()
                }.build(),
                TableColumnName.changeType,
            )

        }


        fun foreignKeyVersionFieldDef(
            foreignKeyFieldName: ClassFieldName,
            fkNullability: Nullability,
            entityBaseName: EntityBaseName,
            packageName: PackageName
        ): EntityFieldDef {

            val fieldName = foreignKeyFieldName.withSuffix("Version")

            return EntityFieldDef(
                entityBaseName,
                packageName,
                aClassField(
                    fieldName,
                    fieldType = FieldTypes.long
                ) {
                    displayName("${foreignKeyFieldName.toTitleCase()} Version")
                    notCreatableByUser()
                    nullability(fkNullability)
                }.build(),
                TableColumnName(fieldName.toSnakeCase()),
                isDeltaField = IsDeltaField.TRUE,
            )

        }


    }


}
