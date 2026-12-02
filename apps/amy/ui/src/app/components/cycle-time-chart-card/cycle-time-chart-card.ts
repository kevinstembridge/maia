import {ChangeDetectionStrategy, Component, computed, effect, ElementRef, input, OnDestroy, viewChild} from '@angular/core';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {ChartData} from '@app/services/amy-project-api';


interface CycleTimePoint {
    key: string;
    summary: string;
    issueType: string;
    url: string;
    /** When the issue most recently entered the Done column or a later one. */
    doneAt: Date;
    /** [doneAt] as epoch milliseconds: the x position. */
    doneMs: number;
    /** Calendar days from first entering the Start column (or later) to that moment, to one decimal. */
    cycleDays: number;
}


// Registering again is harmless; the card must not rely on another card having done it
ModuleRegistry.registerModules([AllCommunityModule]);


const MILLIS_PER_DAY = 24 * 60 * 60 * 1000;


/**
 * Tick positions at local midnights, a day either side of the finishing dates and spaced so there are about six. (A
 * time axis is not used: the number axis with these ticks keeps the dates in the browser's time zone and is the same
 * kind of axis as the ageing chart's.)
 */
function dayTicks(times: number[]): number[] {

    const today = new Date();
    const first = new Date(times.length ? Math.min(...times) : today.getTime() - 14 * MILLIS_PER_DAY);
    const last = new Date(times.length ? Math.max(...times) : today.getTime());

    const start = new Date(first.getFullYear(), first.getMonth(), first.getDate() - 1);
    const end = new Date(last.getFullYear(), last.getMonth(), last.getDate() + 2);

    const days = Math.round((end.getTime() - start.getTime()) / MILLIS_PER_DAY);
    const step = Math.max(1, Math.ceil(days / 6));

    const ticks: number[] = [];
    for (let d = 0; d <= days; d += step) {
        ticks.push(new Date(start.getFullYear(), start.getMonth(), start.getDate() + d).getTime());
    }
    if (ticks.length < 2) {
        ticks.push(end.getTime());
    }
    return ticks;

}


/**
 * The cycle time chart: one point per finished issue that spent time in progress, at its finishing date (shown in the
 * browser's time zone) and its cycle time in days. The board's filter does not limit it. Issues that went straight to
 * done are counted, not plotted. Cycle times are worked out here from the timestamps the backend supplies.
 */
@Component({
    selector: 'app-cycle-time-chart-card',
    templateUrl: './cycle-time-chart-card.html',
    styleUrl: './cycle-time-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CycleTimeChartCard implements OnDestroy {


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    protected readonly points = computed(() => {
        const points: CycleTimePoint[] = [];
        for (const issue of this.data().issues) {
            if (!issue.everInProgress || issue.enteredDoneOrLaterAt === null || issue.enteredStartOrLaterAt === null) {
                continue;
            }
            const doneAt = new Date(issue.enteredDoneOrLaterAt);
            const days = (doneAt.getTime() - Date.parse(issue.enteredStartOrLaterAt)) / MILLIS_PER_DAY;
            points.push({
                key: issue.key, summary: issue.summary, issueType: issue.issueType, url: issue.url,
                doneAt, doneMs: doneAt.getTime(), cycleDays: Math.round(Math.max(days, 0) * 10) / 10,
            });
        }
        return points;
    });


    /** Issues now done that never spent time in progress. Not plotted; a whole-project figure. */
    protected readonly neverInProgress = computed(() => this.data().neverInProgressCount);


    constructor() {

        effect(() => this.draw(this.points()));

    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    protected formatDate(date: Date): string {
        return date.toLocaleDateString();
    }


    private draw(points: CycleTimePoint[]): void {

        const ticks = dayTicks(points.map(p => p.doneMs));
        // Headroom above the longest point, so a marker never sits on the plot's top edge where it cannot be hovered
        const maxDays = Math.ceil(Math.max(0, ...points.map(p => p.cycleDays))) + 1;

        const options: AgCartesianChartOptions = {
            container: this.container().nativeElement,
            data: points,
            legend: {enabled: false},
            series: [{
                type: 'scatter',
                xKey: 'doneMs',
                yKey: 'cycleDays',
                size: 9,
                fillOpacity: 0.75,
                tooltip: {
                    renderer: ({datum}: {datum: CycleTimePoint}) => ({
                        heading: datum.key,
                        data: [
                            {label: 'Summary', value: datum.summary},
                            {label: 'Cycle time (days)', value: `${datum.cycleDays}`},
                            {label: 'Finished', value: datum.doneAt.toLocaleDateString()},
                        ],
                    }),
                },
                listeners: {
                    // A click opens the issue in Jira in a new tab
                    seriesNodeClick: (event: {datum: CycleTimePoint}) => {
                        window.open(event.datum.url, '_blank', 'noopener,noreferrer');
                    },
                },
            }],
            axes: {
                x: {
                    type: 'number',
                    position: 'bottom',
                    min: ticks[0],
                    max: ticks[ticks.length - 1],
                    interval: {values: ticks},
                    label: {formatter: ({value}) => new Date(value as number).toLocaleDateString(undefined, {month: 'short', day: 'numeric'})},
                    title: {text: 'Finished'},
                    gridLine: {enabled: false},
                },
                y: {
                    type: 'number',
                    position: 'left',
                    min: 0,
                    max: maxDays,
                    title: {text: 'Cycle time (days)'},
                },
            },
        };

        if (this.chart) {
            this.chart.update(options);
        } else {
            this.chart = AgCharts.create(options);
        }

    }


}
