import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, HostListener, inject, input, OnDestroy, signal, untracked,
    viewChild
} from '@angular/core';
import {MatDialog} from '@angular/material/dialog';
import {MatBadgeModule} from '@angular/material/badge';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatMenuModule} from '@angular/material/menu';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {DateTime} from 'luxon';
import {ChartData} from '@app/services/amy-project-api';
import {DashboardDateRange} from '@app/state/dashboard-date-range';
import {escapeHtml, INTERACTIVE_TOOLTIP, weekTooltipHeading} from '../chart-tooltip';
import {WeekTicket, WeekTicketsDialog, WeekTicketsDialogData} from '../week-tickets-dialog/week-tickets-dialog';


/** One plotted week: the number of issues completed in it. */
interface ThroughputWeek {
    /** The week's Monday, as a yyyy-MM-dd date in the browser's time zone. */
    monday: string;
    /** The Monday as a short label for the x axis. */
    label: string;
    count: number;
    /** The issues counted, for the week's dialog. */
    tickets: WeekTicket[];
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
 * reopened or has not got there; being off the board does not matter. Only the chosen issue types are counted, by default
 * every type but Bug. Every week the dashboard
 * date range touches is a column, a zero column included, and only completions inside the range are counted.
 */
@Component({
    selector: 'app-throughput-chart-card',
    imports: [MatBadgeModule, MatButtonModule, MatIconModule, MatMenuModule],
    templateUrl: './throughput-chart-card.html',
    styleUrl: './throughput-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ThroughputChartCard implements OnDestroy {


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    private readonly dialog = inject(MatDialog);


    private readonly dateRange = inject(DashboardDateRange);


    private readonly projectId = computed(() => this.data().projectId);


    /** Every issue type the project's issues have. */
    protected readonly issueTypes = computed(() => [...new Set(this.data().issues.map(i => i.issueType))].sort());


    /** The types chosen by the viewer; null means the default, every type but Bug. */
    private readonly chosenTypes = signal<string[] | null>(null);


    /** The types counted: the viewer's choice, or by default every type but Bug (all of them when there is no Bug). */
    protected readonly selectedTypes = computed(() => this.chosenTypes() ?? this.issueTypes().filter(t => !isBug(t)));


    /** How many of the issue types present are not counted; 0 when all are. */
    protected readonly hiddenTypeCount = computed(() => {
        const selected = this.selectedTypes();
        return this.issueTypes().filter(t => !selected.includes(t)).length;
    });


    protected resetTypes(): void {
        this.chosenTypes.set(null);
    }


    protected isTypeSelected(type: string): boolean {
        return this.selectedTypes().includes(type);
    }


    protected toggleType(type: string): void {
        const current = this.selectedTypes();
        this.chosenTypes.set(current.includes(type) ? current.filter(t => t !== type) : [...current, type]);
    }


    /** The weeks plotted, oldest first: every week the date range touches. */
    protected readonly weeks = computed((): ThroughputWeek[] => {

        const {start, end} = this.dateRange.applied();
        const selected = this.selectedTypes();
        const completed = new Map<string, WeekTicket[]>();

        for (const issue of this.data().issues) {
            if (issue.enteredDoneOrLaterAt === null || !selected.includes(issue.issueType)) {
                continue;
            }
            const at = DateTime.fromISO(issue.enteredDoneOrLaterAt);
            if (at.toMillis() < start || at.toMillis() > end) {
                continue;
            }
            const key = at.startOf('week').toISODate()!;
            const ticket: WeekTicket = {
                key: issue.key, summary: issue.summary, url: issue.url, countedAt: issue.enteredDoneOrLaterAt,
                countedLabel: at.toLocaleString(DateTime.DATE_MED),
            };
            completed.set(key, [...(completed.get(key) ?? []), ticket]);
        }

        const thisMonday = DateTime.now().startOf('week').toISODate();
        const weeks: ThroughputWeek[] = [];
        const last = DateTime.fromMillis(end).startOf('week');
        for (let monday = DateTime.fromMillis(start).startOf('week'); monday <= last; monday = monday.plus({weeks: 1}).startOf('week')) {
            const key = monday.toISODate()!;
            weeks.push({
                monday: key,
                label: monday.toLocaleString({month: 'short', day: 'numeric'}),
                count: completed.get(key)?.length ?? 0,
                tickets: completed.get(key) ?? [],
                inProgress: key === thisMonday,
            });
        }
        return weeks;

    });


    protected readonly isEmpty = computed(() => this.weeks().every(w => w.count === 0));


    constructor() {

        // Another project starts with the default selection
        effect(() => {
            this.projectId();
            untracked(() => this.chosenTypes.set(null));
        });

        effect(() => this.draw(this.weeks()));
    }


    /** The tooltip is HTML outside this card, so its icon is found by its data attribute and keyed by the week's Monday. */
    @HostListener('document:click', ['$event'])
    protected onDocumentClick(event: MouseEvent): void {
        const icon = (event.target as Element | null)?.closest?.('[data-throughput-week]');
        this.openWeek(icon?.getAttribute('data-throughput-week'));
    }


    /** Opens the dialog of the week starting [monday]; a week of zero has no issues to list, so none opens. */
    private openWeek(monday: string | null | undefined): void {
        const week = this.weeks().find(w => w.monday === monday);
        if (!week || week.count === 0) {
            return;
        }
        const data: WeekTicketsDialogData = {
            title: `Week of ${DateTime.fromISO(week.monday).toLocaleString(DateTime.DATE_MED)} · ${this.issuesCompleted(week.count)}`,
            groups: [{key: 'completed', heading: 'Issues completed', tickets: week.tickets}],
        };
        this.dialog.open(WeekTicketsDialog, {data});
    }


    private issuesCompleted(count: number): string {
        return `${count} ${count === 1 ? 'issue' : 'issues'} completed`;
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
                tooltip: {
                    ...INTERACTIVE_TOOLTIP,
                    renderer: ({datum}: {datum: ThroughputWeek}) => {
                        const title = `Week of ${datum.label}${datum.inProgress ? ' (week in progress)' : ''}`;
                        // A week of zero has no issues to list, so no icon
                        const heading = datum.count > 0
                            ? weekTooltipHeading(title, datum.monday, 'data-throughput-week', 'throughput-week-details')
                            : `<div class="ag-charts-tooltip-heading"><span>${escapeHtml(title)}</span></div>`;
                        return `<div class="ag-charts-tooltip-content">${heading}`
                            + `<div>${this.issuesCompleted(datum.count)}</div></div>`;
                    },
                },
                listeners: {
                    seriesNodeClick: (event: {datum: ThroughputWeek}) => this.openWeek(event.datum.monday),
                },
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
