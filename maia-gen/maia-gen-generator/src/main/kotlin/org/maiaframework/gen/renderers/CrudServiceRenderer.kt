package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EffectiveRangeManagedBy
import org.maiaframework.gen.spec.definition.ApplicationModelDef
import org.maiaframework.gen.spec.definition.AuthorityDef
import org.maiaframework.gen.spec.definition.DatabaseIndexDef
import org.maiaframework.gen.spec.definition.EffectiveRangeDateType
import org.maiaframework.gen.spec.definition.EntityCreateApiDef
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EntityFieldDef
import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.InlineEditDtoDef
import org.maiaframework.gen.spec.definition.ManyToManyEntityDef
import org.maiaframework.gen.spec.definition.ModelDefinitionException
import org.maiaframework.gen.spec.definition.lang.BooleanFieldType
import org.maiaframework.gen.spec.definition.lang.BooleanTypeFieldType
import org.maiaframework.gen.spec.definition.lang.BooleanValueClassFieldType
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.DataClassFieldType
import org.maiaframework.gen.spec.definition.lang.UuidFieldType
import org.maiaframework.gen.spec.definition.lang.DoubleFieldType
import org.maiaframework.gen.spec.definition.lang.EnumFieldType
import org.maiaframework.gen.spec.definition.lang.EsDocFieldType
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import org.maiaframework.gen.spec.definition.lang.ForeignKeyFieldType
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

/** The name of the edit DTO parameter in the generated `update(editDto)` functions. */
private const val EDIT_DTO = "editDto"


