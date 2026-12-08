package org.maiaframework.gen.renderers

import java.util.UUID
import org.maiaframework.gen.spec.definition.CrudApiDef
import org.maiaframework.gen.spec.definition.EntityCrudApiDef
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.DatabaseIndexDef
import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.RequestDtoDef
import org.maiaframework.gen.spec.definition.InlineEditDtoDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField
import org.maiaframework.lang.text.StringFunctions

class CrudEndpointRenderer(
    private val entityCrudApiDef: EntityCrudApiDef
) : AbstractKotlinRenderer(
    entityCrudApiDef.entityDef.crudEndpointClassDef
) {


    private val entityDef: EntityDef = entityCrudApiDef.entityDef


    private val primaryKeyPathVariableParamsCsv = "@PathVariable ${ fieldNamesAndTypesCsv(entityDef.primaryKeyClassFields) }"


    private val primaryKeyFieldNames = fieldNamesCsv(this.entityDef.primaryKeyClassFields)


    init {

        val crudServiceFqcn = this.entityDef.crudDef.crudOperationDefs.customCrudServiceFqcn?.fqcn
            ?: this.entityDef.crudServiceClassDef.fqcn

        addConstructorArg(aClassField("crudService", crudServiceFqcn).build())

        this.entityDef.primaryKeyClassFields.forEach { addImportFor(it.fieldType) }

    }


    override fun renderFunctions() {

        `render function create`()
        `render existsBy for unique indexes`()
        `render function fetchForEdit`()
        `render function update`()
        `render inline endpoints`()
        `render function delete`()

    }


    private fun `render function create`() {

        val createApiDef = this.entityCrudApiDef.createApiDef ?: return

        addImportFor(Fqcns.SPRING_HTTP_STATUS)
        addImportFor(Fqcns.SPRING_POST_MAPPING)
        addImportFor(Fqcns.SPRING_REQUEST_BODY)
        addImportFor(Fqcns.SPRING_RESPONSE_STATUS)
        val createReturnsEntityRef = entityDef.createReturnsEntityRef

        if (createReturnsEntityRef) {
            addImportFor(entityDef.entityRefDef.refDtoFqcn)
        } else {
            addImportFor(Fqcns.MAIA_ENTITY_CREATED_RESPONSE_DTO)
        }

        val createDtoUqcn = createApiDef.requestDtoDef.uqcn

        val returnType = if (createReturnsEntityRef) entityDef.entityRefDef.dtoUqcn.toString() else "EntityCreatedResponseDto"

        blankLine()
        blankLine()
        appendLine("    @PostMapping(\"${createApiDef.endpointUrl}\")")
        appendLine("    @ResponseStatus(HttpStatus.CREATED)")
        appendPreAuthorize(createApiDef.crudApiDef)
        appendLine("    fun create(@RequestBody ${validAnnotation(createApiDef.requestDtoDef)}createDto: $createDtoUqcn): $returnType {")
        blankLine()
        appendLine("        val entity = this.crudService.create(createDto)")

        if (createReturnsEntityRef) {

            blankLine()
            appendLine("        return ${entityDef.entityRefDef.constructionFrom("entity", "        ")}")

        } else {

            if (entityDef.hasSurrogatePrimaryKey) {
                appendLine("        val id = entity.id.toString()")
                blankLine()
            } else {

                addImportRaw("java.net.URLEncoder.encode")
                val fieldCsv = entityDef.primaryKeyClassFields.joinToString(", ") { "entity.${it.classFieldName}" }
                appendLine("""        val id = listOf($fieldCsv).joinToString(":") { encode(it.toString(), "UTF-8") }""")
                blankLine()

            }

            appendLine("        return EntityCreatedResponseDto(id)")

        }

        blankLine()
        appendLine("    }")

    }


    private fun `render function fetchForEdit`() {

        val fetchForEditDtoDef = this.entityDef.fetchForEditDtoDef
            ?: return

        addImportFor(fetchForEditDtoDef.dtoDef.fqcn)

        if (entityDef.hasCompositePrimaryKey) {

            addImportFor(Fqcns.SPRING_GET_MAPPING)
            addImportFor(Fqcns.SPRING_PATH_VARIABLE)

            append("""
                |
                |
                |    @GetMapping("${fetchForEditDtoDef.endpointUrl}/{id}", produces = [MediaType.APPLICATION_JSON_VALUE])
                |    fun fetchForEdit(@PathVariable id: String): ${entityDef.fetchForEditDtoFqcn.uqcn} {
                |
                |        return this.crudService.fetchForEdit(${entityDef.entityPkClassDef.uqcn}.from(id))
                |
                |    }
                |""".trimMargin())

        } else {

            addImportFor(Fqcns.SPRING_GET_MAPPING)
            addImportFor(Fqcns.SPRING_PATH_VARIABLE)

            val urlSuffix = if (entityDef.hasSurrogatePrimaryKey) "/{id}" else ""

            append("""
                |
                |
                |    @GetMapping("${fetchForEditDtoDef.endpointUrl}$urlSuffix", produces = [MediaType.APPLICATION_JSON_VALUE])
                |    fun fetchForEdit($primaryKeyPathVariableParamsCsv): ${entityDef.fetchForEditDtoFqcn.uqcn} {
                |
                |        return this.crudService.fetchForEdit($primaryKeyFieldNames)
                |
                |    }
                |""".trimMargin())

        }



    }


    private fun `render function update`() {

        val apiDef = this.entityCrudApiDef.updateApiDef
            ?: return

        apiDef.requestDtoDef.let { dtoDef ->

            addImportFor(Fqcns.SPRING_PUT_MAPPING)
            addImportFor(Fqcns.SPRING_REQUEST_BODY)
            addImportFor(Fqcns.SPRING_MEDIA_TYPE)

            blankLine()
            blankLine()
            appendLine("    @PutMapping(\"${apiDef.endpointUrl}\", produces = [MediaType.APPLICATION_JSON_VALUE])")
            appendPreAuthorize(apiDef.crudApiDef)
            appendLine("    fun update(@RequestBody ${validAnnotation(dtoDef)}editDto: ${dtoDef.uqcn}) {")
            blankLine()
            appendLine("        this.crudService.update(editDto)")
            blankLine()
            appendLine("    }")

        }

    }


    private fun `render function delete`() {

        val apiDef = this.entityCrudApiDef.deleteApiDef ?: return

        addImportFor(Fqcns.SPRING_DELETE_MAPPING)

        blankLine()
        blankLine()

        if (entityDef.hasCompositePrimaryKey) {

            addImportFor(Fqcns.SPRING_REQUEST_BODY)

            val deleteBaseUrl = apiDef.endpointUrl.trimEnd('/')

            appendLine("    @DeleteMapping(\"$deleteBaseUrl\")")
            appendPreAuthorize(apiDef.crudApiDef)
            appendLine("    fun deleteByPrimaryKey(@RequestBody pk: ${entityDef.entityPkClassDef.uqcn}) {")
            blankLine()
            appendLine("        this.crudService.delete(pk)")
            blankLine()
            appendLine("    }")

        } else {

            addImportFor(Fqcns.SPRING_PATH_VARIABLE)

            addImportFor<UUID>()

            appendLine("    @DeleteMapping(\"${apiDef.endpointUrl}{id}\")")
            appendPreAuthorize(apiDef.crudApiDef)
            appendLine("    fun deleteById(@PathVariable(\"id\") id: UUID) {")
            blankLine()
            appendLine("        this.crudService.delete(id)")
            blankLine()
            appendLine("    }")

        }

    }


    private fun `render inline endpoints`() {

        this.entityCrudApiDef.updateApiDef?.let { apiDef ->
            apiDef.inlineEditDtoDefs.forEach { `render inline endpoint`(it, apiDef.crudApiDef) }
        }

    }


    private fun `render inline endpoint`(dtoDef: InlineEditDtoDef, crudApiDef: CrudApiDef) {

        addImportFor(Fqcns.SPRING_MEDIA_TYPE)
        addImportFor(Fqcns.SPRING_PUT_MAPPING)
        addImportFor(Fqcns.SPRING_REQUEST_BODY)

        val dtoUqcn = dtoDef.uqcn
        val fieldName = dtoDef.fieldDef.classFieldDef.classFieldName
        val modulePath = this.entityDef.moduleName?.let { "${StringFunctions.toKebabCase(it.value)}/" } ?: ""

        blankLine()
        blankLine()
        appendLine("    @PutMapping(\"/api/$modulePath${this.entityDef.entityBaseName.toKebabCase()}/inline/${fieldName.toKebabCase()}\", produces = [MediaType.APPLICATION_JSON_VALUE])")
        appendPreAuthorize(crudApiDef)
        appendLine("    fun update${fieldName.firstToUpper()}(@RequestBody ${validAnnotation(dtoDef.requestDtoDef)}editDto: $dtoUqcn) {")
        blankLine()
        appendLine("        this.crudService.update${fieldName.firstToUpper()}(editDto)")
        blankLine()
        appendLine("    }")

    }


    /**
     * Request DTOs of an Entity with an Entity validator carry no Jakarta annotations, so `@Valid` is dropped; the
     * generated service calls the DTO's validateStructure() instead.
     */
    private fun validAnnotation(dtoDef: RequestDtoDef): String {

        if (!dtoDef.useJakartaValueConstraints) {
            return ""
        }

        addImportFor(Fqcns.JAKARTA_VALIDATION_VALID)
        return "@Valid "

    }


    private fun `render existsBy for unique indexes`() {

        this.entityDef.uniqueIndexDefs
            .filter { it.withExistsEndpoint }
            .forEach { renderExistsByForUniqueIndex(it) }

    }


    private fun renderExistsByForUniqueIndex(databaseIndexDef: DatabaseIndexDef) {

        addImportFor(Fqcns.SPRING_MEDIA_TYPE)
        addImportFor(Fqcns.SPRING_POST_MAPPING)
        addImportFor(Fqcns.SPRING_REQUEST_BODY)
        addImportFor(Fqcns.JAKARTA_VALIDATION_VALID)
        addImportFor(Fqcns.FORM_VALIDATION_RESPONSE_DTO)

        val dtoClassName = databaseIndexDef.asyncValidator.asyncValidationDtoName
        val url = databaseIndexDef.existsByUrl
        val functionName = databaseIndexDef.existsByFunctionName
        val fieldNames = databaseIndexDef.indexDef.classFieldDefs.map { it.classFieldName }

        blankLine()
        blankLine()
        appendLine("    @PostMapping(\"$url\", produces = [MediaType.APPLICATION_JSON_VALUE])")
        appendLine("    fun $functionName(@RequestBody @Valid dto: $dtoClassName): FormValidationResponseDto {")

        fieldNames.forEach { fieldName ->
            blankLine()
            appendLine("        val $fieldName = dto.$fieldName")
        }

        blankLine()
        appendLine("        val invalid = this.crudService.$functionName(${fieldNames.joinToString(", ")})")
        blankLine()
        appendLine("        val message = if (invalid) {")

        if (fieldNames.size == 1) {

            val classFieldDef = databaseIndexDef.indexDef.entityFieldDefs.first().classFieldDef
            val displayName = classFieldDef.displayName
                ?: throw RuntimeException("The '${classFieldDef.classFieldName}' field on database index ${databaseIndexDef.indexDef.indexName} does not have a display name.")

            appendLine("            \"This $displayName is already in use.\"")

        } else {
            appendLine("            \"A record already exists for the fields: ${databaseIndexDef.indexDef.entityFieldDefs.map { it.classFieldDef.displayName!! }.joinToString(", ")}.\"")
        }

        appendLine("        } else {")
        appendLine("            null")
        appendLine("        }")
        blankLine()
        appendLine("        return FormValidationResponseDto(invalid = invalid, message = message)")
        blankLine()
        appendLine("    }")

    }


    private fun appendPreAuthorize(crudApiDef: CrudApiDef) {

        crudApiDef.authorityDef?.let { authorityDef ->
            addImportFor(Fqcns.SPRING_SECURITY_PRE_AUTHORIZE)
            appendLine("    @PreAuthorize(\"hasAuthority('${authorityDef.name}')\")")
        }

    }


}
