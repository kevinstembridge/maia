package org.maiaframework.gen.spec.definition.builders

import org.maiaframework.gen.spec.definition.lang.UuidFieldType
import org.maiaframework.gen.spec.definition.DtoBaseName
import org.maiaframework.gen.spec.definition.EntityAndField
import org.maiaframework.gen.spec.definition.EntityBaseName
import org.maiaframework.gen.spec.definition.AuthorityDef
import org.maiaframework.gen.spec.definition.EntityDef
import org.maiaframework.gen.spec.definition.EsVersionSpec
import org.maiaframework.gen.spec.definition.FieldPath
import org.maiaframework.gen.spec.definition.HazelcastPopulationMode
import org.maiaframework.gen.spec.definition.HazelcastMapDef
import org.maiaframework.gen.spec.definition.JoinEntityDef
import org.maiaframework.gen.spec.definition.JoinType
import org.maiaframework.gen.spec.definition.ManyToManyEntityDef
import org.maiaframework.gen.spec.definition.ManyToManySearchableDtoFieldDef
import org.maiaframework.gen.spec.definition.ModuleName
import org.maiaframework.gen.spec.definition.ResponseDtoFieldDef
import org.maiaframework.gen.spec.definition.flags.SearchModelType
import org.maiaframework.gen.spec.definition.SearchableDtoDef
import org.maiaframework.gen.spec.definition.SearchableDtoFieldDef
import org.maiaframework.gen.spec.definition.flags.CaseSensitive
import org.maiaframework.gen.spec.definition.flags.GenerateFindById
import org.maiaframework.gen.spec.definition.flags.WithGeneratedDto
import org.maiaframework.gen.spec.definition.flags.WithGeneratedEndpoint
import org.maiaframework.gen.spec.definition.flags.WithGeneratedFindAllFunction
import org.maiaframework.gen.spec.definition.flags.WithGeneratedTypescriptService
import org.maiaframework.gen.spec.definition.flags.WithPreAuthorize
import org.maiaframework.gen.spec.definition.flags.WithProvidedFieldConverter
import org.maiaframework.gen.spec.definition.jdbc.TableColumnName
import org.maiaframework.gen.spec.definition.lang.ClassFieldName
import org.maiaframework.gen.spec.definition.lang.FieldType
import org.maiaframework.gen.spec.definition.lang.FieldTypes
import org.maiaframework.gen.spec.definition.lang.Nullability
import org.maiaframework.gen.spec.definition.lang.PackageName
import org.maiaframework.gen.spec.definition.lang.ParameterizedType


