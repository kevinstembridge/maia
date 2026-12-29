package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.SelectOptionsDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField


/**
 * Renders the single GET that returns the whole list of a Selectable Entity (ADR-0019). It refuses a caller without
 * the declared authority, or an anonymous one if none is declared, whatever the application's URL rules allow. If the
 * Entity is split (ADR-0020), the GET returns the list of one referenced record, whose id is a required parameter.
 */
class SelectOptionsEndpointRenderer(
    private val selectOptionsDef: SelectOptionsDef
) : AbstractKotlinRenderer(
    selectOptionsDef.endpointClassDef
) {


    init {

        addConstructorArg(aClassField("selectOptionsService", selectOptionsDef.serviceClassDef.fqcn).privat().build())

    }


    override fun renderFunctions() {

        addImportFor(Fqcns.SPRING_GET_MAPPING)
        addImportFor(Fqcns.SPRING_MEDIA_TYPE)
        addImportFor(Fqcns.SPRING_SECURITY_PRE_AUTHORIZE)

        val splitByFieldDef = selectOptionsDef.splitByFieldDef

        if (splitByFieldDef != null) {
            addImportFor(Fqcns.SPRING_REQUEST_PARAM)
            addImportFor(Fqcns.JAVA_UTIL_UUID)
        }

        val functionName = selectOptionsDef.splitFetchFunctionName ?: "fetchAll"
        val parameter = splitByFieldDef?.let { "@RequestParam(\"${it.classFieldName}\") ${it.classFieldName}: UUID" }.orEmpty()
        val argument = splitByFieldDef?.classFieldName?.toString().orEmpty()

        append("""
            |
            |
            |    @GetMapping("${selectOptionsDef.endpointUrl}", produces = [MediaType.APPLICATION_JSON_VALUE])
            |    @PreAuthorize("${accessExpression()}")
            |    fun $functionName($parameter): List<${selectOptionsDef.entityRefDef.dtoUqcn}> {
            |
            |        return this.selectOptionsService.$functionName($argument)
            |
            |    }
            |""".trimMargin())

    }


    private fun accessExpression(): String {

        return selectOptionsDef.selectableDef.authority?.let { "hasAuthority('${it.name}')" } ?: "isAuthenticated()"

    }


}
