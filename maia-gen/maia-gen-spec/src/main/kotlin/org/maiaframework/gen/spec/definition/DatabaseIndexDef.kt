package org.maiaframework.gen.spec.definition

import org.maiaframework.gen.spec.definition.lang.PackageName
import org.maiaframework.gen.spec.definition.lang.TypescriptImport
import org.maiaframework.lang.text.StringFunctions

class DatabaseIndexDef(
    val indexDef: IndexDef,
    val packageName: PackageName,
    baseName: DatabaseIndexBaseName,
    val moduleName: ModuleName?,
    val apiServiceName: String,
    val apiServiceTypescriptImport: TypescriptImport
) {


    val isNotIdAndVersionIndex = indexDef.isForIdAndVersion == false


    val isUnique = indexDef.isUnique


    /** What the generated names are made from. Ends in "IgnoreCase" for a Database Index with lowercased fields. */
    val lookupName = indexDef.lookupName


    val existsByFunctionName = "existsBy$lookupName"


    val existsExcludingPrimaryKeyFunctionName = "${existsByFunctionName}ExcludingPrimaryKey"


    val existsByFunctionNameSnakeCase = StringFunctions.toSnakeCase(existsByFunctionName)


    private val modulePath = this.moduleName?.let { "${it.value}/" } ?: ""


    val existsByUrl = "/api/$modulePath${baseName.toSnakeCase()}/$existsByFunctionNameSnakeCase"


    val asyncValidator = AsyncValidatorDef(
        this.packageName,
        "${baseName.firstToUpper()}$lookupName",
        existsByFunctionName,
        apiServiceName,
        apiServiceTypescriptImport,
        indexDef.entityFieldDefs.map { it.classFieldName.value },
        ignoresCase = indexDef.hasLowercasedFields
    )


    val validatorName = asyncValidator.asyncValidatorName


    val validatorFieldName = asyncValidator.validatorFieldName


    val withExistsEndpoint = indexDef.withExistsEndpoint


    val isMultiField = indexDef.isMultiField


}
