import {Component, ChangeDetectionStrategy} from '@angular/core';
import {ICellRendererAngularComp} from 'ag-grid-angular';
import {ICellRendererParams} from 'ag-grid-community';


@Component({
    imports: [],
    template: `
        <div class="maia-chips">
            @for (item of items; track item.displayName) {
                <span class="maia-chip">{{item.displayName}}</span>
            }
        </div>
    `,
    changeDetection: ChangeDetectionStrategy.Eager,
})
export class ChipsAgGridCellRendererComponent implements ICellRendererAngularComp {


    items: { displayName: string }[] = [];


    agInit(params: ICellRendererParams): void {
        this.items = params.value ?? [];
    }


    refresh(_params: ICellRendererParams): boolean {
        return false;
    }


}
