package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.definition.builders.ClassDefBuilder.Companion.aClassDef
import org.maiaframework.gen.spec.definition.lang.ParameterizedType
import org.maiaframework.gen.spec.definition.lang.TypescriptImport
import org.maiaframework.lang.text.StringFunctions.toKebabCase


/**
 * What is generated to serve the list of a Selectable Entity (ADR-0019): a Hazelcast map of the Entity's RefDto keyed
 * by id, the repo that owns it, the service and endpoint that return it, and the Angular service and select component.
 */
class SelectOptionsDef(
    val entityDef: EntityDef,
    val selectableDef: SelectableDef
) {


    val entityRefDef = entityDef.entityRefDef


    private val packageName = entityDef.packageName


    private val baseName = "${entityDef.entityBaseName}SelectOptions"


    val hazelcastMapName: String = "${entityDef.entityBaseName.toSnakeCase()}_select_options"


    /** The Entity's module is left out, because applications restrict access by module. */
    val endpointUrl: String = "/api/select-options/${entityDef.entityBaseName.toKebabCase()}"


    val hazelcastSerializerClassDef = aClassDef(entityRefDef.refDtoFqcn.withSuffix("Serializer"))
        .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)
        .withInterface(ParameterizedTypes.hazelcastCompactSerializer(ParameterizedType(entityRefDef.refDtoFqcn)))
        .build()


    val repoClassDef = aClassDef(packageName.uqcn("${baseName}Repo"))
        .withClassAnnotation(AnnotationDefs.SPRING_REPOSITORY)
        .build()


    val serviceClassDef = aClassDef(packageName.uqcn("${baseName}Service"))
        .withClassAnnotation(AnnotationDefs.SPRING_SERVICE)
        .build()


    val endpointClassDef = aClassDef(packageName.uqcn("${baseName}Endpoint"))
        .withClassAnnotation(AnnotationDefs.SPRING_REST_CONTROLLER)
        .build()


    private val angularDir = "app/gen-components/${packageName.asTypescriptDirs()}"


    val angularServiceClassName = "${baseName}ApiService"


    private val angularServiceFileName = "${toKebabCase(baseName)}-api.service"


    val angularServiceRenderedFilePath = "$angularDir/$angularServiceFileName.ts"


    val angularServiceTypescriptImport = TypescriptImport(angularServiceClassName, "@$angularDir/$angularServiceFileName")


    private val angularComponentFileName = "${entityDef.entityBaseName.toKebabCase()}-select"


    val angularComponentClassName = "${entityDef.entityBaseName}SelectComponent"


    val angularComponentSelector = "app-$angularComponentFileName"


    val angularComponentRenderedFilePath = "$angularDir/$angularComponentFileName.ts"


    /** A standalone component, so it goes into the `imports` array of the components that use it. */
    val angularComponentTypescriptImport = TypescriptImport(angularComponentClassName, "@$angularDir/$angularComponentFileName", isModule = true)


}
