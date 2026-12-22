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


    val isSelfReference: Boolean = target.isSelfReference


    val foreignEntityBaseName = target.entityBaseName


    val formGroupFieldName = typeaheadDef?.typeaheadBaseName?.firstToLower() ?: searchableDtoDef?.dtoBaseName?.firstToLower()


    val compareWithFunctionName = formGroupFieldName?.let { "compare${StringFunctions.firstToUpper(it)}" }


    val searchTermFieldName = typeaheadDef?.searchTermFieldName ?: searchTermFieldName


}
