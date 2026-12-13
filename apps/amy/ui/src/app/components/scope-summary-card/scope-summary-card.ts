import {ChangeDetectionStrategy, Component, input} from '@angular/core';
import {ScopeSummary} from '@app/services/amy-project-api';


/** The "In scope" preview beside the create and settings forms: how many issues the filter (or the board alone) scopes. */
@Component({
    selector: 'app-scope-summary-card',
    templateUrl: './scope-summary-card.html',
    styleUrl: './scope-summary-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ScopeSummaryCard {


    readonly summary = input<ScopeSummary | null>(null);


    /** The chosen Jira filter's JQL, shown read-only; empty when there is no filter or Jira cannot show it. */
    readonly filterJql = input<string | null>(null);


}
