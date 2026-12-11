import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, HostListener, inject, input, OnDestroy, signal, viewChild
} from '@angular/core';
import {MatDialog} from '@angular/material/dialog';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {DateTime} from 'luxon';
import {ChartData} from '@app/services/amy-project-api';
import {DashboardDateRange} from '@app/state/dashboard-date-range';
import {createIssueTypeSelection} from '@app/state/issue-type-selection';
import {defaultIssueTypes, ThroughputGrouping, weeklyThroughput} from '@app/state/weekly-throughput';
import {ReleaseMarker, customMarkers, releaseCrossLines, releaseMarkers} from '../release-markers';
import {escapeHtml, INTERACTIVE_TOOLTIP, weekTooltipHeading} from '../chart-tooltip';
import {IssueTypeMenu, IssueTypeSummary} from '../issue-type-filter/issue-type-filter';
import {WeekTicket, WeekTicketsDialog, WeekTicketsDialogData} from '../week-tickets-dialog/week-tickets-dialog';
import {persistedSet} from '@app/state/persisted-set';
import {ProjectMarkersStore} from '@app/state/project-markers-store';
import {ChartHelp} from '../chart-help/chart-help';
import {THROUGHPUT_HELP} from '../chart-help/chart-help-content';


/** One plotted week: the number of issues completed in it, and how many of each issue type. */
interface ThroughputWeek {
    /** The week's Monday, as a yyyy-MM-dd date in the browser's time zone. */
    monday: string;
    /** The Monday as a short label for the x axis. */
    label: string;
    count: number;
    /** The issues counted by issue type; only types with an issue in the week are present. */
    byType: Record<string, number>;
    /** The issues counted, for the week's dialog. */
    tickets: WeekTicket[];
    /** True for the week containing now: its count is still growing. */
    inProgress: boolean;
}


// Registering again is harmless; the card must not rely on another card having done it
ModuleRegistry.registerModules([AllCommunityModule]);


/**
 * One colour per issue type, handed out in the order of the project's types (sorted), so a type keeps its colour whichever
 * types are counted: a deep navy to teal, sand, orange and coral set, with a sage, a plum and a rose for further types.
 * Every colour is tinted, never grey, as the tests find the columns on the canvas by telling colour from the grey axes.
 */
const TYPE_COLOURS = ['#264653', '#2a9d8f', '#e9c46a', '#f4a261', '#e76f51', '#8ab17d', '#6d597a', '#b56576'];


/** The lighter, still opaque, form of a colour that marks the week in progress, whose count is still growing. */
function lighten(hex: string): string {
    const channel = (at: number) => Math.round(parseInt(hex.slice(at, at + 2), 16) * 0.6 + 255 * 0.4).toString(16).padStart(2, '0');
    return `#${channel(1)}${channel(3)}${channel(5)}`;
}


/**
 * The Throughput chart: per week (Monday to Sunday, in the browser's time zone) or, as the options menu chooses, per calendar month, how many issues were completed, each
 * column stacked by issue type. An
 * issue is completed on the day it most recently entered the Done column or a later one, and counts nowhere while it is
 * reopened or has not got there; being off the board does not matter. Only the chosen issue types are counted, by default
 * every type but Bug. Every week the dashboard
 * date range touches is a column, a zero column included, and only completions inside the range are counted.
 */
