import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, input, OnDestroy, viewChild
} from '@angular/core';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {DateTime} from 'luxon';
import {ChartData} from '@app/services/amy-project-api';
import {DashboardDateRange} from '@app/state/dashboard-date-range';


/** One plotted week: the number of issues completed in it. */
interface ThroughputWeek {
    /** The week's Monday, as a yyyy-MM-dd date in the browser's time zone. */
    monday: string;
    /** The Monday as a short label for the x axis. */
    label: string;
    count: number;
    /** True for the week containing now: its count is still growing. */
    inProgress: boolean;
}


// Registering again is harmless; the card must not rely on another card having done it
ModuleRegistry.registerModules([AllCommunityModule]);


const FILL = '#1976d2';
const IN_PROGRESS_FILL = '#90caf9';


/** A bug is an issue whose Jira type is named "Bug", in any letter case. */
function isBug(issueType: string): boolean {
    return issueType.toLowerCase() === 'bug';
}


/**
 * The Throughput chart: per week (Monday to Sunday, in the browser's time zone), how many issues were completed. An
 * issue is completed on the day it most recently entered the Done column or a later one, and counts nowhere while it is
 * reopened or has not got there; being off the board does not matter. Bugs are not counted. Every week the dashboard
 * date range touches is a column, a zero column included, and only completions inside the range are counted.
 */
@Component({
    selector: 'app-throughput-chart-card',
    templateUrl: './throughput-chart-card.html',
    styleUrl: './throughput-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ThroughputChartCard implements OnDestroy {


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    private readonly dateRange = inject(DashboardDateRange);


    /** The weeks plotted, oldest first: every week the date range touches. */
    protected readonly weeks = computed((): ThroughputWeek[] => {

        const {start, end} = this.dateRange.applied();
        const counts = new Map<string, number>();

        for (const issue of this.data().issues) {
            if (issue.enteredDoneOrLaterAt === null || isBug(issue.issueType)) {
                continue;
            }
            const at = DateTime.fromISO(issue.enteredDoneOrLaterAt);
            if (at.toMillis() < start || at.toMillis() > end) {
                continue;
            }
            const key = at.startOf('week').toISODate()!;
            counts.set(key, (counts.get(key) ?? 0) + 1);
        }

        const thisMonday = DateTime.now().startOf('week').toISODate();
        const weeks: ThroughputWeek[] = [];
        const last = DateTime.fromMillis(end).startOf('week');
        for (let monday = DateTime.fromMillis(start).startOf('week'); monday <= last; monday = monday.plus({weeks: 1}).startOf('week')) {
            const key = monday.toISODate()!;
            weeks.push({
                monday: key,
                label: monday.toLocaleString({month: 'short', day: 'numeric'}),
                count: counts.get(key) ?? 0,
                inProgress: key === thisMonday,
            });
        }
        return weeks;

    });


    protected readonly isEmpty = computed(() => this.weeks().every(w => w.count === 0));


    constructor() {
        effect(() => this.draw(this.weeks()));
    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    private draw(weeks: ThroughputWeek[]): void {

        // Whole-number ticks, about five of them, with the top tick above the tallest column
        const tallest = Math.max(0, ...weeks.map(w => w.count));
        const step = Math.max(1, Math.ceil(tallest / 5));
        const max = (Math.floor(tallest / step) + 1) * step;

        const options: AgCartesianChartOptions = {
            container: this.container().nativeElement,
            data: weeks,
            legend: {enabled: false},
            series: [{
                type: 'bar',
                xKey: 'label',
                yKey: 'count',
                itemStyler: ({datum}: {datum: ThroughputWeek}) => ({fill: datum.inProgress ? IN_PROGRESS_FILL : FILL}),
            }],
            axes: {
                x: {type: 'category', position: 'bottom', gridLine: {enabled: false}},
                y: {
                    type: 'number',
                    position: 'left',
                    min: 0,
                    max,
                    nice: false,
                    interval: {step},
                    title: {text: 'Issues completed'},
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
