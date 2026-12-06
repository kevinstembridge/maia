import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, HostListener, inject, input, OnDestroy, viewChild
} from '@angular/core';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {MatDialog} from '@angular/material/dialog';
import {DateTime} from 'luxon';
import {ChartData, ChartIssue} from '@app/services/amy-project-api';
import {DashboardDateRange} from '@app/state/dashboard-date-range';
import {CorrectnessTicket, CorrectnessWeekDialog, CorrectnessWeekDialogData} from '../correctness-week-dialog/correctness-week-dialog';


/** One plotted week: Correctness is non-bugs finished over non-bugs finished plus bugs logged. */
interface CorrectnessWeek {
    /** The week's Monday, as a yyyy-MM-dd date in the browser's time zone. */
    monday: string;
    /** [monday] at local midnight as epoch milliseconds: the x position. */
    mondayMs: number;
    nonBugsFinished: number;
    bugsLogged: number;
    /** Whole percent, rounded; the plotted value keeps its fraction in [ratio]. */
    percent: number;
    /** 0 to 100, unrounded. */
    ratio: number;
    /** The tickets counted, for the week's dialog. */
    nonBugTickets: CorrectnessTicket[];
    bugTickets: CorrectnessTicket[];
}


const HALF_WEEK_MS = 3.5 * 24 * 60 * 60 * 1000;


// Registering again is harmless; the card must not rely on another card having done it
ModuleRegistry.registerModules([AllCommunityModule]);


/** A bug is an issue whose Jira type is named "Bug", in any letter case. */
function isBug(issueType: string): boolean {
    return issueType.toLowerCase() === 'bug';
}


/**
 * The Correctness chart: per week (Monday to Sunday, in the browser's time zone), the share of counted issues that are
 * not bugs. A bug counts on the day it was logged, whatever its state now; any other issue counts on the day it most
 * recently entered the Done column or a later one, and counts nowhere until it has. The board's filter does not limit
 * it. A week with nothing counted is left out, so the line has a gap there rather than a 0% or 100% point.
 */
@Component({
    selector: 'app-correctness-chart-card',
    templateUrl: './correctness-chart-card.html',
    styleUrl: './correctness-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CorrectnessChartCard implements OnDestroy {


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    private readonly dialog = inject(MatDialog);


    /** The dashboard's date range, shared with the cycle time chart. */
    private readonly dateRange = inject(DashboardDateRange);


    /** The weeks plotted, oldest first; weeks with nothing counted are absent. */
    protected readonly weeks = computed((): CorrectnessWeek[] => {

        const {start, end} = this.dateRange.applied();
        const counts = new Map<string, {monday: DateTime; nonBugs: CorrectnessTicket[]; bugs: CorrectnessTicket[]}>();

        const count = (timestamp: string, bug: boolean, issue: ChartIssue) => {
            const at = DateTime.fromISO(timestamp);
            if (at.toMillis() < start || at.toMillis() > end) {
                return;
            }
            const monday = at.startOf('week');
            const key = monday.toISODate()!;
            const entry = counts.get(key) ?? {monday, nonBugs: [], bugs: []};
            const ticket: CorrectnessTicket = {
                key: issue.key, summary: issue.summary, url: issue.url, countedAt: timestamp,
                countedLabel: at.toFormat('d MMM yyyy', {locale: 'en-GB'}),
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
                const ratio = (nonBugs.length / (nonBugs.length + bugs.length)) * 100;
                return {
                    monday: monday.toISODate()!, mondayMs: monday.toMillis(),
                    nonBugsFinished: nonBugs.length, bugsLogged: bugs.length, percent: Math.round(ratio), ratio,
                    nonBugTickets: nonBugs, bugTickets: bugs,
                };
            });

    });


    constructor() {
        effect(() => this.draw(this.weeks()));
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


    private openWeek(week: CorrectnessWeek): void {
        const data: CorrectnessWeekDialogData = {
            label: DateTime.fromMillis(week.mondayMs).toFormat('d MMM yyyy', {locale: 'en-GB'}),
            percent: week.percent,
            nonBugsFinished: week.nonBugTickets,
            bugsLogged: week.bugTickets,
        };
        this.dialog.open(CorrectnessWeekDialog, {data});
    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    /**
     * The chart's rows: the counted weeks, with a row of no value for each empty week between them, since the line
     * would otherwise join the weeks either side of it instead of breaking.
     */
    private withGaps(weeks: CorrectnessWeek[]): Array<Partial<CorrectnessWeek> & {mondayMs: number}> {

        const rows: Array<Partial<CorrectnessWeek> & {mondayMs: number}> = [];
        for (const week of weeks) {
            if (rows.length > 0) {
                let monday = DateTime.fromMillis(rows[rows.length - 1].mondayMs).plus({weeks: 1}).startOf('week');
                while (monday.toMillis() < week.mondayMs) {
                    rows.push({mondayMs: monday.toMillis()});
                    monday = monday.plus({weeks: 1}).startOf('week');
                }
            }
            rows.push(week);
        }
        return rows;

    }


    private draw(weeks: CorrectnessWeek[]): void {

        const options: AgCartesianChartOptions = {
            container: this.container().nativeElement,
            data: this.withGaps(weeks),
            legend: {enabled: false},
            series: [{
                type: 'line',
                xKey: 'mondayMs',
                yKey: 'ratio',
                marker: {enabled: true, size: 9},
                tooltip: {
                    // Interactive, so the pointer can move from the marker onto the tooltip
                    interaction: {enabled: true},
                    // No gap between marker and tooltip (the default is 12px), or the tooltip closes while the pointer crosses it
                    showArrow: false,
                    position: {anchorTo: 'node', placement: ['top', 'bottom', 'right', 'left'], offset: 6},
                    renderer: ({datum}: {datum: CorrectnessWeek}) => {
                        const week = DateTime.fromMillis(datum.mondayMs).toFormat('d MMM', {locale: 'en-GB'});
                        const nonBugs = `${datum.nonBugsFinished} ${datum.nonBugsFinished === 1 ? 'non-bug' : 'non-bugs'} finished`;
                        const bugs = `${datum.bugsLogged} ${datum.bugsLogged === 1 ? 'bug' : 'bugs'} logged`;
                        // The heading is a row of its own so a button can be added beside the text later
                        return `<div class="ag-charts-tooltip-content correctness-tooltip-body">`
                            + `<div class="ag-charts-tooltip-heading correctness-tooltip-heading" style="display:flex;align-items:center;justify-content:space-between">`
                            + `<span>Week of ${week}</span>`
                            + `<button type="button" class="correctness-tooltip-details" style="margin-left:0.75rem;padding:0;border:0;background:none;color:inherit;cursor:pointer;line-height:0" data-testid="correctness-week-details"`
                            + ` data-correctness-week="${datum.monday}" aria-label="Show the tickets counted this week">`
                            + `<svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" fill="currentColor">`
                            + `<path d="M3 5h2v2H3zm4 0h14v2H7zM3 11h2v2H3zm4 0h14v2H7zM3 17h2v2H3zm4 0h14v2H7z"/></svg>`
                            + `</button></div>`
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
                    // Half a week of room either side, or the first and last markers sit on the plot's edge and only half of each can be hovered
                    ...(weeks.length > 0 ? {min: weeks[0].mondayMs - HALF_WEEK_MS, max: weeks[weeks.length - 1].mondayMs + HALF_WEEK_MS} : {}),
                    label: {formatter: ({value}) => new Date(value as number).toLocaleDateString(undefined, {month: 'short', day: 'numeric'})},
                    gridLine: {enabled: false},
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
