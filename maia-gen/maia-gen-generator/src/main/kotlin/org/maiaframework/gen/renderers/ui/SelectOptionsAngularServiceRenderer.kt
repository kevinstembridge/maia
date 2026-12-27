package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.spec.definition.SelectOptionsDef

/**
 * Renders the Angular service that fetches the list of a Selectable Entity. It is provided in root, so that handwritten
 * pages can inject it too, and leaves a failure to its caller.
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
            |    /** Every record, ordered by display name. The caller handles a failure. */
            |    fetchAll(): Observable<$refDtoName[]> {
            |
            |        return this.http.get<$refDtoName[]>('${selectOptionsDef.endpointUrl}');
            |
            |    }
            |
            |
            |}
            |""".trimMargin())

    }


}
