package org.maiaframework.gen.renderers.ui

import org.maiaframework.gen.renderers.AbstractSourceFileRenderer
import org.maiaframework.gen.spec.definition.BlotterDef

class AgGridBlotterHtmlRenderer(private val dtoDef: BlotterDef) : AbstractSourceFileRenderer() {


    override fun renderedFilePath(): String {

        return dtoDef.blotterComponent.htmlRenderedFilePath

    }


    override fun renderSource(): String {

        val isClientSide = dtoDef.isClientSide

        renderToolbar(hasRefreshButton = isClientSide)

        if (isClientSide) {
            append("""
                |@if (loadError(); as message) {
                |    <div class="maia-blotter-error" role="alert" data-testid="blotter-load-error">{{ message }}</div>
                |}
                |""".trimMargin())
        }

        append(
            $$"""
            |<ag-grid-angular
            |    class="maia-blotter-grid"
            |    [columnDefs]="columnDefs"
            |    [defaultColDef]="defaultColDef"
            |""".trimMargin()
        )

        if (dtoDef.hasDateTimeStringColumn) {
            appendLine("    [dataTypeDefinitions]=\"dataTypeDefinitions\"")
        }

        append(
            $$"""
            |    [rowBuffer]="rowBuffer"
            |    [rowSelection]="rowSelection"
            |    [rowModelType]="rowModelType"
            |""".trimMargin()
        )

        if (!isClientSide) {
            append(
                $$"""
                |    [cacheBlockSize]="cacheBlockSize"
                |    [cacheOverflowSize]="cacheOverflowSize"
                |    [maxConcurrentDatasourceRequests]="maxConcurrentDatasourceRequests"
                |    [infiniteInitialRowCount]="infiniteInitialRowCount"
                |    [maxBlocksInCache]="maxBlocksInCache"
                |    [pagination]="pagination"
                |    [paginationPageSize]="paginationPageSize"
                |    [paginationPageSizeSelector]="paginationPageSizeSelector"
                |""".trimMargin()
            )
        }

        append(
            $$"""
            |    [rowData]="rowData"
            |    [theme]="agGridTheme"
            |    (gridReady)="onGridReady($event)"
            |""".trimMargin()
        )

        if (dtoDef.requiresCellClickedEvent) {
            appendLine($$"    (cellClicked)=\"onCellClicked($event)\"")
        }

        appendLine("></ag-grid-angular>")

        return sourceCode.toString()

    }


    /** The user may not be allowed to add a record, and a toolbar without buttons is left out. */
    private fun renderToolbar(hasRefreshButton: Boolean) {

        val hasAddButton = this.dtoDef.entityCreatePageDef != null

        if (hasRefreshButton) {

            appendLine("<div class=\"maia-blotter-toolbar\">")

            if (hasAddButton) {
                append("""
                    |    @if (addButtonVisible) {
                    |        <button (click)="onAddButtonClicked()" mat-flat-button>Add</button>
                    |    }
                    |""".trimMargin())
            }

            append("""
                |    <button (click)="refresh()" mat-icon-button aria-label="Refresh" data-testid="refresh-button">
                |        <mat-icon>refresh</mat-icon>
                |    </button>
                |</div>
                |""".trimMargin())

        } else if (hasAddButton) {

            append("""
                |@if (addButtonVisible) {
                |    <div class="maia-blotter-toolbar">
                |        <button (click)="onAddButtonClicked()" mat-flat-button>Add</button>
                |    </div>
                |}
                |""".trimMargin())

        }

    }


}
