import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, Injector, input, OnDestroy, OnInit, runInInjectionContext,
    signal, viewChild, WritableSignal
} from '@angular/core';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {DateTime} from 'luxon';
import {ChartData} from '@app/services/amy-project-api';
import {DashboardDateRange} from '@app/state/dashboard-date-range';
import {createIssueTypeSelection} from '@app/state/issue-type-selection';
import {IssueTypeMenu, IssueTypeSummary} from '../issue-type-filter/issue-type-filter';
import {ReleaseMarker, customMarkers, releaseCrossLines, releaseMarkers} from '../release-markers';
import {persistedSet} from '@app/state/persisted-set';
import {ProjectMarkersStore} from '@app/state/project-markers-store';
import {ChartHelp, ChartHelpContent} from '../chart-help/chart-help';
import {StartMoment} from './start-moments';


interface ElapsedTimePoint {
    key: string;
    summary: string;
    issueType: string;
    url: string;
    /** When the issue most recently entered the Done column or a later one. */
    doneAt: Date;
    /** [doneAt] as epoch milliseconds: the x position. */
    doneMs: number;
    /** Calendar days from first entering a Started column (or the Done column) to that moment, to one decimal. */
    days: number;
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
 * The elapsed-time chart shared by the Cycle Time and Lead Time cards: one point per finished issue that has a start
 * moment, at its finishing date (shown in the browser's time zone) and the days from that moment to the finish. Which
 * moment starts the clock is the [startMoment] input; everything else (options menu, releases and date markers, help,
 * percentile lines) is the same. The board's filter does not limit it. Days are worked out here from the timestamps the
 * backend supplies.
 */
@Component({
    selector: 'app-elapsed-time-chart',
    imports: [ChartHelp, IssueTypeMenu, IssueTypeSummary],
    templateUrl: './elapsed-time-chart.html',
    styleUrl: './elapsed-time-chart.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ElapsedTimeChart implements OnInit, OnDestroy {


    readonly data = input.required<ChartData>();


    /** Which moment starts the clock for each issue; the chart measures from there to the issue's most recent entry into Done. */
    readonly startMoment = input.required<StartMoment>();


    /** The card's title, such as "Cycle Time". */
    readonly title = input.required<string>();


    /** The measure's name in lower case, for labels, such as "cycle time". */
    readonly noun = input.required<string>();


    protected readonly capitalisedNoun = computed(() => this.noun().charAt(0).toUpperCase() + this.noun().slice(1));


    /** The card's help dialog content. */
    readonly help = input.required<ChartHelpContent>();


    /** Prefix of the card's test ids, such as "cycle-time"; also keys the remembered date markers. */
    readonly testIdPrefix = input.required<string>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    /** The completion-date range, chosen on the dashboard. */
    private readonly dateRange = inject(DashboardDateRange);


    private readonly projectId = computed(() => this.data().projectId);


    /** Every finished issue that has a start moment (it entered a Backlog, Started or Done column, as the chart's start rule says), before the card's filters. */
    private readonly candidates = computed(() => {
        const points: ElapsedTimePoint[] = [];
        const startMoment = this.startMoment();
        for (const issue of this.data().issues) {
            const startedAt = startMoment(issue);
            if (issue.enteredDoneAt === null || startedAt === null) {
                continue;
            }
            const doneAt = new Date(issue.enteredDoneAt);
            const days = (doneAt.getTime() - Date.parse(startedAt)) / MILLIS_PER_DAY;
            points.push({
                key: issue.key, summary: issue.summary, issueType: issue.issueType, url: issue.url,
                doneAt, doneMs: doneAt.getTime(), days: Math.round(Math.max(days, 0) * 10) / 10,
            });
        }
        return points;
    });


    /** The types the viewer counts: only those among the finished issues are offered, and by default all are. */
    protected readonly issueTypeSelection = createIssueTypeSelection(
        computed(() => this.candidates().map(p => p.issueType)),
        computed(() => this.candidates().map(p => p.issueType)),
        this.projectId
    );


    /** The points plotted: the candidates left after the issue-type filter and the completion-date range. */
    protected readonly points = computed(() => {
        const selected = this.issueTypeSelection.selected();
        const {start, end} = this.dateRange.applied();
        return this.candidates().filter(p =>
            selected.includes(p.issueType) && p.doneMs >= start && p.doneMs <= end
        );
    });


    /** P50, P70, P85 and P95 of the plotted times, or none when there are too few points. */
    protected readonly percentileLines = computed((): PercentileLine[] => {
        const days = this.points().map(p => p.days).sort((a, b) => a - b);
        return days.length < MIN_POINTS_FOR_PERCENTILES ? [] : PERCENTILES.map(percentile => ({percentile, days: nearestRank(days, percentile)}));
    });


    /** Some points but too few for percentile lines (no points at all has its own empty state). */
    protected readonly tooFewForPercentiles = computed(() => this.points().length > 0 && this.points().length < MIN_POINTS_FOR_PERCENTILES);



    /** The x axis' ticks: local midnights, spanning the finishing dates. */
    private readonly ticks = computed(() => dayTicks(this.points().map(p => p.doneMs)));


    /** Whether the viewer marks the board's release dates on the chart. */
    protected readonly showReleases = signal(false);


    /** The releases marked: those dated inside the span the x axis shows. */
    protected readonly releases = computed(() => releaseMarkers(this.data().releases, this.showReleases(), this.place()));


    /** Where a date falls on the x axis, or null when it is outside the span the axis shows. */
    private readonly place = computed(() => {
        const ticks = this.ticks();
        return (date: DateTime) => {
            const at = date.startOf('day').toMillis();
            return at >= ticks[0] && at <= ticks[ticks.length - 1] ? at : null;
        };
    });


    /** The project's defined markers, to choose from in the options menu. */
    protected readonly markerChoices = inject(ProjectMarkersStore).markers;


    /** The keys of the defined markers the viewer chose to show; remembered by the browser. */
    protected chosenMarkers!: WritableSignal<ReadonlySet<string>>;


    private readonly injector = inject(Injector);


    /** The defined markers chosen and in the plotted span. */
    protected readonly dateMarkers = computed(() => customMarkers(this.markerChoices(), this.chosenMarkers(), this.place()));


    constructor() {

        effect(() => this.draw(this.points(), this.percentileLines(), [...this.releases(), ...this.dateMarkers()]));

    }


    ngOnInit(): void {
        // Inputs are only readable from here on, and the remembered choice is keyed by the card's prefix
        this.chosenMarkers = runInInjectionContext(this.injector, () => persistedSet(`amy.chart-markers.${this.testIdPrefix()}`));
    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    protected formatDate(date: Date): string {
        return date.toLocaleDateString();
    }


    private draw(points: ElapsedTimePoint[], lines: PercentileLine[], releases: ReleaseMarker<number>[]): void {

        const ticks = this.ticks();
        // Headroom above the longest point, so a marker never sits on the plot's top edge where it cannot be hovered
        const maxDays = Math.ceil(Math.max(0, ...points.map(p => p.days))) + 1;

        const options: AgCartesianChartOptions = {
            container: this.container().nativeElement,
            data: points,
            legend: {enabled: false},
            series: [{
                type: 'scatter',
                xKey: 'doneMs',
                yKey: 'days',
                size: 9,
                fillOpacity: 0.75,
                tooltip: {
                    renderer: ({datum}: {datum: ElapsedTimePoint}) => ({
                        heading: datum.key,
                        data: [
                            {label: 'Summary', value: datum.summary},
                            {label: 'Days', value: `${datum.days}`},
                            {label: 'Finished', value: datum.doneAt.toLocaleDateString()},
                        ],
                    }),
                },
                listeners: {
                    // A click opens the issue in Jira in a new tab
                    seriesNodeClick: (event: {datum: ElapsedTimePoint}) => {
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
                    crossLines: releaseCrossLines(releases),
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
