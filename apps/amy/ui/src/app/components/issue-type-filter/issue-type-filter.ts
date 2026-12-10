import {ChangeDetectionStrategy, Component, input, model} from '@angular/core';
import {MatBadgeModule} from '@angular/material/badge';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatMenuModule} from '@angular/material/menu';
import {IssueTypeSelection} from '@app/state/issue-type-selection';
import {ThroughputGrouping} from '@app/state/weekly-throughput';


/**
 * The "Showing X of Y issue types" line of a card header, with the link that returns to the default selection. Test ids are
 * `<testIdPrefix>-filter-summary` and `<testIdPrefix>-filter-<resetLabel in lower case>`.
 */
@Component({
    selector: 'app-issue-type-summary',
    templateUrl: './issue-type-summary.html',
    styleUrl: './issue-type-filter.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class IssueTypeSummary {

    readonly selection = input.required<IssueTypeSelection>();

    readonly testIdPrefix = input.required<string>();

    /** The text of the link that returns to the default selection: "Reset" or "Clear". */
    readonly resetLabel = input<'Reset' | 'Clear'>('Reset');

}


/**
 * The options button of a card header, with its "Issue types" menu of checkable types. Test ids are
 * `<testIdPrefix>-options` and `<testIdPrefix>-issue-types`. A card that groups by period binds [grouping], which adds a
 * "Group by" submenu (test ids `<testIdPrefix>-group-by`, `<testIdPrefix>-group-week` and `<testIdPrefix>-group-month`).
 */
@Component({
    selector: 'app-issue-type-menu',
    imports: [MatBadgeModule, MatButtonModule, MatIconModule, MatMenuModule],
    templateUrl: './issue-type-menu.html',
    styles: ':host {display: contents}',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class IssueTypeMenu {

    readonly selection = input.required<IssueTypeSelection>();

    readonly testIdPrefix = input.required<string>();

    /** The period the card groups by; leave unbound for a card that does not group. */
    readonly grouping = model<ThroughputGrouping | null>(null);

    protected readonly groupings: {value: ThroughputGrouping, label: string}[] = [
        {value: 'week', label: 'Weekly'},
        {value: 'month', label: 'Monthly'},
    ];

}
