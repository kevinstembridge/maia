import {ChangeDetectionStrategy, Component, input} from '@angular/core';
import {MatBadgeModule} from '@angular/material/badge';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatMenuModule} from '@angular/material/menu';
import {IssueTypeSelection} from '@app/state/issue-type-selection';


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
 * `<testIdPrefix>-options` and `<testIdPrefix>-issue-types`.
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

}
