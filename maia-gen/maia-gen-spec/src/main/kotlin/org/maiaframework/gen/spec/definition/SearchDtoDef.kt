package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.definition.builders.ClassDefBuilder.Companion.aClassDef
import org.maiaframework.gen.spec.definition.builders.DtoDefBuilder
import org.maiaframework.gen.spec.definition.flags.DataSourceType
import org.maiaframework.gen.spec.definition.flags.GenerateFindById
import org.maiaframework.gen.spec.definition.flags.SearchModelType
import org.maiaframework.gen.spec.definition.flags.WithGeneratedEndpoint
import org.maiaframework.gen.spec.definition.flags.WithGeneratedFindAllFunction
import org.maiaframework.gen.spec.definition.flags.WithGeneratedTypescriptService
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef
import org.maiaframework.gen.spec.definition.lang.ClassType
import org.maiaframework.gen.spec.definition.lang.PackageName
import org.maiaframework.gen.spec.definition.lang.ParameterizedType

class SearchDtoDef(
    packageName: PackageName,
    val dtoBaseName: DtoBaseName,
    dtoSuffix: DtoSuffix,
    dtoClassFields: List<ClassFieldDef>,
    val defaultSortModel: List<FieldSortModel>,
    val dataSourceType: DataSourceType,
    val searchModelType: SearchModelType,
    val searchApiUrl: String,
    val countApiUrl: String,
    val findByIdClientSideApiUrl: String,
    val findByIdServerSideApiUrl: String,
    val findAllApiUrl: String,
    val withGeneratedFindAllFunction: WithGeneratedFindAllFunction,
    val generateFindById: GenerateFindById,
    val withGeneratedEndpoint: WithGeneratedEndpoint,
    val withGeneratedTypescriptService: WithGeneratedTypescriptService,
) {


    val dtoDef = DtoDefBuilder(packageName, dtoBaseName, dtoSuffix, dtoClassFields)
        .withCharacteristic(DtoCharacteristic.RESPONSE_DTO)
        .build()


    val fqcn = dtoDef.fqcn


    val uqcn = fqcn.uqcn


    val angularComponentNames = AngularComponentNames(packageName, dtoBaseName.value)


    private val searchServiceClassName = "${uqcn}SearchService"


    val searchServiceFqcn = packageName.uqcn(searchServiceClassName)


    val searchEndpointClassDef = aClassDef(fqcn.withSuffix("SearchEndpoint"))
        .withClassAnnotation(AnnotationDefs.SPRING_REST_CONTROLLER)
        .build()


    val searchServiceClassDef = aClassDef(searchServiceFqcn)
        .withClassAnnotation(AnnotationDefs.SPRING_SERVICE)
        .build()


    val esDocMapperClassDef = aClassDef(fqcn.withSuffix("EsDocMapper"))
        .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)
        .build()


    /** Projects a Hazelcast-backed Searchable DTO to this Blotter row DTO (ADR-0008). */
    val hazelcastRowMapperClassDef = aClassDef(fqcn.withSuffix("HazelcastRowMapper"))
        .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)
        .build()


    /** The compact serializer of this Blotter row DTO, which is what a Hazelcast-backed Blotter's map stores (ADR-0008). */
    val hazelcastSerializerClassDef = aClassDef(fqcn.withSuffix("Serializer"))
        .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)
        .withInterface(ParameterizedTypes.hazelcastCompactSerializer(ParameterizedType(fqcn)))
        .build()


    val dtoRepoClassDef = aClassDef(fqcn.withSuffix("Repo"))
        .withClassAnnotation(AnnotationDefs.SPRING_REPOSITORY)
        .build()


    val fieldNameMapperClassDef = aClassDef(fqcn.withSuffix("FieldNameMapper"))
        .ofType(ClassType.OBJECT)
        .build()


    val csvHelperClassDef = aClassDef(fqcn.withSuffix("CsvHelper"))
        .withInterface(ParameterizedType(Fqcns.CSV_WRITER_HELPER, ParameterizedType(fqcn)))
        .build()

    val documentMapperClassDef = aClassDef(fqcn.withSuffix("DocumentMapper"))
        .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)
        .build()


}
