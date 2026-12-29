package org.maiaframework.gen.spec.definition.builders

import org.maiaframework.domain.persist.SchemaName
import org.maiaframework.domain.types.TypeDiscriminator
import org.maiaframework.gen.spec.definition.AngularFormSystem
import org.maiaframework.gen.spec.definition.AuthorityDef
import org.maiaframework.gen.spec.definition.BooleanTypeDef
import org.maiaframework.gen.spec.definition.CacheableDef
import org.maiaframework.gen.spec.definition.ConfigurableSchemaPropertyName
import org.maiaframework.gen.spec.definition.Description
import org.maiaframework.gen.spec.definition.EntityBaseName
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityHistoryBlotterConfig
import org.maiaframework.gen.spec.definition.EntityFieldDef
import org.maiaframework.gen.spec.definition.ConditionalPresenceKind
import org.maiaframework.gen.spec.definition.ConditionalPresenceRuleDef
import org.maiaframework.gen.spec.definition.EnumDef
import org.maiaframework.gen.spec.definition.EnumDefs
import org.maiaframework.gen.spec.definition.ForeignKeyFieldDef
import org.maiaframework.gen.spec.definition.ForeignKeyTarget
import org.maiaframework.gen.spec.definition.IndexDef
import org.maiaframework.gen.spec.definition.IntTypeDef
import org.maiaframework.gen.spec.definition.LongTypeDef
import org.maiaframework.gen.spec.definition.ModelDefinitionException
import org.maiaframework.gen.spec.definition.ModuleName
import org.maiaframework.gen.spec.definition.SelectableDef
import org.maiaframework.gen.spec.definition.SharedReferenceRuleDef
import org.maiaframework.gen.spec.definition.SimpleResponseDtoDef
import org.maiaframework.gen.spec.definition.StringTypeDef
import org.maiaframework.gen.spec.definition.StringValueClassDef
import org.maiaframework.gen.spec.definition.flags.AllowDeleteAll
import org.maiaframework.gen.spec.definition.flags.AllowFindAll
import org.maiaframework.gen.spec.definition.flags.DaoHasSpringAnnotation
import org.maiaframework.gen.spec.definition.flags.Deletable
import org.maiaframework.gen.spec.definition.flags.EntityDaoHasSpringAnnotation
import org.maiaframework.gen.spec.definition.EffectiveRangeManagedBy
import org.maiaframework.gen.spec.definition.EffectiveRangeDateType
import org.maiaframework.gen.spec.definition.EffectiveRangeDef
import org.maiaframework.gen.spec.definition.flags.HasSingleEffectiveRecord
import org.maiaframework.gen.spec.definition.flags.IsDeltaEntity
import org.maiaframework.gen.spec.definition.flags.IsEditableByUser
import org.maiaframework.gen.spec.definition.flags.Versioned
import org.maiaframework.gen.spec.definition.flags.WithCrudListener
import org.maiaframework.gen.spec.definition.flags.WithEntityValidator
import org.maiaframework.gen.spec.definition.flags.WithHandCodedDao
import org.maiaframework.gen.spec.definition.flags.WithHandCodedEntityDao
import org.maiaframework.gen.spec.definition.flags.WithVersionHistory
import org.maiaframework.gen.spec.definition.jdbc.TableColumnName
import org.maiaframework.gen.spec.definition.lang.EnumFieldType
import org.maiaframework.gen.spec.definition.lang.ForeignKeyFieldType
import org.maiaframework.gen.spec.definition.lang.ClassFieldName
import org.maiaframework.gen.spec.definition.lang.FieldType
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import org.maiaframework.gen.spec.definition.lang.ListFieldType
import org.maiaframework.gen.spec.definition.lang.MapFieldType
import org.maiaframework.gen.spec.definition.lang.PackageName
import org.maiaframework.gen.spec.definition.lang.ParameterizedType
import org.maiaframework.gen.spec.definition.lang.UuidFieldType
import org.maiaframework.jdbc.TableName

