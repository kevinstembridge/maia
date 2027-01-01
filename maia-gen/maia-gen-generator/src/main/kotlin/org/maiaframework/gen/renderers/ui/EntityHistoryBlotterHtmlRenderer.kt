package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.definition.EntityHistoryBlotterDef


class EntityHistoryBlotterHtmlRenderer(
    private val def: EntityHistoryBlotterDef
) : AbstractSourceFileRenderer() {


    override fun renderedFilePath(): String {
        return def.blotterComponentNames.htmlRenderedFilePath
    }


    override fun renderSource(): String {

        append($$"""
            |<ag-grid-angular
            |    class="maia-blotter-grid"
            |    [columnDefs]="columnDefs"
            |    [defaultColDef]="defaultColDef"
            |    [rowBuffer]="rowBuffer"
            |    [rowSelection]="rowSelection"
            |    [rowModelType]="rowModelType"
            |    [cacheBlockSize]="cacheBlockSize"
            |    [cacheOverflowSize]="cacheOverflowSize"
            |    [maxConcurrentDatasourceRequests]="maxConcurrentDatasourceRequests"
            |    [infiniteInitialRowCount]="infiniteInitialRowCount"
            |    [maxBlocksInCache]="maxBlocksInCache"
            |    [rowData]="rowData"
            |    [theme]="agGridTheme"
            |    (gridReady)="onGridReady($event)"
            |></ag-grid-angular>
            |""".trimMargin())

        return sourceCode.toString()

    }


}
