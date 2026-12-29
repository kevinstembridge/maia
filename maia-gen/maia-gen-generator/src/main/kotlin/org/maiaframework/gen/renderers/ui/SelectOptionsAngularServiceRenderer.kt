package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.SelectOptionsDef

/**
 * Renders the Angular service that fetches the list of a Selectable Entity. It is provided in root, so that handwritten
 * pages can inject it too, and leaves a failure to its caller. If the Entity is split (ADR-0020), it fetches the list of
 * one referenced record.
 */
class SelectOptionsAngularServiceRenderer(private val selectOptionsDef: SelectOptionsDef) : AbstractTypescriptRenderer() {


    private val refDtoName = selectOptionsDef.entityRefDef.dtoUqcn


    init {

        addImport("@angular/common/http", "HttpClient")
        addImport("@angular/core", "Injectable")
        addImport("@angular/core", "inject")
        addImport("rxjs", "Observable")
        addImport(selectOptionsDef.entityRefDef.refDtoTypescriptImport)

    }


    override fun renderedFilePath(): String {

        return selectOptionsDef.angularServiceRenderedFilePath

    }


    override fun renderSourceBody() {

        append("""
            |
            |
            |@Injectable({providedIn: 'root'})
            |export class ${selectOptionsDef.angularServiceClassName} {
            |
            |
            |    private readonly http = inject(HttpClient);
            |
            |
            |${fetchFunction()}
            |
            |
            |}
            |""".trimMargin())

    }


    private fun fetchFunction(): String {

        val splitByFieldDef = selectOptionsDef.splitByFieldDef ?: return """
            |    /** Every record, ordered by display name. The caller handles a failure. */
            |    ${selectOptionsDef.fetchFunctionName}(): Observable<$refDtoName[]> {
            |
            |        return this.http.get<$refDtoName[]>('${selectOptionsDef.endpointUrl}');
            |
            |    }""".trimMargin()

        val fieldName = splitByFieldDef.classFieldName

        return """
            |    /** The records of the $fieldName with the given id, ordered by display name. The caller handles a failure. */
            |    ${selectOptionsDef.fetchFunctionName}($fieldName: string): Observable<$refDtoName[]> {
            |
            |        return this.http.get<$refDtoName[]>('${selectOptionsDef.endpointUrl}', { params: { $fieldName } });
            |
            |    }""".trimMargin()

    }


}
