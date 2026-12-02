import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, input, OnDestroy, signal, untracked, viewChild
} from '@angular/core';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatSelectModule} from '@angular/material/select';
import {
    AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry
} from 'ag-charts-community';
import {ChartData} from '@app/services/amy-project-api';


interface AgeingPoint {
    key: string;
    summary: string;
    issueType: string;
    url: string;
    column: string;
    /** Position on the x axis: the column's place among the plotted columns. */
    columnIndex: number;
    /** Calendar days since the issue first entered its current column, to one decimal. */
    age: number;
}


// ag-charts needs its modules registered once before any chart is created
ModuleRegistry.registerModules([AllCommunityModule]);


const MILLIS_PER_DAY = 24 * 60 * 60 * 1000;


/**
 * The ageing chart: one position per board column (the Done column and later ones, and columns with no statuses, are
 * left out; other columns show even when empty), each open issue a point whose height is its days in the current
 * column. Ages are worked out here from the timestamps, so they are current without a refetch.
 */
@Component({
    selector: 'app-ageing-chart-card',
    imports: [MatFormFieldModule, MatSelectModule],
    templateUrl: './ageing-chart-card.html',
    styleUrl: './ageing-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AgeingChartCard implements OnDestroy {


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    /** The chosen issue types; null means all. Reset when the card is shown for another project. */
    protected readonly selectedTypes = signal<string[] | null>(null);


    private readonly projectId = computed(() => this.data().projectId);


    protected readonly columnNames = computed(() => {
        const {columns, doneColumn} = this.data();
        const doneIndex = columns.findIndex(c => c.name === doneColumn);
        return columns.slice(0, doneIndex < 0 ? columns.length : doneIndex).filter(c => c.hasStatuses).map(c => c.name);
    });


    private readonly candidates = computed(() => {
        const names = this.columnNames();
        const now = Date.now();
        const points: AgeingPoint[] = [];
        for (const issue of this.data().issues) {
            if (!issue.onBoard || issue.column === null || issue.enteredCurrentColumnAt === null) {
                continue;
            }
            const columnIndex = names.indexOf(issue.column);
            if (columnIndex < 0) {
                continue;
            }
            const days = (now - Date.parse(issue.enteredCurrentColumnAt)) / MILLIS_PER_DAY;
            points.push({
                key: issue.key, summary: issue.summary, issueType: issue.issueType, url: issue.url,
                column: issue.column, columnIndex, age: Math.round(Math.max(days, 0) * 10) / 10,
            });
        }
        return points;
    });


    protected readonly issueTypes = computed(() =>
        [...new Set(this.candidates().map(p => p.issueType))].sort()
    );


    protected readonly points = computed(() => {
        const selected = this.selectedTypes();
        return selected === null ? this.candidates() : this.candidates().filter(p => selected.includes(p.issueType));
    });


    /** Issues whose status maps to no board column. Not plotted; the issue-type filter does not change this. */
    protected readonly notOnBoard = computed(() => this.data().unmappedIssueCount);


    constructor() {

        // Another project starts with every type selected
        effect(() => {
            this.projectId();
            untracked(() => this.selectedTypes.set(null));
        });

        effect(() => this.draw(this.points(), this.columnNames()));

    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    protected onTypesChanged(types: string[]): void {
        this.selectedTypes.set(types.length === this.issueTypes().length ? null : types);
    }


    private draw(points: AgeingPoint[], columnNames: string[]): void {

        const options: AgCartesianChartOptions = {
            container: this.container().nativeElement,
            data: points,
            legend: {enabled: false},
            series: [{
                type: 'scatter',
                xKey: 'columnIndex',
                yKey: 'age',
                size: 9,
                fillOpacity: 0.75,
                tooltip: {
                    renderer: ({datum}: {datum: AgeingPoint}) => ({
                        heading: datum.key,
                        data: [{label: 'Summary', value: datum.summary}, {label: 'Days in column', value: `${datum.age}`}],
                    }),
                },
                listeners: {
                    // A click opens the issue in Jira in a new tab
                    seriesNodeClick: (event: {datum: AgeingPoint}) => {
                        window.open(event.datum.url, '_blank', 'noopener,noreferrer');
                    },
                },
            }],
            axes: {
                x: {
                    type: 'number',
                    position: 'bottom',
                    min: -0.5,
                    max: Math.max(columnNames.length, 1) - 0.5,
                    interval: {values: columnNames.map((_, i) => i)},
                    label: {formatter: ({value}) => columnNames[value as number] ?? ''},
                    title: {text: 'Board column'},
                    gridLine: {enabled: false},
                },
                y: {
                    type: 'number',
                    position: 'left',
                    min: 0,
                    title: {text: 'Days in current column'},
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
