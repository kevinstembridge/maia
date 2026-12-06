import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, input, OnDestroy, signal, untracked, viewChild
} from '@angular/core';
import {MatBadgeModule} from '@angular/material/badge';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatMenuModule} from '@angular/material/menu';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {ChartData} from '@app/services/amy-project-api';
import {DashboardDateRange} from '@app/state/dashboard-date-range';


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


const PERCENTILES = [50, 70, 85, 95];


/** Percentile lines are drawn only from this many plotted points, so they are never shown for a handful of issues. */
const MIN_POINTS_FOR_PERCENTILES = 5;


interface PercentileLine {
    percentile: number;
    /** An actual observed cycle time, in days. */
    days: number;
}


/** The nearest-rank percentile: with N values sorted ascending, the value at rank ceil(P / 100 x N). */
function nearestRank(sortedAscending: number[], percentile: number): number {
    const rank = Math.ceil((percentile / 100) * sortedAscending.length);
    return sortedAscending[Math.max(rank, 1) - 1];
}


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
    // The last tick must reach the end, or the points after it would fall off the axis
    for (let d = 0; ; d += step) {
        ticks.push(new Date(start.getFullYear(), start.getMonth(), start.getDate() + d).getTime());
        if (d >= days) {
            break;
        }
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
    imports: [MatBadgeModule, MatButtonModule, MatIconModule, MatMenuModule],
    templateUrl: './cycle-time-chart-card.html',
    styleUrl: './cycle-time-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CycleTimeChartCard implements OnDestroy {


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    /** The chosen issue types; null means all. */
    protected readonly selectedTypes = signal<string[] | null>(null);


    /** The completion-date range, chosen on the dashboard. */
    private readonly dateRange = inject(DashboardDateRange);


    private readonly projectId = computed(() => this.data().projectId);


    /** Every finished issue that was in progress at some point, before the card's filters. */
    private readonly candidates = computed(() => {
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


    /** Only the issue types among the finished issues are offered. */
    protected readonly issueTypes = computed(() => [...new Set(this.candidates().map(p => p.issueType))].sort());


    /** How many of the issue types present are currently hidden by the filter; 0 when none is. */
    protected readonly hiddenTypeCount = computed(() => {
        const selected = this.selectedTypes();
        return selected === null ? 0 : this.issueTypes().filter(t => !selected.includes(t)).length;
    });


    protected clearTypeFilter(): void {
        this.selectedTypes.set(null);
    }


    /** The points plotted: the candidates left after the issue-type filter and the completion-date range. */
    protected readonly points = computed(() => {
        const selected = this.selectedTypes();
        const {start, end} = this.dateRange.applied();
        return this.candidates().filter(p =>
            (selected === null || selected.includes(p.issueType)) && p.doneMs >= start && p.doneMs <= end
        );
    });


    /** P50, P70, P85 and P95 of the plotted cycle times, or none when there are too few points. */
    protected readonly percentileLines = computed((): PercentileLine[] => {
        const days = this.points().map(p => p.cycleDays).sort((a, b) => a - b);
        return days.length < MIN_POINTS_FOR_PERCENTILES ? [] : PERCENTILES.map(percentile => ({percentile, days: nearestRank(days, percentile)}));
    });


    /** Some points but too few for percentile lines (no points at all has its own empty state). */
    protected readonly tooFewForPercentiles = computed(() => this.points().length > 0 && this.points().length < MIN_POINTS_FOR_PERCENTILES);



    constructor() {

        // Another project starts with every type
        effect(() => {
            this.projectId();
            untracked(() => this.selectedTypes.set(null));
        });

        effect(() => this.draw(this.points(), this.percentileLines()));

    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    protected isTypeSelected(type: string): boolean {
        return (this.selectedTypes() ?? this.issueTypes()).includes(type);
    }


    protected toggleType(type: string): void {
        const current = this.selectedTypes() ?? this.issueTypes();
        const types = current.includes(type) ? current.filter(t => t !== type) : [...current, type];
        this.selectedTypes.set(types.length === this.issueTypes().length ? null : types);
    }


    protected formatDate(date: Date): string {
        return date.toLocaleDateString();
    }


    private draw(points: CycleTimePoint[], lines: PercentileLine[]): void {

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
                            {label: 'Days', value: `${datum.cycleDays}`},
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
                    gridLine: {enabled: false},
                },
                y: {
                    type: 'number',
                    position: 'left',
                    min: 0,
                    max: maxDays,
                    title: {text: 'Days'},
                    crossLines: lines.map(line => ({
                        type: 'line' as const,
                        value: line.days,
                        stroke: '#b45309',
                        strokeWidth: 1.5,
                        lineDash: [6, 4],
                        label: {text: `P${line.percentile}: ${line.days} days`, position: 'right' as const, fontSize: 11},
                    })),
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
