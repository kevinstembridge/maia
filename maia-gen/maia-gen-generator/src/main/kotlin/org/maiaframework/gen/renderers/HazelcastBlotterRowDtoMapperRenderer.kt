package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.BlotterDef
import org.maiaframework.gen.spec.definition.BlotterHazelcastSourceDef


/**
 * Renders the mapper that projects a Hazelcast-backed Searchable DTO to the Blotter's row DTO (ADR-0008), modelled on
 * [EsDocBlotterRowDtoMapperRenderer].
 */
class HazelcastBlotterRowDtoMapperRenderer(
    private val blotterDef: BlotterDef
) : AbstractKotlinRenderer(
    blotterDef.searchDtoDef.hazelcastRowMapperClassDef
) {


    private val rowDtoUqcn = blotterDef.searchDtoDef.uqcn


    private val searchableDtoDef = (blotterDef.blotterSourceDef as BlotterHazelcastSourceDef).searchableDtoDef


    init {

        addImportFor(searchableDtoDef.fqcn)

    }


    override fun renderFunctions() {

        append("""
            |
            |
            |    fun mapDto(dto: ${searchableDtoDef.uqcn}): $rowDtoUqcn {
            |
            |        return $rowDtoUqcn(
            |""".trimMargin())

        this.blotterDef.blotterColumnFields.forEach { column ->
            appendLine("            ${column.dtoFieldName} = dto.${column.fieldPathInSourceData},")
        }

        append("""        )
            |
            |    }
            |""".trimMargin())

    }


}
