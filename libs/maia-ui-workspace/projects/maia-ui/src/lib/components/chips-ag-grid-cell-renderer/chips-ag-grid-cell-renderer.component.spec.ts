import {TestBed} from '@angular/core/testing';
import {ICellRendererParams} from 'ag-grid-community';
import {ChipsAgGridCellRendererComponent} from './chips-ag-grid-cell-renderer.component';

describe('ChipsAgGridCellRendererComponent', () => {

    it('has the classes of the Styling contract', () => {
        const fixture = TestBed.createComponent(ChipsAgGridCellRendererComponent);
        fixture.componentInstance.agInit({value: [{displayName: 'Red'}, {displayName: 'Blue'}]} as ICellRendererParams);
        fixture.detectChanges();

        const chips = (fixture.nativeElement as HTMLElement).querySelectorAll('.maia-chips > .maia-chip');
        expect(Array.from(chips).map(e => e.textContent)).toEqual(['Red', 'Blue']);
    });

});
