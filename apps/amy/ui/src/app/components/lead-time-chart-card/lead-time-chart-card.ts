import {ChangeDetectionStrategy, Component, computed, input} from '@angular/core';
import {ChartData} from '@app/services/amy-project-api';
import {BOARD_CHANGED_MESSAGE} from '@app/state/board-changed-message';
import {LEAD_TIME_HELP} from '../chart-help/chart-help-content';
import {ElapsedTimeChart} from '../elapsed-time-chart/elapsed-time-chart';
import {leadTimeStart} from '../elapsed-time-chart/start-moments';


/**
 * The Lead Time card: the shared elapsed-time chart, measured from when the work is first accepted into a Backlog column.
 * When a Backlog column the project holds is no longer on the board, the start cannot be trusted, so the card says the
 * board changed instead of drawing the chart; the other cards carry on.
 */
@Component({
    selector: 'app-lead-time-chart-card',
    imports: [ElapsedTimeChart],
    template: `
        @if (backlogLost()) {
            <section class="board-changed" data-testid="lead-time-card">
                <h2>Lead Time</h2>
                <p class="alert" role="alert" data-testid="lead-time-board-changed">{{ boardChangedMessage }}</p>
            </section>
        } @else {
            <app-elapsed-time-chart [data]="data()" [startMoment]="startMoment" [help]="help" title="Lead Time" noun="lead time" testIdPrefix="lead-time"/>
        }
    `,
    styles: `
        :host {display: contents}
        .board-changed {box-sizing: border-box; height: 100%; padding: 1rem; border: 1px solid var(--mat-sys-outline-variant); border-radius: 8px}
        h2 {margin: 0}
    `,
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LeadTimeChartCard {

    readonly data = input.required<ChartData>();

    /** Whether the board has lost a Backlog column (absent in data cached before version 5, which then has none). */
    protected readonly backlogLost = computed(() => ((this.data().missingBacklogColumns as string[] | undefined) ?? []).length > 0);

    protected readonly startMoment = leadTimeStart;

    protected readonly help = LEAD_TIME_HELP;

    protected readonly boardChangedMessage = BOARD_CHANGED_MESSAGE;

}
