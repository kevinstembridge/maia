import {ChangeDetectionStrategy, Component, input, model} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatMenuModule} from '@angular/material/menu';
import {ThroughputGrouping} from '@app/state/weekly-throughput';


/**
 * The options button of a card header whose only option is the period it groups by, weekly or monthly. Test ids are
 * `<testIdPrefix>-options`, `<testIdPrefix>-group-week` and `<testIdPrefix>-group-month`.
 */
@Component({
    selector: 'app-grouping-menu',
    imports: [MatButtonModule, MatIconModule, MatMenuModule],
    template: `
        <button mat-icon-button type="button" [matMenuTriggerFor]="menu" aria-label="Options" title="Options"
                [attr.data-testid]="testIdPrefix() + '-options'">
            <mat-icon>tune</mat-icon>
        </button>
        <mat-menu #menu="matMenu">
            <button mat-menu-item type="button" [matMenuTriggerFor]="groupingMenu" [attr.data-testid]="testIdPrefix() + '-group-by'">
                Group by
            </button>
        </mat-menu>
        <mat-menu #groupingMenu="matMenu">
            @for (option of groupings; track option.value) {
                <button mat-menu-item type="button" role="menuitemradio"
                        [attr.aria-checked]="grouping() === option.value"
                        [attr.data-testid]="testIdPrefix() + '-group-' + option.value"
                        (click)="grouping.set(option.value)">
                    <mat-icon>{{ grouping() === option.value ? 'radio_button_checked' : 'radio_button_unchecked' }}</mat-icon>
                    {{ option.label }}
                </button>
            }
        </mat-menu>
    `,
    styles: ':host {display: contents}',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GroupingMenu {

    readonly grouping = model.required<ThroughputGrouping>();

    readonly testIdPrefix = input.required<string>();

    protected readonly groupings: {value: ThroughputGrouping, label: string}[] = [
        {value: 'week', label: 'Weekly'},
        {value: 'month', label: 'Monthly'},
    ];

}
