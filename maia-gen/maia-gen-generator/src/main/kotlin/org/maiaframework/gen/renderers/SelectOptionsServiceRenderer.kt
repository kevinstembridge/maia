package org.maiaframework.gen.renderers

import org.maiaframework.gen.spec.definition.EntityRefDef
import org.maiaframework.gen.spec.definition.Fqcns
import org.maiaframework.gen.spec.definition.SelectOptionsDef
import org.maiaframework.gen.spec.definition.lang.ClassFieldDef.Companion.aClassField
import org.maiaframework.gen.spec.definition.lang.StringFieldType


/**
 * Renders the service that returns every Entity ref of a Selectable Entity in the order a user reads them (ADR-0019), or
 * if it is split (ADR-0020), those of the records that refer to a given one.
 */
class SelectOptionsServiceRenderer(
    private val selectOptionsDef: SelectOptionsDef
) : AbstractKotlinRenderer(
    selectOptionsDef.serviceClassDef
) {


    private val entityRefDef = selectOptionsDef.entityRefDef


    init {

        addConstructorArg(aClassField("selectOptionsRepo", selectOptionsDef.repoClassDef.fqcn).privat().build())

    }


    override fun renderFunctions() {

        addImportRaw("java.text.Collator")
        addImportRaw("java.util.Locale")

        val refDtoUqcn = entityRefDef.dtoUqcn
        val toText = if (entityRefDef.displayNameEntityFieldDef.fieldType is StringFieldType) "" else ".toString()"

        val splitByFieldDef = selectOptionsDef.splitByFieldDef

        splitByFieldDef?.let { addImportFor(Fqcns.JAVA_UTIL_UUID) }

        val functionName = selectOptionsDef.splitFetchFunctionName ?: "fetchAll"
        val parameter = splitByFieldDef?.let { "${it.classFieldName}: UUID" }.orEmpty()
        val repoCall = splitByFieldDef?.let { "${SelectOptionsRepoRenderer.findByFunctionName(it)}(${it.classFieldName})" } ?: "findAll()"

        append("""
            |
            |
            |    /** Ordered by display name, so that an accented initial sorts with its base letter. */
            |    fun $functionName($parameter): List<$refDtoUqcn> {
            |
            |        val collator = Collator.getInstance(Locale.ENGLISH).apply { decomposition = Collator.CANONICAL_DECOMPOSITION }
            |
            |        return this.selectOptionsRepo.$repoCall
            |            .sortedWith(compareBy(collator) { ref: $refDtoUqcn -> ref.${EntityRefDef.DISPLAY_NAME_FIELD}$toText }.thenBy { it.${EntityRefDef.ID_FIELD} })
            |
            |    }
            |""".trimMargin())

    }


}
