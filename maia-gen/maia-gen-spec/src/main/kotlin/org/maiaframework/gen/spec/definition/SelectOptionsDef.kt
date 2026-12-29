package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.definition.builders.ClassDefBuilder.Companion.aClassDef
import org.maiaframework.gen.spec.definition.lang.ParameterizedType
import org.maiaframework.gen.spec.definition.lang.TypescriptImport
import org.maiaframework.lang.text.StringFunctions.toKebabCase


/**
 * What is generated to serve the list of a Selectable Entity (ADR-0019): a Hazelcast map of the Entity's RefDto keyed
 * by id, the repo that owns it, the service and endpoint that return it, the service and job that rebuild it, and the
 * Angular service and select component.
 *
 * If the Entity is split (ADR-0020), the map holds a list of RefDtos per referenced record, keyed by that record's id.
 */
class SelectOptionsDef(
    val entityDef: EntityDef,
    val selectableDef: SelectableDef
) {


    val entityRefDef = entityDef.entityRefDef


    val packageName = entityDef.packageName


    /** The foreign key by which the Entity is split, or null if it is offered as one list. */
    val splitByFieldDef: EntityFieldDef? = selectableDef.by?.let { entityDef.findFieldByName(it) }


    val isSplit = splitByFieldDef != null


    /** "All", or for a split Entity "By" and the field whose record's list is returned. */
    private val functionNameSuffix = splitByFieldDef?.let { "By${it.classFieldName.firstToUpper()}" } ?: "All"


    /** What returns the list in the service, the endpoint and the Angular service. */
    val fetchFunctionName = "fetch$functionNameSuffix"


    /** What returns the list, not yet ordered, in the repo. */
    val repoFindFunctionName = "find$functionNameSuffix"


    val baseName = "${entityDef.entityBaseName}SelectOptions"


    /**
     * An Entity ref is read from one row of the Entity, so the Entity itself is all the list depends on. The lists of a
     * split Entity are keyed by the referenced record, so there the Entity is a [RefreshRole.CHILD] of that record: a
     * change refreshes the list of the record referred to before it and that of the one referred to after it.
     */
    val refreshDependency = RefreshDependencyDef(
        entityDef,
        isRoot = isSplit == false,
        watchedFields = setOfNotNull(
            entityRefDef.displayNameEntityFieldDef.classFieldName,
            entityRefDef.shortcodeEntityFieldDef?.classFieldName,
            splitByFieldDef?.classFieldName
        ),
        pathsFromRoot = listOf(listOfNotNull(splitByFieldDef?.let { hopFromReferencedEntity(it) })),
        refreshOnAnyUpdate = false,
        role = if (isSplit) RefreshRole.CHILD else RefreshRole.ROOT
    )


    private fun hopFromReferencedEntity(splitByFieldDef: EntityFieldDef): JoinHop {

        val referencedEntityDef = splitByFieldDef.foreignKeyFieldDef!!.foreignEntityDef

        return JoinHop(referencedEntityDef, referencedEntityDef.primaryKeyFields.single(), entityDef, splitByFieldDef)

    }


    val hazelcastMapName: String = "${entityDef.entityBaseName.toSnakeCase()}_select_options"


    /** The Entity's module is left out, because applications restrict access by module. */
    val endpointUrl: String = "/api/select-options/${entityDef.entityBaseName.toKebabCase()}"


    val hazelcastSerializerClassDef = aClassDef(entityRefDef.refDtoFqcn.withSuffix("Serializer"))
        .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)
        .withInterface(ParameterizedTypes.hazelcastCompactSerializer(ParameterizedType(entityRefDef.refDtoFqcn)))
        .build()


    val repoClassDef = aClassDef(packageName.uqcn("${baseName}Repo"))
        .withClassAnnotation(AnnotationDefs.SPRING_REPOSITORY)
        .withInterface(ParameterizedType(Fqcns.MAIA_REFRESH_TARGET))
        .build()


    val serviceClassDef = aClassDef(packageName.uqcn("${baseName}Service"))
        .withClassAnnotation(AnnotationDefs.SPRING_SERVICE)
        .build()


    val rebuildServiceClassDef = aClassDef(packageName.uqcn("${baseName}RebuildService"))
        .withClassAnnotation(AnnotationDefs.SPRING_SERVICE)
        .build()


    val rebuildJobName = "rebuild$baseName"


    val rebuildJobClassDef = aClassDef(packageName.uqcn("Rebuild${baseName}Job"))
        .withClassAnnotation(AnnotationDefs.SPRING_COMPONENT)
        .withInterface(ParameterizedType(Fqcns.MAIA_JOB))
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
