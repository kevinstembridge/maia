package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.definition.lang.ClassFieldName
import org.maiaframework.lang.text.StringFunctions

class ForeignKeyFieldDef(
    val foreignKeyFieldName: ClassFieldName,
    val target: ForeignKeyTarget,
    val typeaheadDef: TypeaheadDef?,
    val searchableDtoDef: SearchableDtoDef?,
    searchTermFieldName: String?,
    val constraintName: String? = null
) {


    init {
        require(
            (typeaheadDef != null && searchableDtoDef != null) == false
        ) {
            "Only one of typeaheadDef and searchableDtoDef can be provided"
        }
    }


    val foreignEntityDef: EntityDef
        get() = target.entityDef


    /**
     * The list a user picks the foreign record from, if the foreign Entity is a Selectable Entity (ADR-0019). A typeahead
     * declared on the field takes precedence. Null if that Entity is split, see [splitSelectOptionsDef].
     */
    val selectOptionsDef: SelectOptionsDef?
        get() = if (typeaheadDef == null) foreignEntityDef.selectOptionsDef?.takeUnless { it.isSplit } else null


    /**
     * The lists a user picks the foreign record from, if the foreign Entity is a split Selectable Entity (ADR-0020). Only a
     * form that has a source field, which decides which of them is wanted, can offer one. A typeahead declared on the field
     * takes precedence.
     */
    val splitSelectOptionsDef: SelectOptionsDef?
        get() = if (typeaheadDef == null) foreignEntityDef.selectOptionsDef?.takeIf { it.isSplit } else null


    val isSelfReference: Boolean = target.isSelfReference


    val foreignEntityBaseName = target.entityBaseName


    val formGroupFieldName = typeaheadDef?.typeaheadBaseName?.firstToLower() ?: searchableDtoDef?.dtoBaseName?.firstToLower()


    val compareWithFunctionName = formGroupFieldName?.let { "compare${StringFunctions.firstToUpper(it)}" }


    val searchTermFieldName = typeaheadDef?.searchTermFieldName ?: searchTermFieldName


}
