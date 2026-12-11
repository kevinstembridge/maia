import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, HostListener, inject, input, OnDestroy, signal, viewChild
} from '@angular/core';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {MatDialog} from '@angular/material/dialog';
import {DateTime} from 'luxon';
import {ChartData, ChartIssue} from '@app/services/amy-project-api';
import {INTERACTIVE_TOOLTIP, weekTooltipHeading} from '../chart-tooltip';
import {DashboardDateRange} from '@app/state/dashboard-date-range';
import {ThroughputGrouping} from '@app/state/weekly-throughput';
import {ReleaseMarker, customMarkers, releaseCrossLines, releaseMarkers} from '../release-markers';
import {GroupingMenu} from '../grouping-menu/grouping-menu';
import {WeekTicket, WeekTicketsDialog, WeekTicketsDialogData} from '../week-tickets-dialog/week-tickets-dialog';
import {persistedSet} from '@app/state/persisted-set';
import {ProjectMarkersStore} from '@app/state/project-markers-store';
import {ChartHelp} from '../chart-help/chart-help';
import {CORRECTNESS_HELP} from '../chart-help/chart-help-content';


/** One plotted week: Correctness is non-bugs finished over non-bugs finished plus bugs logged. */
interface CorrectnessWeek {
    /** The week's Monday, as a yyyy-MM-dd date in the browser's time zone. */
    monday: string;
    /** [monday] at local midnight as epoch milliseconds: the x position. */
    mondayMs: number;
    nonBugsFinished: number;
    bugsLogged: number;
    /** Whole percent, rounded, for display. */
    percent: number;
    /** The same percentage unrounded (0 to 100); this is what is plotted. */
    percentExact: number;
    /** The tickets counted, for the week's dialog. */
    nonBugTickets: WeekTicket[];
    bugTickets: WeekTicket[];
}


/** Half of a period's length, for the room either side of the plot; a month is taken as 30 days. */
const HALF_PERIOD_MS: Record<ThroughputGrouping, number> = {week: 3.5 * 86_400_000, month: 15 * 86_400_000};


// Registering again is harmless; the card must not rely on another card having done it
ModuleRegistry.registerModules([AllCommunityModule]);


/** A bug is an issue whose Jira type is named "Bug", in any letter case. */
function isBug(issueType: string): boolean {
    return issueType.toLowerCase() === 'bug';
}


/**
 * The Correctness chart: per week (Monday to Sunday, in the browser's time zone) or, as the options menu chooses, per calendar month, the share of counted issues that are
 * not bugs. A bug counts on the day it was logged, whatever its state now; any other issue counts on the day it most
 * recently entered the Done column or a later one, and counts nowhere until it has. The board's filter does not limit
 * it. A week with nothing counted is left out, so the line has a gap there rather than a 0% or 100% point.
 */