@MaiaDslMarker
class SearchableDtoDefBuilder(
    private val rootEntityDef: EntityDef,
    private val packageName: PackageName,
    private val dtoBaseName: DtoBaseName,
    private val generatedEndpoint: WithGeneratedEndpoint,
    private val withGeneratedTypescriptService: WithGeneratedTypescriptService,
    private val withGeneratedFindAllFunction: WithGeneratedFindAllFunction,
    private val withGeneratedDto: WithGeneratedDto,
    private val searchModelType: SearchModelType,
    private val defaultFieldTypeFieldReaderProvider: (FieldType) -> ParameterizedType?,
    private val defaultFieldTypeFieldWriterProvider: (FieldType) -> ParameterizedType?
) {


    private val manyToManyJoinEntityDefs = mutableListOf<JoinEntityDef>()


    private val fieldDefs = mutableListOf<SearchableDtoFieldDef>()


    private var moduleName: ModuleName? = null


    private var withPreAuthorize: WithPreAuthorize? = null


    private var withProvidedFieldConverter = WithProvidedFieldConverter.FALSE


    private var generateFindById: GenerateFindById = GenerateFindById.FALSE


    private val esVersions = mutableListOf<EsVersionSpec>()


    private var hazelcastMapDef: HazelcastMapDef? = null


    /**
     * Backs this searchable DTO's Blotter with a Hazelcast map holding one document per row (ADR-0008).
     * There is no version: the map is disposable and is rebuilt from the database. Mutually exclusive with
     * [elasticsearchEnabled]. Forces generation of find-by-id.
     *
     * @param population overrides the global `maia.hazelcast-blotter.population` property for this DTO
     * (null follows the global property, which defaults to eager)
     * @param authority if given the fetch-all endpoint requires it; otherwise any authenticated user may call it
     * @param maxRows the most rows the map may hold (default 10,000); a larger set fails population with a message
     * naming this DTO and the limit, rather than being truncated
     */
    fun hazelcastEnabled(
        autoRefresh: Boolean = true,
        population: HazelcastPopulationMode? = null,
        authority: AuthorityDef? = null,
        maxRows: Int = HazelcastMapDef.DEFAULT_MAX_ROWS
    ) {

        require(maxRows > 0) { "hazelcastEnabled on $dtoBaseName requires maxRows to be positive; found $maxRows" }

        require(this.hazelcastMapDef == null) { "hazelcastEnabled already declared on $dtoBaseName" }

        require(this.esVersions.isEmpty()) {
            "$dtoBaseName declares both hazelcastEnabled and elasticsearchEnabled; a searchable DTO has exactly one backing"
        }

        val pk = this.rootEntityDef.primaryKeyFields.singleOrNull()

        require(pk != null && pk.classFieldDef.fieldType is UuidFieldType && pk.tableColumnName.value == "id") {
            "hazelcastEnabled on $dtoBaseName requires the root entity ${this.rootEntityDef.entityBaseName} to have a single UUID primary key named 'id'; found ${this.rootEntityDef.primaryKeyFields.map { it.classFieldName }}"
        }

        this.hazelcastMapDef = HazelcastMapDef(autoRefresh, population, authority, maxRows)
        this.generateFindById = GenerateFindById.TRUE

    }


    /**
     * Enables Elasticsearch for this searchable DTO, deriving one EsDocDef per declared [version].
     * Forces generation of find-by-id. May be declared once per version.
     * [autoRefresh] is currently only recorded; it is consumed by later generator work.
     */
    fun elasticsearchEnabled(version: Int = 1, autoRefresh: Boolean = true) {

        require(this.hazelcastMapDef == null) {
            "$dtoBaseName declares both hazelcastEnabled and elasticsearchEnabled; a searchable DTO has exactly one backing"
        }

        require(this.esVersions.none { it.version == version }) { "ES version $version already declared on $dtoBaseName" }

        val pk = this.rootEntityDef.primaryKeyFields.singleOrNull()

        require(pk != null && pk.classFieldDef.fieldType is UuidFieldType && pk.tableColumnName.value == "id") {
            "elasticsearchEnabled on $dtoBaseName requires the root entity ${this.rootEntityDef.entityBaseName} to have a single UUID primary key named 'id'; found ${this.rootEntityDef.primaryKeyFields.map { it.classFieldName }}"
        }

        this.esVersions.add(EsVersionSpec(version, autoRefresh))
        this.generateFindById = GenerateFindById.TRUE

    }


    fun build(): SearchableDtoDef {

        return SearchableDtoDef(
            this.rootEntityDef,
            this.dtoBaseName,
            this.moduleName,
            this.packageName,
            this.rootEntityDef.tableName,
            this.fieldDefs,
            this.withPreAuthorize,
            this.generatedEndpoint,
            this.withGeneratedTypescriptService,
            this.withGeneratedFindAllFunction,
            this.withGeneratedDto,
            this.generateFindById,
            this.searchModelType,
            this.withProvidedFieldConverter,
            this.manyToManyJoinEntityDefs.toList(),
            this.esVersions.toList(),
            this.hazelcastMapDef
        )

    }


    fun manyToManyJoin(joinEntityDef: ManyToManyEntityDef, joinType: JoinType = JoinType.INNER) {

        this.manyToManyJoinEntityDefs.add(JoinEntityDef(joinEntityDef.entityDef, joinType, joinEntityDef))

    }


    fun manyToManyField(fieldName: String, manyToManyEntityDef: ManyToManyEntityDef) {

        this.manyToManyJoinEntityDefs.add(JoinEntityDef(manyToManyEntityDef.entityDef, JoinType.INNER, manyToManyEntityDef))

        val otherEntityDef = `find the Entity on the other side of`(manyToManyEntityDef)

        val classFieldDef = ClassFieldDefBuilder(
            ClassFieldName(fieldName),
            FieldTypes.list(FieldTypes.entityRef(otherEntityDef.entityRefDef)),
        ).build()

        val responseDtoFieldDef = ResponseDtoFieldDef(
            ClassFieldName(fieldName),
            fieldDisplayName = null,
            tableColumnName = TableColumnName("BOGUS"), // TODO this.entityAndField.databaseColumnName,
            fieldType = FieldTypes.list(FieldTypes.entityRef(otherEntityDef.entityRefDef)),
            nullability = Nullability.NOT_NULLABLE,
            isMasked = false,
            caseSensitive = CaseSensitive.FALSE,
            fieldReaderParameterizedType = null,
            fieldWriterParameterizedType = null
        )

        val fieldDef = ManyToManySearchableDtoFieldDef(
            classFieldDef,
            manyToManyEntityDef,
            sortIndexAndDirection = null, // TODO
            nullability = Nullability.NOT_NULLABLE,
        )

        fieldDefs.add(fieldDef)

    }


    private fun `find the Entity on the other side of`(manyToManyEntityDef: ManyToManyEntityDef): EntityDef {

        return when (this.rootEntityDef) {

            manyToManyEntityDef.leftEntity.entityDef -> manyToManyEntityDef.rightEntity.entityDef

            manyToManyEntityDef.rightEntity.entityDef -> manyToManyEntityDef.leftEntity.entityDef

            else -> throw IllegalArgumentException("The provided manyToManyEntityDef (${manyToManyEntityDef.entityDef.entityBaseName}) does not reference this root entity (${this.rootEntityDef.entityBaseName}).")

        }

    }


    fun moduleName(moduleName: String) {

        this.moduleName = ModuleName.of(moduleName)

    }


    fun generateFindByIdStack() {

        this.generateFindById = GenerateFindById.TRUE

    }


    fun field(
        dtoFieldName: String,
        entityFieldPath: String? = null,
        caseSensitive: Boolean = false,
        init: (SearchableDtoFieldDefBuilder.() -> Unit)? = null
    ) {

        val fieldPathToUse = entityFieldPath ?: dtoFieldName
        val fieldPath = FieldPath.of(fieldPathToUse)
        val leafEntityAndField = this.rootEntityDef.findFieldByPathOrNull(fieldPath)
            ?: findManyToManyFieldOrNull(fieldPath)
            ?: throw IllegalArgumentException("Cannot find field by path '$fieldPathToUse' on searchableDto $dtoBaseName with fields ${this.rootEntityDef.allEntityFieldsSorted.map { it.classFieldName }}")

        val builder = SearchableDtoFieldDefBuilder(
            ClassFieldName(dtoFieldName),
            leafEntityAndField,
            fieldPath,
            CaseSensitive(caseSensitive),
            defaultFieldTypeFieldReaderProvider,
            defaultFieldTypeFieldWriterProvider
        )

        if (this.isReachedThroughAnOuterJoin(fieldPath)) {
            builder.nullable()
        }

        init?.invoke(builder)
        fieldDefs.add(builder.build())

    }


    /** A field read through an outer-joined many-to-many entity has no value when there is no matching join row. */
    private fun isReachedThroughAnOuterJoin(fieldPath: FieldPath): Boolean {

        val entityBaseName = EntityBaseName(fieldPath.head())

        return this.manyToManyJoinEntityDefs.any { it.entityDef.entityBaseName == entityBaseName && it.joinType != JoinType.INNER }

    }


    private fun findManyToManyFieldOrNull(fieldPath: FieldPath): EntityAndField? {

        val entityBaseName = EntityBaseName(fieldPath.head())

        return this.manyToManyJoinEntityDefs.firstOrNull { it.entityDef.entityBaseName == entityBaseName }
            ?.entityDef?.findFieldByPath(fieldPath.tail())

    }


    fun withPreAuthorize(expression: String): SearchableDtoDefBuilder {

        this.withPreAuthorize = WithPreAuthorize(expression)
        return this

    }


    fun withProvidedFieldConverter(): SearchableDtoDefBuilder {

        this.withProvidedFieldConverter = WithProvidedFieldConverter.TRUE
        return this

    }


}
