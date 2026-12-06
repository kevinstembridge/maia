import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, input, OnDestroy, viewChild
} from '@angular/core';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {DateTime} from 'luxon';
import {ChartData} from '@app/services/amy-project-api';
import {DashboardDateRange} from '@app/state/dashboard-date-range';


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
}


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


    /** The dashboard's date range, shared with the cycle time chart. */
    private readonly dateRange = inject(DashboardDateRange);


    /** The weeks plotted, oldest first; weeks with nothing counted are absent. */
    protected readonly weeks = computed((): CorrectnessWeek[] => {

        const {start, end} = this.dateRange.applied();
        const counts = new Map<string, {monday: DateTime; nonBugs: number; bugs: number}>();

        const count = (timestamp: string, bug: boolean) => {
            const at = DateTime.fromISO(timestamp);
            if (at.toMillis() < start || at.toMillis() > end) {
                return;
            }
            const monday = at.startOf('week');
            const key = monday.toISODate()!;
            const entry = counts.get(key) ?? {monday, nonBugs: 0, bugs: 0};
            if (bug) {
                entry.bugs++;
            } else {
                entry.nonBugs++;
            }
            counts.set(key, entry);
        };

        for (const issue of this.data().issues) {
            if (isBug(issue.issueType)) {
                count(issue.createdAt, true);
            } else if (issue.enteredDoneOrLaterAt !== null) {
                count(issue.enteredDoneOrLaterAt, false);
            }
        }

        return [...counts.values()]
            .sort((a, b) => a.monday.toMillis() - b.monday.toMillis())
            .map(({monday, nonBugs, bugs}) => {
                const ratio = (nonBugs / (nonBugs + bugs)) * 100;
                return {
                    monday: monday.toISODate()!, mondayMs: monday.toMillis(),
                    nonBugsFinished: nonBugs, bugsLogged: bugs, percent: Math.round(ratio), ratio,
                };
            });

    });


    constructor() {
        effect(() => this.draw(this.weeks()));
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
                    renderer: ({datum}: {datum: CorrectnessWeek}) => ({
                        heading: `Week of ${new Date(datum.mondayMs).toLocaleDateString()}`,
                        data: [
                            {label: 'Correctness', value: `${datum.percent}%`},
                            {label: 'Non-bugs finished', value: `${datum.nonBugsFinished}`},
                            {label: 'Bugs logged', value: `${datum.bugsLogged}`},
                        ],
                    }),
                },
            }],
            axes: {
                x: {
                    type: 'number',
                    position: 'bottom',
                    nice: false,
                    label: {formatter: ({value}) => new Date(value as number).toLocaleDateString(undefined, {month: 'short', day: 'numeric'})},
                    gridLine: {enabled: false},
                },
                y: {
                    type: 'number',
                    position: 'left',
                    min: 0,
                    max: 100,
                    nice: false,
                    interval: {step: 25},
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
