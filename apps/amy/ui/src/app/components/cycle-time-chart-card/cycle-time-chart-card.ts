import {ChangeDetectionStrategy, Component, input} from '@angular/core';
import {ChartData} from '@app/services/amy-project-api';
import {CYCLE_TIME_HELP} from '../chart-help/chart-help-content';
import {ElapsedTimeChart} from '../elapsed-time-chart/elapsed-time-chart';
import {cycleTimeStart} from '../elapsed-time-chart/start-moments';


/** The Cycle Time card: the shared elapsed-time chart, measured from when work begins. */
@Component({
    selector: 'app-cycle-time-chart-card',
    imports: [ElapsedTimeChart],
    template: `
        <app-elapsed-time-chart [data]="data()" [startMoment]="startMoment" [help]="help" title="Cycle Time" noun="cycle time" testIdPrefix="cycle-time"/>
    `,
    styles: ':host {display: contents}',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CycleTimeChartCard {

    readonly data = input.required<ChartData>();

    protected readonly startMoment = cycleTimeStart;

    protected readonly help = CYCLE_TIME_HELP;

}