class CrudServiceRenderer(
    private val entityDef: EntityDef,
    private val applicationModelDef: ApplicationModelDef
) : AbstractKotlinRenderer(
    entityDef.crudServiceClassDef
) {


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


    private val primaryKeyEditDtoFieldNamesCsv = if (entityDef.hasCompositePrimaryKey) {
        val args = entityDef.primaryKeyClassFields.joinToString(", ") { "editDto.${it.classFieldName.value}" }
        "${entityDef.entityPkClassDef.uqcn}($args)"
    } else {
        entityDef.primaryKeyClassFields.joinToString(", ") { "editDto.${it.classFieldName.value}" }
    }


    init {

        addConstructorArg(ClassFieldDef.aClassField("entityRepo", this.entityDef.entityRepoFqcn).privat().build())
        addConstructorArg(ClassFieldDef.aClassField("maiaProblems", Fqcns.MAIA_PROBLEMS).privat().build())

        // An Entity with a Self-reference already has its own repo, as entityRepo.
        this.applicationModelDef.entitiesThatReference(this.entityDef).filter { it != this.entityDef }.forEach { referencingEntityDef ->
            addConstructorArg(ClassFieldDef.aClassField(referencingEntityDef.entityRepoFqcn.uqcn.firstToLower(), referencingEntityDef.entityRepoFqcn).privat().build())
        }

        this.entityDef.validatorUniqueIndexDefs.forEach { index ->
            addConstructorArg(ClassFieldDef.aClassField(this.entityDef.uniqueLookupFieldName(index), this.entityDef.uniqueLookupClassDef(index).fqcn).privat().build())
        }

        this.entityDef.validatorForeignKeyFieldDefs.forEach { field ->
            addConstructorArg(ClassFieldDef.aClassField(this.entityDef.foreignKeyExistsLookupFieldName(field), this.entityDef.foreignKeyExistsLookupClassDef(field).fqcn).privat().build())
        }

        if (this.entityDef.crudDef.withCrudListener.value) {
            addConstructorArg(ClassFieldDef.aClassField(this.entityDef.crudNotifierClassDef.uqcn.firstToLower(), this.entityDef.crudNotifierClassDef.fqcn).privat().build())
        }

        this.entityDef.primaryKeyClassFields.forEach { addImportFor(it.fieldType) }

    }


    override fun renderPreClassFields() {

        `render the logger class field`()
        `render the entityValidator class field`()

    }


    private fun `render the entityValidator class field`() {

        if (this.entityDef.hasEntityValidator) {

            val lookupNames = this.entityDef.validatorUniqueIndexDefs.map { this.entityDef.uniqueLookupFieldName(it) } +
                    this.entityDef.validatorForeignKeyFieldDefs.map { this.entityDef.foreignKeyExistsLookupFieldName(it) }

            blankLine()
            blankLine()

            when (lookupNames.size) {
                0 -> appendLine("    private val entityValidator = ${this.entityDef.entityValidatorClassDef.uqcn}()")
                1 -> appendLine("    private val entityValidator = ${this.entityDef.entityValidatorClassDef.uqcn}(${lookupNames.first()} = ${lookupNames.first()})")
                else -> {
                    appendLine("    private val entityValidator = ${this.entityDef.entityValidatorClassDef.uqcn}(")

                    lookupNames.forEach { lookupName ->
                        appendLine("        $lookupName = $lookupName,")
                    }

                    appendLine("    )")

                }

            }

        }

    }


    override fun renderFunctions() {

        `render create by DTO`()
        `render the create function`()
        `render the update by entity function`()
        `render private create join functions`()
        `render existsBy functions for unique indexes`()
        `render the fetchForEdit function`()
        `render the update function`()
        `render private join reconciliation functions`()
        `render the inline update functions`()
        `render the setFields function`()
        `render the delete function`()

    }


    private fun `render create by DTO`() {

        val createApiDef = this.entityDef.entityCrudApiDef?.createApiDef ?: return

        blankLine()
        blankLine()
        appendTransactional()
        appendPreAuthorize(createApiDef.crudApiDef.authorityDef)
        appendLine("    fun create(createDto: ${createApiDef.requestDtoDef.uqcn}): ${this.entityDef.entityUqcn} {")

        if (this.entityDef.hasCreatedByIdField || this.entityDef.hasCreatedByUsernameField) {

            addImportFor(Fqcns.MAIA_CURRENT_USER_HOLDER)

            blankLine()
            appendLine("        val currentUser = CurrentUserHolder.currentUser")
            blankLine()
            appendLine($$"        logger.info(\"BEGIN: create $${this.entityDef.entityBaseName}. createdBy=${currentUser.username}, dto=$createDto\")")

        } else {

            blankLine()
            appendLine($$"        logger.info(\"BEGIN: create $${this.entityDef.entityBaseName}. dto=$createDto\")")

        }

        val currentUserOrBlank = if (this.entityDef.hasCreatedByIdField || this.entityDef.hasLastModifiedByIdField) {
            ", currentUser"
        } else {
            ""
        }

        if (this.entityDef.hasEntityValidator) {
            `render the structure check`("createDto")
        }

        blankLine()
        appendLine("        val entity: ${this.entityDef.entityUqcn} = buildEntity(createDto${currentUserOrBlank})")
        blankLine()

        if (createApiDef.entityDef.manyToManyAssociations.isNotEmpty()) {

            appendLine("        create(entity)")

            createApiDef.entityDef.manyToManyAssociations.forEach { manyToManyEntityDef ->

                val otherSide = manyToManyEntityDef.otherSideFrom(this.entityDef)
                val otherSideFieldName = otherSide.fieldName
                val createHelperName = "`create $otherSideFieldName joins`"

                blankLine()
                appendLine("        $createHelperName(createDto, entity)")

            }

            blankLine()
            appendLine("        return entity")

        } else {

            appendLine("        return create(entity)")

        }

        blankLine()
        appendLine("    }")

        `render the buildEntity function`(createApiDef)

    }


    private fun `render the create function`() {

        blankLine()
        blankLine()
        appendTransactional()
        appendLine("    fun create(entity: ${this.entityDef.entityUqcn}): ${this.entityDef.entityUqcn} {")
        blankLine()

        if (this.entityDef.hasEntityValidator) {
            appendLine("        this.entityValidator.validate(entity).throwIfInvalid()")
            blankLine()
        }

        appendLine("        this.entityRepo.insert(entity)")

        if (this.entityDef.crudDef.withCrudListener.value) {

            appendLine("        this.${this.entityDef.crudNotifierClassDef.uqcn.firstToLower()}.onEntityCreated(entity)")

        }

        appendLine("        return entity")
        blankLine()
        appendLine("    }")

    }


    /**
     * An Entity with the Entity validator gets `update(entity)`, mirroring `create(entity)`. It overlays the modifiable
     * fields of the passed Entity onto the stored one, validates that merged Entity, then persists through
     * `setFields` so listeners are notified. The passed Entity's version is the optimistic locking version.
     */
    private fun `render the update by entity function`() {

        if (!this.entityDef.hasEntityValidator || this.entityDef.hasNoModifiableFields()) {
            return
        }

        val modifiableFields = this.entityDef.allFieldsForEntityUpdaters.map { it.classFieldName.value }

        val primaryKeyArgs = this.entityDef.primaryKeyClassFields.joinToString(", ") { "entity.${it.classFieldName.value}" }
        val primaryKeyExpression = if (this.entityDef.hasCompositePrimaryKey) {
            "${this.entityDef.entityPkClassDef.uqcn}($primaryKeyArgs)"
        } else {
            primaryKeyArgs
        }

        blankLine()
        blankLine()
        appendTransactional()
        appendLine("    fun update(entity: ${this.entityDef.entityUqcn}) {")

        `render validation of the updated entity`(modifiableFields, primaryKeyExpression, "entity")

        val updaterName = "${this.entityDef.entityBaseName}EntityUpdater"
        if (this.entityDef.versioned.value) {
            appendLine("        val updater = $updaterName.forPrimaryKey($primaryKeyExpression, entity.version) {")
        } else {
            appendLine("        val updater = $updaterName.forPrimaryKey($primaryKeyExpression) {")
        }

        modifiableFields.forEach { name -> appendLine("            $name(entity.$name)") }

        appendLine("        }")
        blankLine()
        appendLine("        setFields(updater)")
        blankLine()
        appendLine("    }")

    }


    private fun `render private create join functions`() {

        val createApiDef = this.entityDef.entityCrudApiDef?.createApiDef ?: return

        createApiDef.entityDef.manyToManyAssociations.forEach { manyToManyEntityDef ->

            val otherSide = manyToManyEntityDef.otherSideFrom(this.entityDef)
            val thisSideEntityIdFieldName = manyToManyEntityDef.idFieldName(this.entityDef)
            val otherSideFieldName = otherSide.fieldName
            val joinEntityClass = manyToManyEntityDef.entityDef.entityUqcn
            addImportFor(manyToManyEntityDef.entityDef.entityFqcn)
            val joinRepoFieldName = manyToManyEntityDef.entityDef.entityRepoFqcn.uqcn.firstToLower()
            val createHelperName = "`create $otherSideFieldName joins`"

            blankLine()
            blankLine()
            appendLine("    private fun $createHelperName(")
            appendLine("        createDto: ${createApiDef.requestDtoDef.uqcn},")
            appendLine("        entity: ${this.entityDef.entityUqcn}")
            appendLine("    ) {")
            blankLine()

            if (manyToManyEntityDef.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP) {

                val isSystemManaged = manyToManyEntityDef.entityDef.effectiveRangeDef?.managedBy == EffectiveRangeManagedBy.SYSTEM
                if (isSystemManaged) addImportFor<Instant>()
                val joinDtoFieldName = "${otherSideFieldName}Entities"
                val effectiveFromValue = if (isSystemManaged) "this.${joinRepoFieldName}.currentDbTimestamp()" else "joinDto.effectiveFrom"
                val effectiveToValue = if (isSystemManaged) "null" else "joinDto.effectiveTo"
                val extraArgs = manyToManyEntityDef.entityDef.allFieldsRequiredInCreateRequest
                    .asSequence()
                    .filterNot { it.classFieldDef.classFieldName.value == thisSideEntityIdFieldName }
                    .filterNot { it.classFieldDef.classFieldName.value == otherSideFieldName }
                    .filterNot { it.classFieldDef.classFieldName.value == "effectiveFrom" }
                    .filterNot { it.classFieldDef.classFieldName.value == "effectiveTo" }
                    .onEach { addImportFor(it.classFieldDef.fieldType) }
                    .map { it.classFieldDef.classFieldName.value to "joinDto.${it.classFieldDef.classFieldName.value}" }
                    .toList()

                appendLine("        createDto.${joinDtoFieldName}.forEach { joinDto ->")
                appendLine("            this.${joinRepoFieldName}.insert(")
                appendLine("                ${joinEntityClass}.newInstance(")
                renderNewInstanceArgsMultiLine(
                    indentSize = 20,
                    listOf(
                        "effectiveFrom" to effectiveFromValue,
                        "effectiveTo" to effectiveToValue,
                        thisSideEntityIdFieldName to "entity.id",
                        otherSideFieldName to "joinDto.${otherSideFieldName}EntityId"
                    ) + extraArgs + auditCreatedByArgs(manyToManyEntityDef.entityDef)
                )
                appendLine("                )")
                appendLine("            )")
                appendLine("        }")

            } else {

                val otherSideDtoFieldName = "${otherSideFieldName}EntityIds"

                appendLine("        createDto.${otherSideDtoFieldName}.forEach { $otherSideFieldName ->")
                appendLine("            this.${joinRepoFieldName}.insert(")
                appendLine("                ${joinEntityClass}.newInstance(")
                renderNewInstanceArgsMultiLine(
                    indentSize = 20,
                    listOf(
                        thisSideEntityIdFieldName to "entity.id",
                        otherSideFieldName to otherSideFieldName
                    ) + simpleJoinExtraArgs(manyToManyEntityDef, thisSideEntityIdFieldName, otherSideFieldName) + auditCreatedByArgs(manyToManyEntityDef.entityDef)
                )
                appendLine("                )")
                appendLine("            )")
                appendLine("        }")

            }

            blankLine()
            appendLine("    }")

        }

    }


    private fun `render the buildEntity function`(apiDef: EntityCreateApiDef) {

        addImportFor<Instant>()

        if (this.entityDef.hasCreatedByIdField || this.entityDef.hasLastModifiedByIdField) {

            addImportFor(Fqcns.MAIA_USER_DETAILS)

            append("""
                |
                |
                |    private fun buildEntity(
                |        createDto: ${apiDef.requestDtoDef.uqcn},
                |        currentUser: MaiaUserDetails
                |    ): ${this.entityDef.entityUqcn} {
                |
                |""".trimMargin()
            )

        } else {

            append("""
                |
                |
                |    private fun buildEntity(createDto: ${apiDef.requestDtoDef.uqcn}): ${this.entityDef.entityUqcn} {
                |
                |""".trimMargin()
            )

        }

        this.entityDef.allFieldsRequiredInCreateRequest.forEach { field ->

            addImportFor(field.classFieldDef.fieldType)

            if (field.isDerived.value) {

                val derivedFieldPlaceholder = derivedPlaceholderFor(field)
                appendLine("        val ${field.classFieldDef.classFieldName}: ${field.classFieldDef.unqualifiedToString} = $derivedFieldPlaceholder")

            } else {
                appendLine("        val ${field.classFieldDef.classFieldName}: ${field.classFieldDef.unqualifiedToString} = createDto.${field.classFieldDef.classFieldName}")
            }

        }

        if (this.entityDef.hasCreatedByIdField) {

            addImportFor(Fqcns.MAIA_CURRENT_USER_HOLDER)

            appendLine("        val createdBy = currentUser.userId")

        }

        if (this.entityDef.hasCreatedByUsernameField) {

            addImportFor(Fqcns.MAIA_CURRENT_USER_HOLDER)

            appendLine("        val createdByUsername = currentUser.username")

        }

        if (entityDef.hasSurrogatePrimaryKey) {
            addImportFor(Fqcns.JAVA_UTIL_UUID)
            addImportFor(Fqcns.MAIA_UUID_FACTORY)
            appendLine("        val id = UUIDFactory.newId()")
        }

        appendLine("        val createdTimestamp = Instant.now()")

        if (this.entityDef.hasLastModifiedByIdField) {
            appendLine("        val lastModifiedBy = currentUser.userId")
        }

        if (this.entityDef.hasLastModifiedByUsernameField) {
            appendLine("        val lastModifiedByUsername = currentUser.username")
        }

        if (this.entityDef.hasLastModifiedTimestampField) {
            appendLine("        val lastModifiedTimestamp = createdTimestamp")
        }

        if (this.entityDef.hasLifecycleStateField) {
            addImportFor(Fqcns.MAIA_LIFECYCLE_STATE)
            appendLine("        val lifecycleState = LifecycleState.ACTIVE")
        }

        if (this.entityDef.hasVersionField) {
            appendLine("        val version = 1L")
        }

        val args = this.entityDef.allClassFieldsSorted.map { it.classFieldName.value }

        blankLine()
        appendLine("        return ${this.entityDef.entityUqcn}(")
        renderStrings(args, indent = 12)
        newLine()
        appendLine("        )")
        blankLine()
        appendLine("    }")

    }


    private fun derivedPlaceholderFor(entityFieldDef: EntityFieldDef): String {

        return when (entityFieldDef.fieldType) {
            is BooleanFieldType -> TODO("YAGNI?")
            is BooleanTypeFieldType -> TODO("YAGNI?")
            is BooleanValueClassFieldType -> TODO("YAGNI?")
            is DataClassFieldType -> TODO("YAGNI?")
            is DoubleFieldType -> TODO("YAGNI?")
            is EnumFieldType -> TODO("YAGNI?")
            is EsDocFieldType -> TODO("YAGNI?")
            is ForeignKeyFieldType -> TODO("YAGNI?")
            is FqcnFieldType -> TODO("YAGNI?")
            is JoinFetchDtoFieldType -> TODO("YAGNI?")
            is EntityRefFieldType -> TODO("YAGNI?")
            is InstantFieldType -> TODO("YAGNI?")
            is IntFieldType -> TODO("YAGNI?")
            is BigDecimalFieldType -> TODO("YAGNI?")
            is IntTypeFieldType -> TODO("YAGNI?")
            is IntValueClassFieldType -> TODO("YAGNI?")
            is ListFieldType -> TODO("YAGNI?")
            is LocalDateFieldType -> TODO("YAGNI?")
            is LongFieldType -> TODO("YAGNI?")
            is LongTypeFieldType -> TODO("YAGNI?")
            is MapFieldType -> TODO("YAGNI?")
            is ObjectIdFieldType -> TODO("YAGNI?")
            is PeriodFieldType -> TODO("YAGNI?")
            is RequestDtoFieldType -> TODO("YAGNI?")
            is SetFieldType -> TODO("YAGNI?")
            is SimpleResponseDtoFieldType -> TODO("YAGNI?")
            is StringFieldType -> "\"DERIVED\""
            is StringTypeFieldType -> "\"DERIVED\""
            is StringValueClassFieldType -> TODO("YAGNI?")
            is UrlFieldType -> TODO("YAGNI?")
            is UuidFieldType -> TODO("YAGNI?")
        }

    }


    private fun `render existsBy functions for unique indexes`() {

        this.entityDef.uniqueIndexDefs.filter { it.withExistsEndpoint }.forEach { renderExistsByForUniqueIndex(it) }

    }


    private fun renderExistsByForUniqueIndex(databaseIndexDef: DatabaseIndexDef) {

        databaseIndexDef.indexDef.classFieldDefs.forEach { fieldDef -> addImportFor(fieldDef.fieldType)}

        val functionName = databaseIndexDef.existsByFunctionName
        val fieldNameAndTypesCsv = databaseIndexDef.indexDef.entityFieldDefs.joinToString(", ") {
            "${it.classFieldName}: ${it.fieldType.unqualifiedToString}" + if (databaseIndexDef.indexDef.matchesNull(it)) "?" else ""
        }
        val fieldNamesCsv = databaseIndexDef.indexDef.classFieldDefs.map { it.classFieldName }.joinToString(", ")

        blankLine()
        blankLine()
        appendTransactional(readOnly = true)
        appendLine("    fun $functionName($fieldNameAndTypesCsv): Boolean {")
        blankLine()
        if (this.entityDef.validatorUniqueIndexDefs.any { it.indexDef.indexName == databaseIndexDef.indexDef.indexName }) {
            appendLine("        return this.${this.entityDef.uniqueLookupFieldName(databaseIndexDef)}.${this.entityDef.uniqueLookupFunctionName(databaseIndexDef)}(${fieldNamesCsv}, null)")
        } else {
            appendLine("        return this.entityRepo.$functionName(${fieldNamesCsv})")
        }
        blankLine()
        appendLine("    }")

    }


    private fun `render the fetchForEdit function`() {

        val fetchForEditDtoDef = this.entityDef.fetchForEditDtoDef
            ?: return

        addImportFor(fetchForEditDtoDef.dtoDef.fqcn)

        blankLine()
        blankLine()
        appendTransactional(readOnly = true)
        appendLine("    fun fetchForEdit($primaryKeyFieldNamesAndTypesCsv): ${entityDef.fetchForEditDtoFqcn.uqcn} {")
        blankLine()
        appendLine("        return this.entityRepo.fetchForEdit($primaryKeyFieldNamesCsv)")
        blankLine()
        appendLine("    }")

    }


    private fun `render the update function`() {

        val apiDef = this.entityDef.entityCrudApiDef?.updateApiDef
            ?: return

        addImportFor(Fqcns.MAIA_CURRENT_USER_HOLDER)
        apiDef.requestDtoDef.let { dtoDef ->

            blankLine()
            blankLine()
            appendTransactional()
            appendPreAuthorize(apiDef.crudApiDef.authorityDef)
            appendLine("    fun update(editDto: ${dtoDef.uqcn}) {")

            if (this.entityDef.hasEntityValidator) {
                `render the structure check`(EDIT_DTO)
            }

            blankLine()

            this.entityDef.primaryKeyClassFields.forEach { field ->
                appendLine("        val ${field.classFieldName.value} = editDto.${field.classFieldName.value}")
            }

            if (this.entityDef.hasCompositePrimaryKey) {
                val pkConstructorArgs = entityDef.primaryKeyClassFields.joinToString(", ") { it.classFieldName.value }
                appendLine("        val primaryKey = ${entityDef.entityPkClassDef.uqcn}($pkConstructorArgs)")
            }

            if (this.entityDef.hasEntityValidator) {

                val overridden = dtoDef.classFieldDefs
                    .filterNot { entityDef.isPrimaryKey(it.classFieldName) }
                    .filterNot { it.isVersionField }
                    .map { it.classFieldName.value }

                `render validation of the updated entity`(overridden, primaryKeyFieldNamesCsv)

            }

            if (this.entityDef.versioned.value) {

                appendLine("        val version = editDto.version")
                appendLine("        val updater = ${this.entityDef.entityBaseName}EntityUpdater.forPrimaryKey($primaryKeyFieldNamesCsv, version) {")

            } else {
                appendLine("        val updater = ${this.entityDef.entityBaseName}EntityUpdater.forPrimaryKey($primaryKeyFieldNamesCsv) {")
            }

            val manyToManyFieldNames = apiDef.entityDef.manyToManyAssociations.map { m2m ->
                val otherSide = m2m.otherSideFrom(this.entityDef)
                if (m2m.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP) "${otherSide.fieldName}Entities"
                else "${otherSide.fieldName}EntityIds"
            }.toSortedSet()

            dtoDef.classFieldDefs
                .filterNot { entityDef.isPrimaryKey(it.classFieldName) }
                .filterNot { it.isVersionField }
                .filterNot { it.classFieldName.value in manyToManyFieldNames }
                .forEach { field -> appendLine("            ${field.classFieldName}(editDto.${field.classFieldName})") }

            if (this.entityDef.hasLastModifiedByIdField) {
                addImportFor(Fqcns.MAIA_CURRENT_USER_HOLDER)
                appendLine("            lastModifiedBy(CurrentUserHolder.userId)")
            }

            if (this.entityDef.hasLastModifiedTimestampField) {
                addImportFor<Instant>()
                appendLine("            lastModifiedTimestamp(Instant.now())")
            }

            appendLine("        }")
            blankLine()
            appendLine("        setFields(updater)")

        }

        apiDef.entityDef.manyToManyAssociations.forEach { manyToManyEntityDef ->

            val otherSide = manyToManyEntityDef.otherSideFrom(this.entityDef)
            val otherSideFieldName = otherSide.fieldName
            val joinEntityClass = manyToManyEntityDef.entityDef.entityUqcn
            val joinNamePrefix = joinEntityClass.value.removeSuffix("Entity").replaceFirstChar { it.lowercaseChar() }

            if (manyToManyEntityDef.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP && manyToManyEntityDef.entityDef.isDeletable) {

                val otherSideDtoFieldName = "${otherSideFieldName}Entities"
                append("""
                    |
                    |        `reconcile $joinNamePrefix joins`(id, editDto.${otherSideDtoFieldName})
                    |""".trimMargin())

            } else if (manyToManyEntityDef.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP) {

                val otherSideDtoFieldName = "${otherSideFieldName}Entities"
                val thisSideFieldName = manyToManyEntityDef.idFieldName(this.entityDef)
                val thisSideFieldNameCapitalized = thisSideFieldName.replaceFirstChar { it.uppercaseChar() }
                appendLine("        //this.${joinEntityClass.value.replaceFirstChar { it.lowercaseChar() }}Repo.findBy${thisSideFieldNameCapitalized}(id).forEach { join ->")
                appendLine("        //    this.${joinEntityClass.value.replaceFirstChar { it.lowercaseChar() }}Repo.deleteByPrimaryKey(join.id)")
                appendLine("        //}")
                blankLine()
                appendLine("        //val new${joinNamePrefix}Joins = editDto.${otherSideDtoFieldName}.map { joinDto ->")
                appendLine("        //    ${joinEntityClass}.newInstance(${newInstanceArgsSingleLine("effectiveFrom" to "joinDto.effectiveFrom", "effectiveTo" to "joinDto.effectiveTo", thisSideFieldName to "id", otherSideFieldName to "joinDto.${otherSideFieldName}EntityId")})")
                appendLine("        //}")
                appendLine("        //this.${joinEntityClass.value.replaceFirstChar { it.lowercaseChar() }}Repo.bulkInsert(new${joinNamePrefix}Joins)")

            } else {

                append("""
                    |
                    |        `reconcile $joinNamePrefix joins`(id, editDto.${"${otherSideFieldName}EntityIds"})
                    |""".trimMargin())

            }

        }

        blankLine()
        appendLine("    }")

    }


    private fun `render private join reconciliation functions`() {

        val apiDef = this.entityDef.entityCrudApiDef?.updateApiDef
            ?: return

        apiDef.entityDef.manyToManyAssociations.forEach { manyToManyEntityDef ->

            val otherSide = manyToManyEntityDef.otherSideFrom(this.entityDef)
            val thisSideFieldName = manyToManyEntityDef.idFieldName(this.entityDef)
            val otherSideFieldName = otherSide.fieldName
            val thisSideFieldNameCapitalized = thisSideFieldName.replaceFirstChar { it.uppercaseChar() }
            val joinEntityClass = manyToManyEntityDef.entityDef.entityUqcn
            val joinRepoFieldName = manyToManyEntityDef.entityDef.entityRepoFqcn.uqcn.firstToLower()
            val joinNamePrefix = joinEntityClass.value.removeSuffix("Entity").replaceFirstChar { it.lowercaseChar() }

            if (manyToManyEntityDef.entityDef.effectiveRangeDef?.dateType == EffectiveRangeDateType.TIMESTAMP && manyToManyEntityDef.entityDef.isDeletable) {

                val isSystemManaged = manyToManyEntityDef.entityDef.effectiveRangeDef?.managedBy == EffectiveRangeManagedBy.SYSTEM
                val findByMethodName = if (isSystemManaged) "findEffectiveBy${thisSideFieldNameCapitalized}" else "findBy${thisSideFieldNameCapitalized}"
                val effectiveFromValue = if (isSystemManaged) "this.${joinRepoFieldName}.currentDbTimestamp()" else "joinDto.effectiveFrom"
                val effectiveToValue = if (isSystemManaged) "null" else "joinDto.effectiveTo"

                // findEffectiveBy returns a single nullable entity (not a List) when hasSingleEffectiveRecord is set.
                val existingByIdExpression = if (isSystemManaged && manyToManyEntityDef.entityDef.hasSingleEffectiveRecord.value) {
                    "this.${joinRepoFieldName}.${findByMethodName}(id)?.let { mapOf(it.id to it) } ?: emptyMap()"
                } else {
                    "this.${joinRepoFieldName}.${findByMethodName}(id).associateBy { it.id }"
                }

                val joinDtoDef = apiDef.timestampedJoinRequestDtosByAssociation[manyToManyEntityDef]!!
                addImportFor(joinDtoDef.fqcn)
                addImportFor(Fqcns.JAVA_UTIL_UUID)
                addImportFor(manyToManyEntityDef.entityDef.entityFqcn)
                if (isSystemManaged) addImportFor<Instant>()

                val extraReconcileArgs = manyToManyEntityDef.entityDef.allFieldsRequiredInCreateRequest
                    .asSequence()
                    .filterNot { it.classFieldDef.classFieldName.value == thisSideFieldName }
                    .filterNot { it.classFieldDef.classFieldName.value == otherSideFieldName }
                    .filterNot { it.classFieldDef.classFieldName.value == "effectiveFrom" }
                    .filterNot { it.classFieldDef.classFieldName.value == "effectiveTo" }
                    .onEach { addImportFor(it.classFieldDef.fieldType) }
                    .map { it.classFieldDef.classFieldName.value to "joinDto.${it.classFieldDef.classFieldName.value}" }
                    .toList()

                val newInstanceArgs = listOf(
                    "effectiveFrom" to effectiveFromValue,
                    "effectiveTo" to effectiveToValue,
                    thisSideFieldName to "id",
                    otherSideFieldName to "joinDto.${otherSideFieldName}EntityId"
                ) + extraReconcileArgs + auditCreatedByArgs(manyToManyEntityDef.entityDef)

                if (isSystemManaged) {

                    val joinNamePrefixLower = joinNamePrefix.replaceFirstChar { it.lowercaseChar() }
                    val closeRemovedMethodName = "close effectiveRange on removed $joinNamePrefixLower entities"
                    val hasExtraFields = extraReconcileArgs.isNotEmpty()
                    val closeModifiedMethodName = "close effectiveRange on modified $joinNamePrefixLower entities"
                    val insertMethodName = if (hasExtraFields) "insert added and replaced $joinNamePrefixLower entities" else "insert added $joinNamePrefixLower entities"

                    if (hasExtraFields) {
                        append("""
                            |
                            |
                            |    private fun `reconcile $joinNamePrefix joins`(
                            |        id: UUID,
                            |        submitted: List<${joinDtoDef.uqcn}>
                            |    ) {
                            |
                            |        `$closeRemovedMethodName`(id, submitted)
                            |
                            |        val modifiedDtos = `$closeModifiedMethodName`(id, submitted)
                            |
                            |        `$insertMethodName`(id, submitted, modifiedDtos)
                            |
                            |    }
                            |""".trimMargin())
                    } else {
                        append("""
                            |
                            |
                            |    private fun `reconcile $joinNamePrefix joins`(
                            |        id: UUID,
                            |        submitted: List<${joinDtoDef.uqcn}>
                            |    ) {
                            |
                            |        `$closeRemovedMethodName`(id, submitted)
                            |
                            |        `$insertMethodName`(id, submitted)
                            |
                            |    }
                            |""".trimMargin())
                    }

                    append("""
                        |
                        |
                        |    private fun `$closeRemovedMethodName`(
                        |        id: UUID,
                        |        submitted: List<${joinDtoDef.uqcn}>
                        |    ) {
                        |
                        |        val existingById = $existingByIdExpression
                        |        val submittedIds = submitted.mapNotNull { it.id }.toSet()
                        |
                        |        existingById.keys.filterNot { it in submittedIds }.forEach {
                        |            this.${joinRepoFieldName}.closeEffectiveRange(it)
                        |        }
                        |
                        |    }
                        |""".trimMargin())

                    if (hasExtraFields) {
                        val changeDetection = extraReconcileArgs.joinToString(" ||\n            ") { (fieldName, _) -> "existing.$fieldName != joinDto.$fieldName" }
                        append("""
                            |
                            |
                            |    private fun `$closeModifiedMethodName`(
                            |        id: UUID,
                            |        submitted: List<${joinDtoDef.uqcn}>
                            |    ): List<${joinDtoDef.uqcn}> {
                            |
                            |        val existingById = $existingByIdExpression
                            |
                            |        return submitted.filter { it.id != null }.filter { joinDto ->
                            |            val existing = existingById[joinDto.id!!]
                            |                ?: throw this.maiaProblems.joinRecordNotFound("$joinEntityClass")
                            |            $changeDetection
                            |        }.onEach { this.${joinRepoFieldName}.closeEffectiveRange(it.id!!) }
                            |
                            |    }
                            |""".trimMargin())
                    }

                    if (hasExtraFields) {
                        append("""
                            |
                            |
                            |    private fun `$insertMethodName`(
                            |        id: UUID,
                            |        submitted: List<${joinDtoDef.uqcn}>,
                            |        modifiedDtos: List<${joinDtoDef.uqcn}>
                            |    ) {
                            |
                            |        val newJoins = (submitted.filter { it.id == null } + modifiedDtos).map { joinDto ->
                            |            ${joinEntityClass}.newInstance(
                            |""".trimMargin())
                    } else {
                        append("""
                            |
                            |
                            |    private fun `$insertMethodName`(
                            |        id: UUID,
                            |        submitted: List<${joinDtoDef.uqcn}>
                            |    ) {
                            |
                            |        val newJoins = submitted.filter { it.id == null }.map { joinDto ->
                            |            ${joinEntityClass}.newInstance(
                            |""".trimMargin())
                    }

                    renderNewInstanceArgsMultiLine(indentSize = 16, newInstanceArgs)

                    append("""
                        |            )
                        |        }
                        |
                        |        this.${joinRepoFieldName}.bulkInsert(newJoins)
                        |
                        |    }
                        |""".trimMargin())

                } else {

                    append("""
                        |
                        |
                        |    private fun `reconcile $joinNamePrefix joins`(
                        |        id: UUID,
                        |        submitted: List<${joinDtoDef.uqcn}>
                        |    ) {
                        |
                        |        val existingById = this.${joinRepoFieldName}.${findByMethodName}(id).associateBy { it.id }
                        |        val submittedIds = submitted.mapNotNull { it.id }.toSet()
                        |
                        |        existingById.keys.filterNot { it in submittedIds }.forEach {
                        |            this.${joinRepoFieldName}.deleteByPrimaryKey(it)
                        |        }
                        |""".trimMargin())

                    append("""
                        |
                        |        val newJoins = submitted.filter { it.id == null }.map { joinDto ->
                        |            ${joinEntityClass}.newInstance(
                        |""".trimMargin())

                    renderNewInstanceArgsMultiLine(indentSize = 16, newInstanceArgs)

                    append("""
                        |            )
                        |        }
                        |
                        |        this.${joinRepoFieldName}.bulkInsert(newJoins)
                        |""".trimMargin())

                    append("""
                        |
                        |        submitted.filter { it.id != null }.forEach { joinDto ->
                        |            val joinId = joinDto.id!!
                        |            val existingJoin = existingById[joinId]
                        |                ?: throw this.maiaProblems.joinRecordNotFound("$joinEntityClass")
                        |
                        |            if (existingJoin.effectiveFrom != joinDto.effectiveFrom || existingJoin.effectiveTo != joinDto.effectiveTo) {
                        |                this.${joinRepoFieldName}.setFields(
                        |                    ${joinEntityClass}Updater.forPrimaryKey(joinId) {
                        |                        effectiveFrom(joinDto.effectiveFrom)
                        |                        effectiveTo(joinDto.effectiveTo)
                        |                    }
                        |                )
                        |            }
                        |        }
                        |""".trimMargin())

                    append("""
                        |
                        |    }
                        |""".trimMargin())

                }

            } else if (manyToManyEntityDef.entityDef.effectiveRangeDef?.dateType != EffectiveRangeDateType.TIMESTAMP) {

                addImportFor(Fqcns.JAVA_UTIL_UUID)
                addImportFor(manyToManyEntityDef.entityDef.entityFqcn)

                val otherSidePkFieldType = otherSide.entityDef.primaryKeyFields.first().classFieldDef.fieldType
                addImportFor(otherSidePkFieldType)

                val simpleReconcileNewInstanceArgs = (
                    listOf(thisSideFieldName to "id", otherSideFieldName to otherSideFieldName) +
                        simpleJoinExtraArgs(manyToManyEntityDef, thisSideFieldName, otherSideFieldName) +
                        auditCreatedByArgs(manyToManyEntityDef.entityDef)
                    ).toTypedArray()

                append("""
                    |
                    |
                    |    private fun `reconcile $joinNamePrefix joins`(
                    |        id: UUID,
                    |        submittedIds: List<${otherSidePkFieldType.unqualifiedToString}>
                    |    ) {
                    |
                    |        val existing = this.${joinRepoFieldName}.findBy${thisSideFieldNameCapitalized}(id)
                    |        val existingIds = existing.map { it.${otherSideFieldName} }.toSet()
                    |        val desiredIds = submittedIds.toSet()
                    |
                    |        existing.filter { it.${otherSideFieldName} !in desiredIds }.forEach {
                    |            this.${joinRepoFieldName}.deleteByPrimaryKey(it.id)
                    |        }
                    |
                    |        val newJoins = (desiredIds - existingIds).map { $otherSideFieldName ->
                    |            ${joinEntityClass}.newInstance(${newInstanceArgsSingleLine(*simpleReconcileNewInstanceArgs)})
                    |        }
                    |
                    |        this.${joinRepoFieldName}.bulkInsert(newJoins)
                    |
                    |    }
                    |""".trimMargin())

            }

        }

    }

    private fun `render the inline update functions`() {

        this.entityDef.entityCrudApiDef?.updateApiDef?.let { apiDef ->
            apiDef.inlineEditDtoDefs.forEach { `render inline update function`(it) }
        }

    }


    /** The lookups the Entity validator needs, passed by name from the service's own constructor parameters. */
    private fun `entity validator constructor arguments`(): String {

        val lookupNames = this.entityDef.validatorUniqueIndexDefs.map { this.entityDef.uniqueLookupFieldName(it) } +
            this.entityDef.validatorForeignKeyFieldDefs.map { this.entityDef.foreignKeyExistsLookupFieldName(it) }

        return lookupNames.joinToString(", ") { "$it = $it" }

    }


    /**
     * The request DTO is checked first. When it is structurally invalid there is no Entity to validate, so the
     * exception is thrown straight away and the Entity stage is skipped.
     */
    private fun `render the structure check`(dtoName: String) {

        blankLine()
        appendLine("        $dtoName.validateStructure().throwIfInvalid()")

    }


    /**
     * The update path builds an updater rather than an Entity, so to run the Entity validator we load the stored
     * Entity and overlay the values from [overrideSource] (the edit DTO of `update(editDto)`, or the passed Entity
     * of `update(entity)`), then validate that candidate before anything is written.
     */
    private fun `render validation of the updated entity`(
        overriddenFieldNames: Collection<String>,
        primaryKeyArgs: String,
        overrideSource: String = EDIT_DTO
    ) {

        val overridden = overriddenFieldNames.toSet()
        val args = this.entityDef.allClassFieldsSorted.map { it.classFieldName.value }
            .joinToString(",\n") { name ->
                val source = if (name in overridden) overrideSource else "existing"
                "                $name = $source.$name"
            }

        blankLine()
        appendLine("        val existing = this.entityRepo.findByPrimaryKeyOrNull($primaryKeyArgs)")
        appendLine("            ?: throw this.maiaProblems.recordNotFound(\"${this.entityDef.entityBaseName}\")")
        `render the stale version check`(overrideSource)
        blankLine()
        appendLine("        this.entityValidator.validate(")
        appendLine("            ${this.entityDef.entityUqcn}(")
        appendLine(args)
        appendLine("            )")
        appendLine("        ).throwIfInvalid()")
        blankLine()

    }


    /**
     * A versioned Entity with an Entity validator already has the stored row in hand, so a Stale version is refused
     * here, before validation, rather than after validating state the client never saw. [versionSource] is the edit
     * DTO of `update(editDto)` or the passed Entity of `update(entity)`. The database lock still
     * guards writes that race the read.
     */
    private fun `render the stale version check`(versionSource: String = EDIT_DTO) {

        if (!this.entityDef.versioned.value) return

        addImportFor(Fqcns.MAIA_JDBC_OPTIMISTIC_LOCKING_EXCEPTION)

        val primaryKeyExpression = this.entityDef.primaryKeyClassFields.joinToString(", ", "mapOf(", ")") { "\"${it.classFieldName.value}\" to existing.${it.classFieldName.value}" }

        blankLine()
        appendLine("        if ($versionSource.version != existing.version) {")
        appendLine("            throw OptimisticLockingException(${this.entityDef.entityBaseName}EntityMeta.TABLE_NAME, $primaryKeyExpression, $versionSource.version)")
        appendLine("        }")

    }


    private fun `render inline update function`(dtoDef: InlineEditDtoDef) {

        addImportFor(Fqcns.MAIA_CURRENT_USER_HOLDER)

        val dtoUqcn = dtoDef.uqcn
        val fieldName = dtoDef.fieldDef.classFieldDef.classFieldName

        // TODO if the entity has a lastModifiedByUsername field

        blankLine()
        blankLine()
        appendTransactional()
        appendPreAuthorize(this.entityDef.entityCrudApiDef?.updateApiDef?.crudApiDef?.authorityDef)
        appendLine("    fun update${fieldName.firstToUpper()}(editDto: $dtoUqcn) {")
        blankLine()
        appendLine("        val currentUsername = CurrentUserHolder.currentUsername")
        blankLine()
        appendLine($$"        logger.info(\"BEGIN: update$${fieldName.firstToUpper()}. currentUsername=${currentUsername}, dto=$editDto\")")

        if (this.entityDef.hasEntityValidator) {
            `render the structure check`(EDIT_DTO)
            `render validation of the updated entity`(listOf(fieldName.value), primaryKeyEditDtoFieldNamesCsv)
        }

        if (this.entityDef.versioned.value) {

            blankLine()
            appendLine("        val version = editDto.version")
            blankLine()
            appendLine("        val updater = ${this.entityDef.entityBaseName}EntityUpdater.forPrimaryKey($primaryKeyEditDtoFieldNamesCsv, version) {")

        } else {

            blankLine()
            appendLine("        val updater = ${this.entityDef.entityBaseName}EntityUpdater.forPrimaryKey($primaryKeyEditDtoFieldNamesCsv) {")

        }

        appendLine("            $fieldName(editDto.$fieldName)")

        if (entityDef.hasLastModifiedByIdField) {
            addImportFor(Fqcns.MAIA_CURRENT_USER_HOLDER)
            appendLine("            lastModifiedBy(CurrentUserHolder.userId)")
        }

        if (entityDef.hasLastModifiedByUsernameField) {
            addImportFor(Fqcns.MAIA_CURRENT_USER_HOLDER)
            appendLine("            lastModifiedByUsername(CurrentUserHolder.currentUsername)")
        }

        if (entityDef.hasLastModifiedTimestampField) {
            addImportFor(FieldTypes.instant)
            appendLine("            lastModifiedTimestamp(Instant.now())")
        }

        appendLine("        }")
        blankLine()
        appendLine("        setFields(updater)")
        blankLine()
        appendLine("    }")

    }


    private fun `render the setFields function`() {

        if (this.entityDef.hasNoModifiableFields()) {
            return
        }

        // The repo's findByPrimaryKey functions take the PK class for a composite key, else the key field(s).
        val primaryKeyFieldNamesCsv = if (this.entityDef.hasCompositePrimaryKey) {
            "updater.primaryKey"
        } else {
            this.entityDef.primaryKeyClassFields.joinToString(", ") { "updater.${it.classFieldName.value}" }
        }


        blankLine()
        blankLine()
        appendTransactional()

        if (this.entityDef.crudDef.withCrudListener.value) {

            append("""    fun setFields(updater: ${this.entityDef.entityBaseName}EntityUpdater): Int {
                |
                |        val before = this.entityRepo.findByPrimaryKeyOrNull($primaryKeyFieldNamesCsv)
                |
                |        if (before != null) {
                |            this.${this.entityDef.crudNotifierClassDef.uqcn.firstToLower()}.onEntityBeforeUpdate(before)
                |        }
                |
                |        val count = this.entityRepo.setFields(updater)
                |
                |        if (count > 0 && before != null) {
                |            val after = this.entityRepo.findByPrimaryKey($primaryKeyFieldNamesCsv)
                |            this.${this.entityDef.crudNotifierClassDef.uqcn.firstToLower()}.onEntityUpdated(before, after)
                |        }
                |
                |        return count
                |
                |    }
                |""".trimMargin()
            )

        } else {

            append("""    fun setFields(updater: ${this.entityDef.entityBaseName}EntityUpdater): Int {
                |
                |        val count = this.entityRepo.setFields(updater)
                |        return count
                |        
                |    }
                |""".trimMargin()
            )

        }

    }


    private fun `render the delete function`() {

        if (this.entityDef.isNotDeletable) {
            return
        }

        blankLine()
        blankLine()
        appendTransactional()
        appendPreAuthorize(this.entityDef.entityCrudApiDef?.deleteApiDef?.crudApiDef?.authorityDef)
        appendLine("    fun delete($primaryKeyFieldNamesAndTypesCsv) {")

        val referencingEntities = this.applicationModelDef.entitiesThatReference(this.entityDef)

        appendDeleteChecks(
            referencedEntityDef = this.entityDef,
            referencingEntityDefs = referencingEntities,
            argsCsv = primaryKeyFieldNamesCsv,
            repoNameFor = { if (it == this.entityDef) "entityRepo" else it.entityRepoFqcn.uqcn.firstToLower() },
            statementWhenReferenced = { "throw this.maiaProblems.foreignKeyRecordsExist(\"${it.entityBaseName}\")" }
        )

        if (this.entityDef.crudDef.withCrudListener.value) {

            blankLine()
            appendLine("        val entityToDelete = this.entityRepo.findByPrimaryKeyOrNull($primaryKeyFieldNamesCsv)")
            appendLine("                ?: return")
            blankLine()
            appendLine("        this.${this.entityDef.crudNotifierClassDef.uqcn.firstToLower()}.onEntityBeforeDelete(entityToDelete)")

        }

        blankLine()
        appendLine("        this.entityRepo.deleteByPrimaryKey($primaryKeyFieldNamesCsv)")

        if (this.entityDef.crudDef.withCrudListener.value) {
            appendLine("        this.${this.entityDef.crudNotifierClassDef.uqcn.firstToLower()}.onEntityDeleted(entityToDelete)")
        }

        blankLine()
        appendLine("    }")

    }


    private fun appendPreAuthorize(authority: AuthorityDef?) {

        authority?.let {
            addImportFor(Fqcns.SPRING_SECURITY_PRE_AUTHORIZE)
            appendLine("    @PreAuthorize(\"hasAuthority('${it.name}')\")")
        }

    }


    private fun appendTransactional(readOnly: Boolean = false) {
        addImportFor(Fqcns.SPRING_TRANSACTIONAL)
        if (readOnly) {
            appendLine("    @Transactional(readOnly = true)")
        } else {
            appendLine("    @Transactional")
        }
    }


    private fun renderNewInstanceArgsMultiLine(
        indentSize: Int,
        args: List<Pair<String, String>>
    ) {

        val indent = " ".repeat(indentSize)

        val sortedArgs = args.sortedBy { it.first }

        sortedArgs.forEachIndexed { index, (name, value) ->
            val suffix = if (index < sortedArgs.lastIndex) "," else ""
            appendLine("$indent$name = $value$suffix")
        }

    }


    private fun renderNewInstanceArgsMultiLine(vararg args: Pair<String, String>) {

        renderNewInstanceArgsMultiLine(20, args.toList())

    }


    private fun newInstanceArgsSingleLine(vararg args: Pair<String, String>): String {

        return args.sortedBy { it.first }.joinToString(", ") { (name, value) -> "$name = $value" }

    }


    // allFieldsRequiredInCreateRequest excludes createdBy/createdByUsername since they come from the back end, not the caller.
    private fun auditCreatedByArgs(joinEntityDef: EntityDef): List<Pair<String, String>> {

        val args = mutableListOf<Pair<String, String>>()

        if (joinEntityDef.hasCreatedByIdField) {
            addImportFor(Fqcns.MAIA_CURRENT_USER_HOLDER)
            args.add("createdBy" to "CurrentUserHolder.userId")
        }

        if (joinEntityDef.hasCreatedByUsernameField) {
            addImportFor(Fqcns.MAIA_CURRENT_USER_HOLDER)
            args.add("createdByUsername" to "CurrentUserHolder.currentUsername")
        }

        return args

    }


    // Fields the join entity requires beyond the two FK sides, for the simple (non-timestamp) path where there's no per-item join DTO to source a value from.
    private fun simpleJoinExtraArgs(
        manyToManyEntityDef: ManyToManyEntityDef,
        thisSideFieldName: String,
        otherSideFieldName: String
    ): List<Pair<String, String>> {

        return manyToManyEntityDef.entityDef.allFieldsRequiredInCreateRequest
            .asSequence()
            .filterNot { it.classFieldDef.classFieldName.value == thisSideFieldName }
            .filterNot { it.classFieldDef.classFieldName.value == otherSideFieldName }
            .onEach { addImportFor(it.classFieldDef.fieldType) }
            .map { field ->
                val value = field.joinCreationDefaultValueExpression
                    ?: if (field.nullable) {
                        "null"
                    } else {
                        throw ModelDefinitionException(
                            "Field '${field.classFieldName}' on join entity '${manyToManyEntityDef.entityDef.entityBaseName}' is required but has no per-item source and no defaultValueForJoinCreation() configured in the spec."
                        )
                    }
                field.classFieldDef.classFieldName.value to value
            }
            .toList()

    }


}