@Component({
    selector: 'app-throughput-chart-card',
    imports: [ChartHelp, IssueTypeMenu, IssueTypeSummary],
    templateUrl: './throughput-chart-card.html',
    styleUrl: './throughput-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ThroughputChartCard implements OnDestroy {


    protected readonly help = THROUGHPUT_HELP;


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    private readonly dialog = inject(MatDialog);


    private readonly dateRange = inject(DashboardDateRange);


    private readonly projectId = computed(() => this.data().projectId);


    /** The types the viewer counts, by default every type but Bug. */
    protected readonly issueTypeSelection = createIssueTypeSelection(
        computed(() => this.data().issues.map(i => i.issueType)), computed(() => defaultIssueTypes(this.data())), this.projectId
    );


    /** The period each column covers, chosen in the options menu. */
    protected readonly grouping = signal<ThroughputGrouping | null>('week');


    /** The columns plotted, oldest first: every week (or month) the date range touches. */
    protected readonly weeks = computed((): ThroughputWeek[] => {

        const grouping = this.grouping() ?? 'week';
        const thisPeriod = DateTime.now().startOf(grouping).toISODate();
        const labelFormat = grouping === 'month' ? {month: 'short', year: 'numeric'} as const : {month: 'short', day: 'numeric'} as const;
        return weeklyThroughput(this.data(), this.dateRange.applied(), this.issueTypeSelection.selected(), grouping).map(week => ({
            ...week,
            label: DateTime.fromISO(week.monday).toLocaleString(labelFormat),
            inProgress: week.monday === thisPeriod,
        }));

    });


    /** Whether the viewer marks the board's release dates on the chart. */
    protected readonly showReleases = signal(false);


    /** The releases marked: each in the column of the week or month holding its date, when that column is plotted. */
    protected readonly releases = computed(() => releaseMarkers(this.data().releases, this.showReleases(), this.place()));


    /** Where a date falls on the x axis: the label of the column of the week or month holding it, or null when that column is not plotted. */
    private readonly place = computed(() => {
        const grouping = this.grouping() ?? 'week';
        const columns = new Map(this.weeks().map(week => [week.monday, week.label]));
        return (date: DateTime) => columns.get(date.startOf(grouping).toISODate()!) ?? null;
    });


    /** The project's defined markers, to choose from in the options menu. */
    protected readonly markerChoices = inject(ProjectMarkersStore).markers;


    /** The keys of the defined markers the viewer chose to show; remembered by the browser. */
    protected readonly chosenMarkers = persistedSet('amy.chart-markers.throughput');


    /** The defined markers chosen and in the plotted span. */
    protected readonly dateMarkers = computed(() => customMarkers(this.markerChoices(), this.chosenMarkers(), this.place()));


    /** A week's counts by type as text, in the project's type order, for example "Story 2, Task 1"; empty for a week of zero. */
    protected byTypeText(week: ThroughputWeek): string {
        return this.issueTypeSelection.types()
            .filter(type => (week.byType[type] ?? 0) > 0)
            .map(type => `${type} ${week.byType[type]}`)
            .join(', ');
    }


    protected readonly isEmpty = computed(() => this.weeks().every(w => w.count === 0));


    constructor() {

        effect(() => this.draw(this.weeks(), [...this.releases(), ...this.dateMarkers()]));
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
            title: `${this.periodName()} of ${DateTime.fromISO(week.monday).toLocaleString(DateTime.DATE_MED)} · ${this.issuesCompleted(week.count)}`,
            groups: [{key: 'completed', heading: 'Work items completed', tickets: week.tickets}],
        };
        this.dialog.open(WeekTicketsDialog, {data});
    }


    /** "Week" or "Month", for the headings of a column. */
    private periodName(): string {
        return this.grouping() === 'month' ? 'Month' : 'Week';
    }


    private issuesCompleted(count: number): string {
        return `${count} ${count === 1 ? 'work item' : 'work items'} completed`;
    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    private draw(weeks: ThroughputWeek[], releases: ReleaseMarker<string>[]): void {

        // Whole-number ticks, about five of them, with the top tick above the tallest column
        const tallest = Math.max(0, ...weeks.map(w => w.count));
        const step = Math.max(1, Math.ceil(tallest / 5));
        const max = (Math.floor(tallest / step) + 1) * step;

        // One stacked series per counted type, in the project's type order; each type's count is its own field of the week
        const allTypes = this.issueTypeSelection.types();
        const counted = allTypes.map((type, index) => ({type, index})).filter(t => this.issueTypeSelection.isSelected(t.type));
        const colour = (index: number) => TYPE_COLOURS[index % TYPE_COLOURS.length];
        const rows = weeks.map(week => ({
            ...week,
            ...Object.fromEntries(allTypes.map((type, index) => [`type${index}`, week.byType[type] ?? 0])),
        }));

        const breakdown = (week: ThroughputWeek) => allTypes
            .map((type, index) => ({type, index, n: week.byType[type] ?? 0}))
            .filter(t => t.n > 0)
            .map(t => `<div><span style="color:${colour(t.index)}">&#9632;</span> ${escapeHtml(t.type)}: ${t.n}</div>`)
            .join('');

        const options: AgCartesianChartOptions = {
            container: this.container().nativeElement,
            data: rows,
            // The legend only names the colours: hiding a type here would leave the tooltips and the counts disagreeing with the columns
            legend: {
                enabled: counted.length > 0,
                position: 'top',
                listeners: {legendItemClick: event => event.preventDefault(), legendItemDoubleClick: event => event.preventDefault()},
            },
            series: counted.map(({type, index}) => ({
                type: 'bar' as const,
                stacked: true,
                xKey: 'label',
                yKey: `type${index}`,
                yName: type,
                fill: colour(index),
                itemStyler: ({datum}: {datum: ThroughputWeek}) => ({fill: datum.inProgress ? lighten(colour(index)) : colour(index)}),
                tooltip: {
                    ...INTERACTIVE_TOOLTIP,
                    renderer: ({datum}: {datum: ThroughputWeek}) => {
                        const title = `${this.periodName()} of ${datum.label}${datum.inProgress ? ` (${this.periodName().toLowerCase()} in progress)` : ''}`;
                        // A week of zero has no issues to list, so no icon
                        const heading = datum.count > 0
                            ? weekTooltipHeading(title, datum.monday, 'data-throughput-week', 'throughput-week-details')
                            : `<div class="ag-charts-tooltip-heading"><span>${escapeHtml(title)}</span></div>`;
                        return `<div class="ag-charts-tooltip-content">${heading}`
                            + `<div>${this.issuesCompleted(datum.count)}</div>${breakdown(datum)}</div>`;
                    },
                },
                listeners: {
                    seriesNodeClick: (event: {datum: ThroughputWeek}) => this.openWeek(event.datum.monday),
                },
            })),
            axes: {
                x: {type: 'category', position: 'bottom', gridLine: {enabled: false}, crossLines: releaseCrossLines(releases)},
                y: {
                    type: 'number',
                    position: 'left',
                    min: 0,
                    max,
                    nice: false,
                    interval: {step},
                    title: {text: 'Work items completed'},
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
