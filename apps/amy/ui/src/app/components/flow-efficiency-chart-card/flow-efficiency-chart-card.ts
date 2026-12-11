import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, input, OnDestroy, viewChild
} from '@angular/core';
import {RouterLink} from '@angular/router';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {DateTime} from 'luxon';
import {ChartData} from '@app/services/amy-project-api';
import {DashboardDateRange} from '@app/state/dashboard-date-range';
import {createIssueTypeSelection} from '@app/state/issue-type-selection';
import {defaultIssueTypes} from '@app/state/weekly-throughput';
import {effectiveWaitingColumns, FlowEfficiencyWeekValue, weeklyFlowEfficiency} from '@app/state/weekly-flow-efficiency';
import {IssueTypeMenu, IssueTypeSummary} from '../issue-type-filter/issue-type-filter';
import {ChartHelp} from '../chart-help/chart-help';
import {FLOW_EFFICIENCY_HELP} from '../chart-help/chart-help-content';


/** Half a week's length, for the room either side of the plot. */
const HALF_WEEK_MS = 3.5 * 86_400_000;


// Registering again is harmless; the card must not rely on another card having done it
ModuleRegistry.registerModules([AllCommunityModule]);


/**
 * The Flow efficiency chart: per week (Monday to Sunday, in the browser's time zone) the Weekly flow efficiency of the
 * chosen issue types, from 0 to 100%, and one figure for the whole date range. It needs waiting columns, which a project
 * admin marks in the project settings; without any the card says so instead of drawing a flat line. A week with no counted
 * issue is left out, so the line has a gap there rather than a point.
 */
@Component({
    selector: 'app-flow-efficiency-chart-card',
    imports: [ChartHelp, IssueTypeMenu, IssueTypeSummary, RouterLink],
    templateUrl: './flow-efficiency-chart-card.html',
    styleUrl: './flow-efficiency-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlowEfficiencyChartCard implements OnDestroy {


    protected readonly help = FLOW_EFFICIENCY_HELP;


    readonly data = input.required<ChartData>();


    private readonly container = viewChild<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    private readonly dateRange = inject(DashboardDateRange);


    private readonly projectId = computed(() => this.data().projectId);


    /** The types the viewer counts, by default every type but Bug. */
    protected readonly issueTypeSelection = createIssueTypeSelection(
        computed(() => this.data().issues.map(i => i.issueType)), computed(() => defaultIssueTypes(this.data())), this.projectId
    );


    /** Whether the project has a waiting column on the board; without one the card prompts instead of drawing. */
    protected readonly hasWaitingColumns = computed(() => effectiveWaitingColumns(this.data()).length > 0);


    private readonly flowEfficiency = computed(() =>
        weeklyFlowEfficiency(this.data(), this.dateRange.applied(), this.issueTypeSelection.selected())
    );


    /** The weeks with a value, oldest first. */
    protected readonly weeks = computed(() => this.flowEfficiency().weeks);


    /** The whole-range figure, for example "90%", or null when no issue is counted. */
    protected readonly summary = computed(() => {
        const percent = this.flowEfficiency().summaryPercent;
        return percent === null ? null : `${percent}%`;
    });


    /** Days to at most two decimals, for the table. */
    protected days(value: number): number {
        return Math.round(value * 100) / 100;
    }


    constructor() {
        effect(() => {
            const container = this.container();
            if (container) {
                this.draw(container.nativeElement, this.weeks());
            } else {
                this.chart?.destroy();
                this.chart = null;
            }
        });
    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    /** The chart's rows: the counted weeks, with a row of no value for each empty week between them, so the line breaks there. */
    private withGaps(weeks: FlowEfficiencyWeekValue[]): Array<Partial<FlowEfficiencyWeekValue> & {mondayMs: number}> {

        const rows: Array<Partial<FlowEfficiencyWeekValue> & {mondayMs: number}> = [];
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


    private draw(container: HTMLElement, weeks: FlowEfficiencyWeekValue[]): void {

        const options: AgCartesianChartOptions = {
            container,
            data: this.withGaps(weeks),
            legend: {enabled: false},
            series: [{
                type: 'line',
                xKey: 'mondayMs',
                yKey: 'percentExact',
                marker: {enabled: true, size: 9},
            }],
            axes: {
                x: {
                    type: 'number',
                    position: 'bottom',
                    nice: false,
                    // Half a week of room either side, or the first and last markers sit on the plot's edge
                    ...(weeks.length > 0 ? {min: weeks[0].mondayMs - HALF_WEEK_MS, max: weeks[weeks.length - 1].mondayMs + HALF_WEEK_MS} : {}),
                    label: {formatter: ({value}) => new Date(value as number).toLocaleDateString(undefined, {month: 'short', day: 'numeric'})},
                    gridLine: {enabled: false},
                },
                y: {
                    type: 'number',
                    position: 'left',
                    // A little room above 100% and below 0%; the ticks stay at 0 to 100
                    min: -5,
                    max: 105,
                    nice: false,
                    interval: {values: [0, 25, 50, 75, 100]},
                    title: {text: 'Flow efficiency'},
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
