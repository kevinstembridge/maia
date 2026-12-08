package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.RequestDtoDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef

class RequestDtoEndpointRenderer(private val requestDtoDef: RequestDtoDef) : AbstractKotlinRenderer(requestDtoDef.endpointClassDef) {

    init {

        val handlerFqcn = requestDtoDef.handlerClassDef.fqcn

        addConstructorArg(ClassFieldDef.aClassField("handler", handlerFqcn).build())


    }


    override fun renderFunctions() {

        `render function post`()

    }


    private fun `render function post`() {

        addImportFor(Fqcns.SPRING_POST_MAPPING)
        addImportFor(Fqcns.SPRING_REQUEST_BODY)

        val dtoUqcn = this.requestDtoDef.uqcn
        val structural = !this.requestDtoDef.useJakartaValueConstraints
        val valid = if (structural) "" else "@Valid "

        if (!structural) {
            addImportFor(Fqcns.JAKARTA_VALIDATION_VALID)
        }

        blankLine()
        blankLine()
        appendLine("    @PostMapping(\"${this.requestDtoDef.requestMappingPath}\")")
        appendPreAuthorize()
        appendLine("    fun post(@RequestBody ${valid}requestDto: $dtoUqcn) {")
        blankLine()
        if (structural) {
            appendLine("        requestDto.validateStructure().throwIfInvalid()")
            blankLine()
        }

        appendLine("        this.handler.handle${dtoUqcn}(requestDto)")
        blankLine()
        appendLine("    }")

    }


    private fun appendPreAuthorize() {

        this.requestDtoDef.preAuthorizeExpression?.let { expression ->
            addImportFor(Fqcns.SPRING_SECURITY_PRE_AUTHORIZE)
            appendLine("    @PreAuthorize(\"$expression\")")
        }

    }


}
