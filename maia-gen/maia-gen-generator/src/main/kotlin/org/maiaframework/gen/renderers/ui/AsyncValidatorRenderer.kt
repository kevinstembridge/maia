package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.EntityCrudApiDef
import org.maiaframework.gen.spec.definition.DatabaseIndexDef
import org.maiaframework.gen.spec.definition.IndexFieldDef

// TODO Delete after cooling off: 2027-01-18. Part of reactive forms, replaced by signal forms.
class AsyncValidatorRenderer(
    private val databaseIndexDef: DatabaseIndexDef,
    private val entityCrudApiDef: EntityCrudApiDef
) : AbstractTypescriptRenderer() {


    init {

        addImport("@angular/forms", "AbstractControl")
        addImport("@angular/forms", "AsyncValidator")
        addImport("@angular/forms", "ValidationErrors")
        addImport("@angular/forms", "FormControl")
        addImport("@angular/forms", "FormGroup")
        addImport("@angular/core", "inject")
        addImport("@angular/core", "Injectable")
        addImport("rxjs", "Observable")
        addImport("rxjs", "of")
        addImport("rxjs/operators", "catchError")
        addImport("rxjs/operators", "map")
        addImport(entityCrudApiDef.entityDef.crudAngularComponentNames.serviceTypescriptImport)
        addImport(databaseIndexDef.asyncValidator.asyncValidationDtoTypescriptImport)

    }


    override fun renderedFilePath(): String {

        return this.databaseIndexDef.asyncValidator.asyncValidatorRenderedFilePath

    }


    override fun renderSourceBody() {

        append("""
            |
            |
            |@Injectable({
            |    providedIn: 'root'
            |})
            |export class ${this.databaseIndexDef.asyncValidator.asyncValidatorName} implements AsyncValidator {
            |
            |
            |    private readonly apiService = inject(${this.databaseIndexDef.apiServiceName});
        """.trimMargin())

        if (this.databaseIndexDef.isMultiField) {
            renderValidateFunctionForMultiFieldIndex()
        } else {
            renderValidateFunctionForSingleFieldIndex()
        }

        append("""
            |
            |
            |}
            |""".trimMargin())

    }


    private fun renderValidateFunctionForMultiFieldIndex() {

        append("""
            |
            |
            |
            |    validate(ctrl: FormGroup): Promise<ValidationErrors | null> | Observable<ValidationErrors | null> {
            |
            |        if (ctrl.dirty === false) {
            |            return of(null);
            |        }
            |
            |""".trimMargin())

        val controlNames = mutableListOf<String>()

        this.databaseIndexDef.indexDef.indexFieldDefs.forEach { indexFieldDef ->

            val typeaheadDef = indexFieldDef.entityFieldDef.typeaheadDef

            if (typeaheadDef != null) {
                val controlName = "${indexFieldDef.entityFieldDef.classFieldName}Control"
                controlNames.add(controlName)
                appendLine("        const $controlName = ctrl.get('${indexFieldDef.entityFieldDef.classFieldName}');")
            } else {
                val controlName = "${indexFieldDef.entityFieldDef.classFieldName}Control"
                controlNames.add(controlName)
                appendLine("        const $controlName = ctrl.get('${indexFieldDef.entityFieldDef.classFieldName}');")
            }

        }

        append("""
            |
            |        if (${controlNames.joinToString(" && ")} && ${controlNames.map { "$it.value" }.joinToString(" && ")}) {
            |
            |            const requestBody = {
            |""".trimMargin())

        this.databaseIndexDef.indexDef.indexFieldDefs
            .sortedWith(compareBy<IndexFieldDef> { it.entityFieldDef.classFieldDef.nullable }.thenBy { it.entityFieldDef.classFieldName })
            .forEach { indexFieldDef ->

                val typeaheadDef = indexFieldDef.entityFieldDef.typeaheadDef

                val entityFieldName = indexFieldDef.entityFieldDef.classFieldName

                if (typeaheadDef != null) {
                    // TODO The name of the form control field may be different that the we have to find the field name of the EsDoc field, not the field name of the entity field.
                    appendLine("                $entityFieldName: ${entityFieldName.firstToLower()}Control.value.$entityFieldName,")
                } else {
                    appendLine("                $entityFieldName: ${entityFieldName.firstToLower()}Control.value,")
                }

            }

        append("""
            |            } as ${this.databaseIndexDef.asyncValidator.asyncValidationDtoName};
            |
            |            return this.apiService.${this.databaseIndexDef.existsByFunctionName}(requestBody).pipe(
            |                map(response => (response.invalid ? { message: response.message, notUnique: true } : null)),
            |                catchError(() => of(null))
            |            );
            |
            |        } else {
            |            return of(null);
            |        }
            |
            |    }
            |""".trimMargin())

    }


    private fun renderValidateFunctionForSingleFieldIndex() {

        // Where case is ignored, a value differing only in case from the row's own would be reported as taken by the
        // exists check, which knows nothing of the row. So an edit form passes in the value it fetched.
        val ownValueParameter = if (this.databaseIndexDef.asyncValidator.ignoresCase) ", ownValue?: string | null" else ""

        append("""
            |
            |
            |
            |    validate(ctrl: AbstractControl$ownValueParameter): Observable<ValidationErrors | null> {
            |
            |        if (ctrl.value === false || ctrl.dirty === false) {
            |            return of(null);
            |        }
            |
            |""".trimMargin())

        if (this.databaseIndexDef.asyncValidator.ignoresCase) {
            append("""
                |        if (ownValue != null && ctrl.value?.toLowerCase() === ownValue.toLowerCase()) {
                |            return of(null);
                |        }
                |
                |""".trimMargin())
        }

        append("""
            |        const requestBody = {
            |""".trimMargin())

        this.databaseIndexDef.indexDef.indexFieldDefs.forEach { indexFieldDef ->

            val typeaheadDef = indexFieldDef.entityFieldDef.typeaheadDef

            if (typeaheadDef != null) {
                appendLine("            ${indexFieldDef.entityFieldDef.classFieldName}: ctrl.value.${indexFieldDef.entityFieldDef.classFieldName}")
            } else {
                appendLine("            ${indexFieldDef.entityFieldDef.classFieldName}: ctrl.value")
            }

        }

        append("""
            |        } as ${this.databaseIndexDef.asyncValidator.asyncValidationDtoName};
            |
            |        return this.apiService.${this.databaseIndexDef.existsByFunctionName}(requestBody).pipe(
            |            map(response => (response.invalid ? { message: response.message, notUnique: true } : null)),
            |            catchError(() => of(null))
            |        );
            |
            |    }
            |""".trimMargin())

    }


}