@Component({
    selector: 'app-correctness-chart-card',
    imports: [ChartHelp, GroupingMenu],
    templateUrl: './correctness-chart-card.html',
    styleUrl: './correctness-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CorrectnessChartCard implements OnDestroy {


    protected readonly help = CORRECTNESS_HELP;


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    private readonly dialog = inject(MatDialog);


    /** The dashboard's date range, shared with the cycle time chart. */
    private readonly dateRange = inject(DashboardDateRange);


    /** The period each point covers, chosen in the options menu. */
    protected readonly grouping = signal<ThroughputGrouping>('week');


    /** The weeks (or months) plotted, oldest first; periods with nothing counted are absent. */
    protected readonly weeks = computed((): CorrectnessWeek[] => {

        const grouping = this.grouping();
        const {start, end} = this.dateRange.applied();
        const counts = new Map<string, {monday: DateTime; nonBugs: WeekTicket[]; bugs: WeekTicket[]}>();

        const count = (timestamp: string, bug: boolean, issue: ChartIssue) => {
            const at = DateTime.fromISO(timestamp);
            if (at.toMillis() < start || at.toMillis() > end) {
                return;
            }
            const monday = at.startOf(grouping);
            const key = monday.toISODate()!;
            const entry = counts.get(key) ?? {monday, nonBugs: [], bugs: []};
            const ticket: WeekTicket = {
                key: issue.key, summary: issue.summary, url: issue.url, countedAt: timestamp,
                countedLabel: at.toLocaleString(DateTime.DATE_MED),
            };
            (bug ? entry.bugs : entry.nonBugs).push(ticket);
            counts.set(key, entry);
        };

        for (const issue of this.data().issues) {
            if (isBug(issue.issueType)) {
                count(issue.createdAt, true, issue);
            } else if (issue.enteredDoneOrLaterAt !== null) {
                count(issue.enteredDoneOrLaterAt, false, issue);
            }
        }

        return [...counts.values()]
            .sort((a, b) => a.monday.toMillis() - b.monday.toMillis())
            .map(({monday, nonBugs, bugs}) => {
                const percentExact = (nonBugs.length / (nonBugs.length + bugs.length)) * 100;
                return {
                    monday: monday.toISODate()!, mondayMs: monday.toMillis(),
                    nonBugsFinished: nonBugs.length, bugsLogged: bugs.length, percent: Math.round(percentExact), percentExact,
                    nonBugTickets: nonBugs, bugTickets: bugs,
                };
            });

    });


    /** Whether the viewer marks the board's release dates on the chart. */
    protected readonly showReleases = signal(false);


    /** The releases marked: those dated inside the span the x axis shows. */
    protected readonly releases = computed(() => releaseMarkers(this.data().releases, this.showReleases(), this.place()));


    /** Where a date falls on the x axis, or null when it is outside the span the axis shows. */
    private readonly place = computed(() => {
        const weeks = this.weeks();
        const half = HALF_PERIOD_MS[this.grouping()];
        const first = weeks.length ? weeks[0].mondayMs - half : 0;
        const last = weeks.length ? weeks[weeks.length - 1].mondayMs + half : -1;
        return (date: DateTime) => {
            const at = date.startOf('day').toMillis();
            return at >= first && at <= last ? at : null;
        };
    });


    /** The project's defined markers, to choose from in the options menu. */
    protected readonly markerChoices = inject(ProjectMarkersStore).markers;


    /** The keys of the defined markers the viewer chose to show; remembered by the browser. */
    protected readonly chosenMarkers = persistedSet('amy.chart-markers.correctness');


    /** The defined markers chosen and in the plotted span. */
    protected readonly dateMarkers = computed(() => customMarkers(this.markerChoices(), this.chosenMarkers(), this.place()));


    constructor() {
        effect(() => this.draw(this.weeks(), [...this.releases(), ...this.dateMarkers()]));
    }


    /** The tooltip is HTML outside this card, so its icon is found by its data attribute and keyed by the week's Monday. */
    @HostListener('document:click', ['$event'])
    protected onDocumentClick(event: MouseEvent): void {
        const icon = (event.target as Element | null)?.closest?.('[data-correctness-week]');
        const monday = icon?.getAttribute('data-correctness-week');
        const week = this.weeks().find(w => w.monday === monday);
        if (week) {
            this.openWeek(week);
        }
    }


    /** "Week" or "Month", for the headings of a point. */
    private periodName(): string {
        return this.grouping() === 'month' ? 'Month' : 'Week';
    }


    private openWeek(week: CorrectnessWeek): void {
        const data: WeekTicketsDialogData = {
            title: `${this.periodName()} of ${DateTime.fromMillis(week.mondayMs).toLocaleString(DateTime.DATE_MED)} · ${week.percent}%`,
            groups: [
                {key: 'non-bugs', heading: 'Non-bugs finished', tickets: week.nonBugTickets},
                {key: 'bugs', heading: 'Bugs logged', tickets: week.bugTickets},
            ],
        };
        this.dialog.open(WeekTicketsDialog, {data});
    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    /**
     * The chart's rows: the counted weeks, with a row of no value for each empty week between them, since the line
     * would otherwise join the weeks either side of it instead of breaking.
     */
    private withGaps(weeks: CorrectnessWeek[], grouping: ThroughputGrouping): Array<Partial<CorrectnessWeek> & {mondayMs: number}> {

        const rows: Array<Partial<CorrectnessWeek> & {mondayMs: number}> = [];
        for (const week of weeks) {
            if (rows.length > 0) {
                let monday = DateTime.fromMillis(rows[rows.length - 1].mondayMs).plus({[`${grouping}s`]: 1}).startOf(grouping);
                while (monday.toMillis() < week.mondayMs) {
                    rows.push({mondayMs: monday.toMillis()});
                    monday = monday.plus({[`${grouping}s`]: 1}).startOf(grouping);
                }
            }
            rows.push(week);
        }
        return rows;

    }


    private draw(weeks: CorrectnessWeek[], releases: ReleaseMarker<number>[]): void {

        const grouping = this.grouping();
        const half = HALF_PERIOD_MS[grouping];
        const labelFormat = grouping === 'month' ? {month: 'short', year: 'numeric'} as const : {month: 'short', day: 'numeric'} as const;

        const options: AgCartesianChartOptions = {
            container: this.container().nativeElement,
            data: this.withGaps(weeks, grouping),
            legend: {enabled: false},
            series: [{
                type: 'line',
                xKey: 'mondayMs',
                yKey: 'percentExact',
                marker: {enabled: true, size: 9},
                tooltip: {
                    ...INTERACTIVE_TOOLTIP,
                    renderer: ({datum}: {datum: CorrectnessWeek}) => {
                        const week = DateTime.fromMillis(datum.mondayMs).toLocaleString(labelFormat);
                        const nonBugs = `${datum.nonBugsFinished} ${datum.nonBugsFinished === 1 ? 'non-bug' : 'non-bugs'} finished`;
                        const bugs = `${datum.bugsLogged} ${datum.bugsLogged === 1 ? 'bug' : 'bugs'} logged`;
                        return `<div class="ag-charts-tooltip-content correctness-tooltip-body">`
                            + weekTooltipHeading(`${this.periodName()} of ${week}`, datum.monday, 'data-correctness-week', 'correctness-week-details')
                            + `<div class="correctness-tooltip-row">${datum.percent}%</div>`
                            + `<div class="correctness-tooltip-row">${nonBugs}</div>`
                            + `<div class="correctness-tooltip-row">${bugs}</div></div>`;
                    },
                },
                listeners: {
                    seriesNodeClick: (event: {datum: CorrectnessWeek}) => {
                        const week = this.weeks().find(w => w.mondayMs === event.datum.mondayMs);
                        if (week) {
                            this.openWeek(week);
                        }
                    },
                },
            }],
            axes: {
                x: {
                    type: 'number',
                    position: 'bottom',
                    nice: false,
                    // Half a period of room either side, or the first and last markers sit on the plot's edge and only half of each can be hovered
                    ...(weeks.length > 0 ? {min: weeks[0].mondayMs - half, max: weeks[weeks.length - 1].mondayMs + half} : {}),
                    label: {formatter: ({value}) => new Date(value as number).toLocaleDateString(undefined, labelFormat)},
                    gridLine: {enabled: false},
                    crossLines: releaseCrossLines(releases),
                },
                y: {
                    type: 'number',
                    position: 'left',
                    // A little room above 100% and below 0%, for the same reason as the x axis; the ticks stay at 0 to 100
                    min: -5,
                    max: 105,
                    nice: false,
                    interval: {values: [0, 25, 50, 75, 100]},
                    title: {text: 'Correctness'},
                    label: {formatter: ({value}) => `${value}%`},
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