@MaiaDslMarker
class EntityDefBuilder(
    private val packageName: PackageName,
    val entityBaseName: EntityBaseName,
    private val isDeltaEntity: IsDeltaEntity,
    private val defaultFieldTypeFieldReaderProvider: (FieldType) -> ParameterizedType?,
    private val defaultFieldTypeFieldWriterProvider: (FieldType) -> ParameterizedType?,
    private val withVersionHistory: WithVersionHistory,
    private val versioned: Versioned,
    private val deletable: Deletable = Deletable.FALSE,
    private val allowDeleteAll: AllowDeleteAll,
    private val allowFindAll: AllowFindAll,
    private val withHandcodedDao: WithHandCodedDao = WithHandCodedDao.FALSE,
    private val withHandcodedEntityDao: WithHandCodedEntityDao = WithHandCodedEntityDao.FALSE,
    defaultSchemaName: SchemaName,
    private val isManyToManyJoinEntity: Boolean = false,
    private val withEntityValidator: WithEntityValidator = WithEntityValidator.FALSE
) {


    private val entityFieldDefBuilders = mutableListOf<EntityFieldDefBuilder>()


    private val foreignKeyFieldDefBuilders = mutableListOf<AbstractForeignKeyFieldDefBuilder>()


    private val indexDefBuilders = mutableListOf<IndexDefBuilder>()


    private class PendingConditionalPresenceRule(
        val kind: ConditionalPresenceKind,
        val fieldName: String,
        val whenFieldName: String,
        val values: List<String>
    )


    private val pendingConditionalPresenceRules = mutableListOf<PendingConditionalPresenceRule>()


    /** A data class, so that a rule declared twice counts once in [pendingSharedReferenceRules]. */
    private data class PendingSharedReferenceRule(
        val fieldName: String,
        val sharedFieldName: String
    )


    private val pendingSharedReferenceRules = linkedSetOf<PendingSharedReferenceRule>()


    private var tableName: TableName? = null


    private var moduleName: ModuleName? = null


    private var angularFormSystem: AngularFormSystem = AngularFormSystem.SIGNAL


    private var description: Description? = null


    var isAbstract: Boolean = false


    private var superclassEntityDef: EntityDef? = null


    private var typeDiscriminator: TypeDiscriminator? = null


    private val crudDefBuilder = CrudDefBuilder()


    private var isCrudDeclared = false


    private var selectableDef: SelectableDef? = null


    private var historyBlotterConfig: EntityHistoryBlotterConfig = EntityHistoryBlotterConfig.DEFAULT


    private var cacheableDef: CacheableDef? = null


    private var configurableSchemaPropertyName: ConfigurableSchemaPropertyName? = null


    private var schemaName: SchemaName = defaultSchemaName


    var daoHasSpringAnnotation: Boolean = true


    var entityDaoHasSpringAnnotation: Boolean = true


    private var effectiveRangeDef: EffectiveRangeDef? = null


    private var displayNameFieldForEntityRef: String? = null


    private var shortcodeFieldForEntityRef: String? = null


    fun build(): EntityDef {

        checkSelfReferencesAreNotInherited()

        val entityFieldDefs = buildEntityFieldDefs()
        val indexDefs = buildIndexDefs(entityFieldDefs)
        val conditionalPresenceRuleDefs = buildConditionalPresenceRuleDefs(entityFieldDefs)
        val sharedReferenceRuleDefs = buildSharedReferenceRuleDefs(entityFieldDefs)
        val crudDef = this.crudDefBuilder.build(this.superclassEntityDef)

        val recordVersionHistory = if (this.superclassEntityDef?.withVersionHistory?.value == true) {
            WithVersionHistory.TRUE
        } else {
            this.withVersionHistory
        }

        val entityDef = EntityDef(
            this.entityBaseName,
            this.tableName,
            this.schemaName,
            this.configurableSchemaPropertyName,
            this.packageName,
            this.description,
            this.moduleName,
            this.isDeltaEntity,
            entityFieldDefs,
            this.superclassEntityDef,
            this.isAbstract,
            this.typeDiscriminator,
            this.withHandcodedDao,
            this.withHandcodedEntityDao,
            this.deletable,
            DaoHasSpringAnnotation(this.daoHasSpringAnnotation),
            EntityDaoHasSpringAnnotation(this.entityDaoHasSpringAnnotation),
            this.allowDeleteAll,
            this.allowFindAll,
            indexDefs,
            crudDef,
            recordVersionHistory,
            this.versioned,
            isHistoryEntity = false,
            this.displayNameFieldForEntityRef,
            stagingEntityFieldDefs = emptyList(),
            this.effectiveRangeDef,
            this.cacheableDef,
            this.angularFormSystem,
            isManyToManyJoinEntity = this.isManyToManyJoinEntity,
            historyBlotterConfig = this.historyBlotterConfig,
            shortcodeFieldForEntityRef = this.shortcodeFieldForEntityRef,
            withEntityValidator = this.withEntityValidator,
            conditionalPresenceRuleDefs = conditionalPresenceRuleDefs,
            sharedReferenceRuleDefs = sharedReferenceRuleDefs,
            selectableDef = this.selectableDef
        )

        checkCanBeSelectable(entityDef)

        return entityDef

    }


    /** The list holds Entity refs keyed by id, and is kept up to date by the Entity's CrudListener. */
    private fun checkCanBeSelectable(entityDef: EntityDef) {

        val selectableDef = entityDef.selectableDef ?: return

        fun reject(reason: String): Nothing {
            throw ModelDefinitionException("Entity '${this.entityBaseName}' is declared selectable(), but $reason")
        }

        if (selectableDef.maxRows <= 0) {
            reject("its maxRows is ${selectableDef.maxRows}. It must be positive.")
        }

        if (!entityDef.isConcrete) {
            reject("it is abstract, so changes to its records would not refresh its list.")
        }

        if (!entityDef.hasRefDtoDef) {
            reject("it does not declare its Entity ref fields. Call refDtoFieldNames(...).")
        }

        if (!this.isCrudDeclared) {
            reject("it has no crud {} declaration.")
        }

        if (!entityDef.crudDef.withCrudListener.value) {
            reject("it declares withCrudListener(false) in its crud {} block.")
        }

        val primaryKeyField = entityDef.primaryKeyFields.singleOrNull()

        if (primaryKeyField?.classFieldName != ClassFieldName.id || primaryKeyField.fieldType !is UuidFieldType) {
            reject("it does not have a single UUID primary key named 'id'.")
        }

        selectableDef.by?.let { checkCanBeSplitBy(it, entityDef) }

    }


    /** A record whose reference is null would be in no list, so nobody could pick it. */
    private fun checkCanBeSplitBy(fieldName: String, entityDef: EntityDef) {

        fun reject(reason: String): Nothing {
            throw ModelDefinitionException("Entity '${this.entityBaseName}' is declared selectable(by = \"$fieldName\"), but $reason")
        }

        val fieldDef = entityDef.findFieldByNameOrNull(fieldName)
            ?: reject("it has no such field: '$fieldName'.")

        val fieldType = fieldDef.fieldType as? ForeignKeyFieldType
            ?: reject("'$fieldName' is not a foreign key.")

        if (fieldDef.nullable) {
            reject("'$fieldName' is nullable, so a record without one would be in no list.")
        }

        if (fieldType.pkFieldType !is UuidFieldType) {
            reject("'$fieldName' refers to an Entity whose primary key is not a UUID.")
        }

    }


    /** A parent that is not abstract is only known to be one once its subtype is built. */
    private fun checkSelfReferencesAreNotInherited() {

        val declaresSelfReference = this.foreignKeyFieldDefBuilders.any { it is ForeignKeySelfReferenceFieldDefBuilder }

        if (declaresSelfReference && (this.isAbstract || this.superclassEntityDef != null)) {
            throw selfReferenceInInheritanceError(this.entityBaseName)
        }

        this.superclassEntityDef
            ?.allForeignKeyEntityFieldDefs
            ?.firstOrNull { it.foreignKeyFieldDef?.target?.isSelfReference == true }
            ?.let { throw selfReferenceInInheritanceError(it.entityBaseName) }

    }


    private fun selfReferenceInInheritanceError(entityBaseName: EntityBaseName) = ModelDefinitionException(
        "Entity '$entityBaseName': foreignKeySelfReference() is not supported on an Entity in Entity inheritance (abstract, parent or subtype)"
    )


    private fun buildEntityFieldDefs(): List<EntityFieldDef> {

        val entityFieldDefs = this.entityFieldDefBuilders.map { it.build() }

        val noPrimaryKeyFields = entityFieldDefs.none { it.isPrimaryKey.value }

        val idField = if (noPrimaryKeyFields && this.superclassEntityDef == null) {

            EntityDef.idFieldDef(entityBaseName, packageName)

        } else {

            null

        }

        val createdTimestampField = if (this.superclassEntityDef == null) {

            EntityDef.createdTimestampFieldDef(entityBaseName, packageName)

        } else {

            null

        }

        val versionField = if (this.versioned.value && this.superclassEntityDef == null) {

            EntityDef.versionFieldDef(entityBaseName, packageName)

        } else {

            null

        }

        val selfTarget = {
            val primaryKeyFields = entityFieldDefs.plus(listOfNotNull(idField)).filter { it.isPrimaryKey.value }

            if (primaryKeyFields.size > 1) {
                throw ModelDefinitionException(
                    "Entity '${this.entityBaseName}': foreignKeySelfReference() is not supported on an Entity with a composite primary key"
                )
            }

            ForeignKeyTarget.self(
                this.entityBaseName,
                this.tableName ?: EntityDef.defaultTableName(this.entityBaseName),
                primaryKeyFields
            )
        }

        val foreignKeyFieldDefs = this.foreignKeyFieldDefBuilders.map { builder ->
            when (builder) {
                is ForeignKeyFieldDefBuilder -> builder.buildEntityFieldDef(this.entityBaseName, this.packageName)
                is ForeignKeySelfReferenceFieldDefBuilder ->
                    builder.buildEntityFieldDef(selfTarget(), this.entityBaseName, this.packageName)
            }
        }

        return entityFieldDefs
            .plus(idField)
            .plus(foreignKeyFieldDefs)
            .plus(createdTimestampField)
            .plus(versionField)
            .filterNotNull()

    }


    private fun buildConditionalPresenceRuleDefs(entityFieldDefs: List<EntityFieldDef>): List<ConditionalPresenceRuleDef> {

        if (this.pendingConditionalPresenceRules.isEmpty()) {
            return emptyList()
        }

        val allFields = entityFieldDefs + (this.superclassEntityDef?.allEntityFields ?: emptyList())

        return this.pendingConditionalPresenceRules.map { pending ->

            val functionName = pending.kind.functionName
            val ruleDescription = "$functionName(\"${pending.fieldName}\", \"${pending.whenFieldName}\") on entity '${this.entityBaseName}'"

            requireEntityValidator(ruleDescription)

            val dependent = fieldNamedByRule(pending.fieldName, allFields, ruleDescription)
            val whenField = fieldNamedByRule(pending.whenFieldName, allFields, ruleDescription)

            if (dependent.classFieldName == whenField.classFieldName) {
                throw ModelDefinitionException("$ruleDescription makes field '${pending.fieldName}' depend on itself.")
            }

            if (!dependent.nullable) {
                throw ModelDefinitionException("$ruleDescription is on field '${pending.fieldName}', which is not nullable, so its presence cannot depend on anything. Make the field nullable.")
            }

            val enumDef = (whenField.classFieldDef.fieldType as? EnumFieldType)?.enumDef
                ?: throw ModelDefinitionException("$ruleDescription depends on field '${pending.whenFieldName}', which is not an enum.")

            if (pending.values.isEmpty()) {
                throw ModelDefinitionException("$ruleDescription has no values. Give $functionName at least one value of ${enumDef.uqcn}.")
            }

            val unknownValues = pending.values - enumDef.enumValueDefs.map { it.name }.toSet()

            if (unknownValues.isNotEmpty()) {
                throw ModelDefinitionException("$ruleDescription has values $unknownValues that are not constants of ${enumDef.uqcn}.")
            }

            ConditionalPresenceRuleDef(pending.kind, dependent, whenField, pending.values)

        }

    }


    private fun buildSharedReferenceRuleDefs(entityFieldDefs: List<EntityFieldDef>): List<SharedReferenceRuleDef> {

        val allFields = entityFieldDefs + (this.superclassEntityDef?.allEntityFields ?: emptyList())

        return this.pendingSharedReferenceRules.map { (fieldName, sharedFieldName) ->

            val ruleDescription = "sameReference(\"$fieldName\", \"$sharedFieldName\") on entity '${this.entityBaseName}'"

            requireEntityValidator(ruleDescription)

            fun foreignKeyNamed(name: String): EntityFieldDef {

                val field = fieldNamedByRule(name, allFields, ruleDescription)

                if (field.fieldType !is ForeignKeyFieldType) {
                    throw ModelDefinitionException("$ruleDescription names field '$name', which is not a foreign key.")
                }

                return field

            }

            val field = foreignKeyNamed(fieldName)
            val sharedField = foreignKeyNamed(sharedFieldName)

            if (fieldName == sharedFieldName) {
                throw ModelDefinitionException("$ruleDescription names the same field twice.")
            }

            // The Entity that a Self-reference points at is the one being built, so its fields are the ones at hand.
            val target = field.foreignKeyFieldDef!!.target
            val referencedFields = if (target.isSelfReference) allFields else target.entityDef.allEntityFields

            val sharedFieldOnReferenced = referencedFields.firstOrNull { it.classFieldName == sharedField.classFieldName && it.fieldType is ForeignKeyFieldType }
                ?: throw ModelDefinitionException("$ruleDescription cannot be checked: entity '${target.entityBaseName}' has no foreign key named '$sharedFieldName'. The shared foreign key must have the same name on both Entities.")

            val sharedEntity = sharedField.foreignKeyFieldDef!!.foreignEntityBaseName
            val sharedEntityOnReferenced = sharedFieldOnReferenced.foreignKeyFieldDef!!.foreignEntityBaseName

            if (sharedEntity != sharedEntityOnReferenced) {
                throw ModelDefinitionException("$ruleDescription could never pass: '$sharedFieldName' refers to '$sharedEntity' on '${this.entityBaseName}' but to '$sharedEntityOnReferenced' on '${target.entityBaseName}'.")
            }

            SharedReferenceRuleDef(field, sharedField)

        }

    }


    /** Only the Entity validator checks a declared rule, so a rule on an Entity without one is refused. */
    private fun requireEntityValidator(ruleDescription: String) {

        if (!this.withEntityValidator.value) {
            throw ModelDefinitionException("$ruleDescription is declared, but the Entity does not opt in to an Entity validator, which is what checks it. Set withEntityValidator = WithEntityValidator.TRUE.")
        }

    }


    private fun fieldNamedByRule(name: String, allFields: List<EntityFieldDef>, ruleDescription: String): EntityFieldDef {

        return allFields.firstOrNull { it.classFieldName.value == name }
            ?: throw ModelDefinitionException("$ruleDescription names field '$name', which does not exist on the entity.")

    }


    private fun buildIndexDefs(entityFieldDefs: List<EntityFieldDef>): List<IndexDef> {

        val allFields = mutableListOf<EntityFieldDef>()
        allFields.addAll(entityFieldDefs)
        this.superclassEntityDef?.allEntityFields?.let { allFields.addAll(it) }

        val uniqueFieldIndexDefBuilders = allFields
            .asSequence()
            .filter { it.classFieldDef.isUnique }
            .map { fd ->

                val indexDefBuilder = IndexDefBuilder(this.entityBaseName)
                    .withFieldAscending(fd.classFieldDef.classFieldName.value)
                    .unique()

                if (fd.classFieldDef.nullable || this.typeDiscriminator != null) {
                    indexDefBuilder.sparse()
                }

                if (fd.withExistsEndpoint) {
                    indexDefBuilder.withExistsEndpoint()
                }

                indexDefBuilder

            }.toList()

        val indexDefs = listOf(uniqueFieldIndexDefBuilders, this.indexDefBuilders)
            .flatten()
            .map { indexDefBuilder -> indexDefBuilder.build(allFields, this.typeDiscriminator) }

        validateLookupNamesAreDistinct(indexDefs)

        return indexDefs

    }


    /** Unique and non-unique Database Indexes generate differently named lookups, so each kind is checked on its own. */
    private fun validateLookupNamesAreDistinct(indexDefs: List<IndexDef>) {

        indexDefs
            .groupBy { it.isUnique to it.lookupName }
            .values
            .firstOrNull { it.size > 1 }
            ?.let { clashing ->
                throw ModelDefinitionException("Database Indexes ${clashing.map { "'${it.indexName}'" }} on entity '${this.entityBaseName}' would generate lookups with the same names, ending in 'By${clashing.first().lookupName}'. Remove one of them.")
            }

    }


    fun superclass(superclassEntityDef: EntityDef) {

        this.superclassEntityDef = superclassEntityDef

    }


    fun tableName(
        name: String,
        viewName: String? = null
    ) {

        this.tableName = TableName(name, viewName)

    }


    fun description(description: String) {

        this.description = Description(description)

    }


    /**
     * Declares the fields that populate this entity's Entity ref DTO: the display name shown in
     * dropdowns that select this entity, and an optional shortcode.
     */
    fun refDtoFieldNames(
        displayNameFieldName: String,
        shortcodeFieldName: String? = null
    ) {

        require(this.displayNameFieldForEntityRef == null) { "refDtoFieldNames already set; cannot call refDtoFieldNames more than once" }

        this.displayNameFieldForEntityRef = displayNameFieldName
        this.shortcodeFieldForEntityRef = shortcodeFieldName

    }


    /**
     * Declares this a Selectable Entity (ADR-0019): one with few enough records that a user picks from a list of them
     * all. Its Entity refs are kept in a Hazelcast map and served by one endpoint.
     *
     * @param authority if given, the endpoint requires it; otherwise any authenticated user may read the list
     * @param maxRows the most records the list may hold; a larger set fails with a message naming this Entity and the
     * limit, rather than being shortened
     * @param by if given, one of this Entity's required foreign keys. Instead of one list, there is then one for each
     * record it refers to (ADR-0020), such as the States of each Country, and [maxRows] applies to each of them
     */
    fun selectable(
        authority: AuthorityDef? = null,
        maxRows: Int = SelectableDef.DEFAULT_MAX_ROWS,
        by: String? = null
    ) {

        this.selectableDef = SelectableDef(authority, maxRows, by)

    }


    fun historyBlotter(init: HistoryBlotterConfigBuilder.() -> Unit) {

        val builder = HistoryBlotterConfigBuilder()
        builder.init()
        this.historyBlotterConfig = builder.build()

    }


    fun moduleName(moduleName: String) {

        this.moduleName = ModuleName.of(moduleName)

    }


    fun withEffectiveTimestamps(
        managedBy: EffectiveRangeManagedBy = EffectiveRangeManagedBy.SYSTEM,
        hasSingleEffectiveRecord: Boolean = false
    ) {

        field("effectiveFrom", FieldTypes.instant) {
            fieldDisplayName("Effective From")
            nullable()

            when (managedBy) {
                EffectiveRangeManagedBy.USER -> editableByUser()
                EffectiveRangeManagedBy.SYSTEM -> modifiableBySystem()
            }

        }

        field("effectiveTo", FieldTypes.instant) {
            fieldDisplayName("Effective To")
            nullable()
            modifiableBySystem()
        }

        validateEffectiveTimeFields()
        this.effectiveRangeDef = EffectiveRangeDef(managedBy, EffectiveRangeDateType.TIMESTAMP, HasSingleEffectiveRecord(hasSingleEffectiveRecord))

    }


    fun withEffectiveLocalDates(
        effectiveFromDescription: String? = null,
        effectiveToDescription: String? = null,
        hasSingleEffectiveRecord: Boolean = true,
        managedBy: EffectiveRangeManagedBy = EffectiveRangeManagedBy.SYSTEM,
    ) {

        field("effectiveFrom", FieldTypes.localDate) {
            fieldDisplayName("Effective From")
            effectiveFromDescription?.let { description(it) }
            nullable()
            when (managedBy) {
                EffectiveRangeManagedBy.USER -> editableByUser()
                EffectiveRangeManagedBy.SYSTEM -> modifiableBySystem()
            }
        }

        field("effectiveTo", FieldTypes.localDate) {
            fieldDisplayName("Effective To")
            effectiveToDescription?.let { description(it) }
            nullable()
            when (managedBy) {
                EffectiveRangeManagedBy.USER -> editableByUser()
                EffectiveRangeManagedBy.SYSTEM -> modifiableBySystem()
            }
        }

        validateEffectiveTimeFields()
        this.effectiveRangeDef = EffectiveRangeDef(managedBy, EffectiveRangeDateType.LOCAL_DATE, HasSingleEffectiveRecord(hasSingleEffectiveRecord))

    }


    private fun validateEffectiveTimeFields() {

        require(this.effectiveRangeDef == null) { "effectiveRange already set; cannot call withEffectiveTimestamps/withEffectiveLocalDates more than once" }

    }


    fun typeDiscriminator(typeDiscriminator: String) {

        this.typeDiscriminator = TypeDiscriminator(typeDiscriminator)

    }


    fun angularFormSystem(angularFormSystem: AngularFormSystem) {

        this.angularFormSystem = angularFormSystem

    }


    fun field(
        fieldName: String,
        fieldType: FieldType,
        init: (EntityFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = newFieldDefBuilder(ClassFieldName(fieldName), fieldType)
        init?.invoke(builder)

    }


    fun field(
        fieldName: String,
        dtoDef: SimpleResponseDtoDef,
        init: (EntityFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = newFieldDefBuilder(ClassFieldName(fieldName), FieldTypes.responseDto(dtoDef))
        init?.invoke(builder)

    }


    fun field(
        fieldName: String,
        foreignKeyFieldDef: ForeignKeyFieldDef,
        init: (EntityFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = newFieldDefBuilder(ClassFieldName(fieldName), foreignKeyFieldDef)
        init?.invoke(builder)

    }


    fun foreignKey(
        fieldName: String,
        entityDef: EntityDef,
        isEditableByUser: IsEditableByUser = IsEditableByUser.FALSE,
        fieldDisplayName: String? = null,
        init: (ForeignKeyFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = ForeignKeyFieldDefBuilder(ClassFieldName(fieldName), entityDef)
        fieldDisplayName?.let { builder.fieldDisplayName(it) }
        this.foreignKeyFieldDefBuilders.add(builder)

        if (isEditableByUser.value) {
            builder.editableByUser()
        }

        init?.invoke(builder)

    }


    /**
     * Declares a Self-reference: a foreign key from this Entity to itself. It is always optional.
     *
     * Cycles are not prevented by the Spec, the database or the generated code. A record can reference itself, or
     * records can reference each other in a loop, so guard against that yourself if it matters. A record that
     * references itself shows as referenced until the field is cleared.
     *
     * Not supported on an Entity in Entity inheritance (abstract, parent or subtype) or with a composite primary key.
     */
    fun foreignKeySelfReference(
        fieldName: String,
        isEditableByUser: IsEditableByUser = IsEditableByUser.FALSE,
        fieldDisplayName: String? = null,
        init: (ForeignKeySelfReferenceFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = ForeignKeySelfReferenceFieldDefBuilder(ClassFieldName(fieldName))
        fieldDisplayName?.let { builder.fieldDisplayName(it) }
        this.foreignKeyFieldDefBuilders.add(builder)

        if (isEditableByUser.value) {
            builder.editableByUser()
        }

        init?.invoke(builder)

    }


    fun field(
        fieldName: String,
        enumDef: EnumDef,
        init: (EntityFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = newFieldDefBuilder(ClassFieldName(fieldName), FieldTypes.enum(enumDef))
        init?.invoke(builder)

    }


    private fun newFieldDefBuilder(
        classFieldName: ClassFieldName,
        fieldType: FieldType
    ): EntityFieldDefBuilder {

        return add(
            EntityFieldDefBuilder(
                classFieldName,
                fieldType,
                this.entityBaseName,
                this.packageName,
                this.defaultFieldTypeFieldReaderProvider,
                this.defaultFieldTypeFieldWriterProvider
            )
        )

    }


    fun field(
        fieldName: String,
        stringTypeDef: StringTypeDef,
        init: (EntityFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = newFieldDefBuilder(
            ClassFieldName(fieldName),
            FieldTypes.stringType(stringTypeDef)
        )

        init?.invoke(builder)

    }


    fun field(
        fieldName: String,
        intTypeDef: IntTypeDef,
        init: (EntityFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = newFieldDefBuilder(
            ClassFieldName(fieldName),
            FieldTypes.intType(intTypeDef)
        )

        init?.invoke(builder)

    }


    fun field(
        fieldName: String,
        longTypeDef: LongTypeDef,
        init: (EntityFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = newFieldDefBuilder(
            ClassFieldName(fieldName),
            FieldTypes.longType(longTypeDef)
        )

        init?.invoke(builder)

    }


    fun field(
        fieldName: String,
        booleanTypeDef: BooleanTypeDef,
        init: (EntityFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = newFieldDefBuilder(
            ClassFieldName(fieldName),
            FieldTypes.booleanType(booleanTypeDef)
        )

        init?.invoke(builder)

    }


    private fun newFieldDefBuilder(
        classFieldName: ClassFieldName,
        foreignKeyFieldDef: ForeignKeyFieldDef
    ): EntityFieldDefBuilder {

        return add(
            EntityFieldDefBuilder(
                classFieldName,
                foreignKeyFieldDef,
                this.entityBaseName,
                this.packageName,
                this.defaultFieldTypeFieldReaderProvider,
                this.defaultFieldTypeFieldWriterProvider
            )
        )


    }


    private fun add(builder: EntityFieldDefBuilder): EntityFieldDefBuilder {

        this.entityFieldDefBuilders.add(builder)
        return builder

    }


    fun field(
        fieldName: String,
        valueClassDef: StringValueClassDef,
        init: (EntityFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = newFieldDefBuilder(
            ClassFieldName(fieldName),
            FieldTypes.stringValueClass(valueClassDef)
        )

        init?.invoke(builder)

    }


    fun field(
        fieldName: String,
        listFieldType: ListFieldType,
        init: (EntityFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = newFieldDefBuilder(ClassFieldName(fieldName), listFieldType)
        init?.invoke(builder)

    }


    fun field(
        fieldName: String,
        mapFieldType: MapFieldType,
        init: (EntityFieldDefBuilder.() -> Unit)? = null
    ) {

        val builder = newFieldDefBuilder(ClassFieldName(fieldName), mapFieldType)
        init?.invoke(builder)

    }


    fun field_createdById(entityDef: EntityDef, nullable: Boolean = false) {

        foreignKey(ClassFieldName.createdById.value, entityDef, fieldDisplayName = "Created By") {
            tableColumnName(TableColumnName.createdById.value)
            notCreatableByUser()
            if (nullable) nullable()
        }

    }


    fun field_createdByUsername(nullable: Boolean = false, maxLength: Long = 100) {

        field(ClassFieldName.createdByUsername.value, FieldTypes.string) {
            fieldDisplayName("Created By")
            tableColumnName(TableColumnName.createdByName.value)
            if (nullable) nullable()
            lengthConstraint(max = maxLength)
            notCreatableByUser()
        }

    }


    fun field_lastModifiedById(entityDef: EntityDef, nullable: Boolean = false) {

        foreignKey(ClassFieldName.lastModifiedById.value, entityDef, fieldDisplayName = "Last Modified By") {
            tableColumnName(TableColumnName.lastModifiedById.value)
            notCreatableByUser()
            modifiableBySystem()
            if (nullable) nullable()
        }

    }


    fun field_lastModifiedByUsername(nullable: Boolean = false, maxLength: Long = 100) {

        field(ClassFieldName.lastModifiedByUsername.value, FieldTypes.string) {
            fieldDisplayName("Last Modified By")
            tableColumnName(TableColumnName.lastModifiedByName.value)
            notCreatableByUser()
            modifiableBySystem()
            if (nullable) nullable()
            lengthConstraint(max = maxLength)
        }

    }


    fun field_lastModifiedTimestamp() {

        field(ClassFieldName.lastModifiedTimestamp.value, FieldTypes.instant) {
            fieldDisplayName("Last Modified Timestamp")
            tableColumnName(TableColumnName.lastModifiedTimestamp.value)
            notCreatableByUser()
            modifiableBySystem()
            nonDeltaField()
        }

    }


    fun field_lifecycleState() {

        field(ClassFieldName.lifecycleState.value, FieldTypes.enum(EnumDefs.LIFECYCLE_STATE_ENUM_DEF)) {
            fieldDisplayName("Lifecycle State")
            tableColumnName(TableColumnName.lifecycleState.value)
            notCreatableByUser()
            modifiableBySystem()
        }

    }


    fun index(
        init: IndexDefBuilder.() -> Unit
    ): IndexDefBuilder {

        val indexDefBuilder = IndexDefBuilder(this.entityBaseName)
        indexDefBuilder.init()
        this.indexDefBuilders.add(indexDefBuilder)
        return indexDefBuilder

    }


    /**
     * A Conditional presence rule: the nullable field [fieldName] must be present unless the enum field
     * [whenFieldName] has one of [values]. Checked by the Entity validator, so the Entity must opt in to one.
     */
    fun requiredUnless(fieldName: String, whenFieldName: String, vararg values: String) {

        this.pendingConditionalPresenceRules.add(
            PendingConditionalPresenceRule(ConditionalPresenceKind.REQUIRED_UNLESS, fieldName, whenFieldName, values.toList())
        )

    }


    /**
     * A Conditional presence rule: the nullable field [fieldName] must be absent when the enum field
     * [whenFieldName] has one of [values]. Checked by the Entity validator, so the Entity must opt in to one.
     */
    fun forbiddenWhen(fieldName: String, whenFieldName: String, vararg values: String) {

        this.pendingConditionalPresenceRules.add(
            PendingConditionalPresenceRule(ConditionalPresenceKind.FORBIDDEN_WHEN, fieldName, whenFieldName, values.toList())
        )

    }


    /**
     * A Shared reference rule: the record that the foreign key [fieldName] refers to must have the same
     * [sharedFieldName] as this Entity, such as a City's region being in the City's own country. [sharedFieldName] is
     * a foreign key with that name on both Entities. The rule does not apply when any of the references is missing.
     * Checked by the Entity validator, so the Entity must opt in to one.
     */
    fun sameReference(fieldName: String, sharedFieldName: String) {

        this.pendingSharedReferenceRules.add(PendingSharedReferenceRule(fieldName, sharedFieldName))

    }


    fun crud(
        init: CrudDefBuilder.() -> Unit
    ) {

        this.isCrudDeclared = true
        this.crudDefBuilder.withCrudListener = WithCrudListener.TRUE
        this.crudDefBuilder.init()

    }


    fun cacheable(init: EntityCacheableDefBuilder.() -> Unit) {

        val builder = EntityCacheableDefBuilder(this.entityBaseName)
        builder.init()
        this.cacheableDef = builder.build()

    }


}
