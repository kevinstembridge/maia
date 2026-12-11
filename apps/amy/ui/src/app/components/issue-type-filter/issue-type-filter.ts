import {ChangeDetectionStrategy, Component, input, model} from '@angular/core';
import {MatBadgeModule} from '@angular/material/badge';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatMenuModule} from '@angular/material/menu';
import {ProjectMarker} from '@app/services/amy-project-api';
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
 * `<testIdPrefix>-options` and `<testIdPrefix>-issue-types`. A card with a date axis binds [showReleases], which adds a "Release dates" checkbox (test id `<testIdPrefix>-releases`). A card that groups by period binds [grouping], which adds a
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

    /** Whether the card marks Jira release dates; leave unbound for a card without a date axis. */
    readonly showReleases = model<boolean | null>(null);


    /** The project's defined date markers; leave unbound for a card without a date axis. */
    readonly markers = input<ProjectMarker[] | null>(null);

    /** The ids of the defined markers the card shows. */
    readonly chosenMarkers = model<ReadonlySet<string>>(new Set());

    protected toggleMarker(id: string): void {
        const next = new Set(this.chosenMarkers());
        if (!next.delete(id)) {
            next.add(id);
        }
        this.chosenMarkers.set(next);
    }

    protected readonly groupings: {value: ThroughputGrouping, label: string}[] = [
        {value: 'week', label: 'Weekly'},
        {value: 'month', label: 'Monthly'},
    ];

}
