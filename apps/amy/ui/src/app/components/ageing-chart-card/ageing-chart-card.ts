import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, input, OnDestroy, signal, untracked, viewChild
} from '@angular/core';
import {MatDialog} from '@angular/material/dialog';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatMenuModule} from '@angular/material/menu';
import {
    AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry
} from 'ag-charts-community';
import {AgeThresholds, ChartData} from '@app/services/amy-project-api';
import {ProjectSelectionStore} from '@app/state/project-selection-store';
import {AgeThresholdsDialog, AgeThresholdsDialogData} from '../age-thresholds-dialog/age-thresholds-dialog';


interface AgeingPoint {
    key: string;
    summary: string;
    issueType: string;
    url: string;
    column: string;
    /** Position on the x axis: the column's place among the plotted columns. */
    columnIndex: number;
    /** Whole calendar days since the issue first entered its current column. */
    age: number;
}


/** What the chart plots: every issue in the same column at the same whole-day age shares one marker. */
interface AgeingMarker {
    columnIndex: number;
    age: number;
    issues: AgeingPoint[];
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
    imports: [MatButtonModule, MatIconModule, MatMenuModule],
    templateUrl: './ageing-chart-card.html',
    styleUrl: './ageing-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AgeingChartCard implements OnDestroy {


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private readonly dialog = inject(MatDialog);


    private readonly selection = inject(ProjectSelectionStore);


    private chart: AgChartInstance | null = null;


    /**
     * The Age thresholds the user last saved from this card, or null until they save (nothing is fetched for the card
     * itself). Colouring reads it so a save takes effect without refetching.
     */
    readonly savedThresholds = signal<AgeThresholds | null>(null);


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
                column: issue.column, columnIndex, age: Math.round(Math.max(days, 0)),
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



    /** The points grouped by column and age, so issues that land on the same spot are one marker. */
    private readonly markers = computed(() => {
        const byPosition = new Map<string, AgeingMarker>();
        for (const point of this.points()) {
            const position = `${point.columnIndex}:${point.age}`;
            const marker = byPosition.get(position);
            if (marker) {
                marker.issues.push(point);
            } else {
                byPosition.set(position, {columnIndex: point.columnIndex, age: point.age, issues: [point]});
            }
        }
        return [...byPosition.values()];
    });


    constructor() {

        // Another project starts with every type selected
        effect(() => {
            this.projectId();
            untracked(() => this.selectedTypes.set(null));
        });

        // Another project's thresholds are not this one's
        effect(() => {
            this.projectId();
            untracked(() => this.savedThresholds.set(null));
        });

        effect(() => this.draw(this.markers(), this.columnNames()));

    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    protected openAgeThresholds(): void {
        const projectId = this.projectId();
        const canEdit = this.selection.sortedProjects().find(p => p.id === projectId)?.canAdmin ?? false;
        const data: AgeThresholdsDialogData = {projectId, columnNames: this.columnNames(), canEdit};
        this.dialog.open<AgeThresholdsDialog, AgeThresholdsDialogData, AgeThresholds>(AgeThresholdsDialog, {data})
            .afterClosed().subscribe(saved => {
                if (saved) {
                    this.savedThresholds.set(saved);
                }
            });
    }


    protected isTypeSelected(type: string): boolean {
        return (this.selectedTypes() ?? this.issueTypes()).includes(type);
    }


    protected toggleType(type: string): void {
        const current = this.selectedTypes() ?? this.issueTypes();
        const types = current.includes(type) ? current.filter(t => t !== type) : [...current, type];
        this.selectedTypes.set(types.length === this.issueTypes().length ? null : types);
    }


    private draw(markers: AgeingMarker[], columnNames: string[]): void {

        const options: AgCartesianChartOptions = {
            container: this.container().nativeElement,
            data: markers,
            legend: {enabled: false},
            series: [{
                type: 'scatter',
                xKey: 'columnIndex',
                yKey: 'age',
                size: 9,
                fillOpacity: 0.75,
                tooltip: {
                    // One row per issue on the marker: its key and summary
                    renderer: ({datum}: {datum: AgeingMarker}) => ({
                        heading: `${datum.age} ${datum.age === 1 ? 'day' : 'days'} in column`,
                        data: datum.issues.map(issue => ({label: issue.key, value: issue.summary})),
                    }),
                },
                listeners: {
                    // A click on a marker holding one issue opens it in Jira in a new tab
                    seriesNodeClick: (event: {datum: AgeingMarker}) => {
                        if (event.datum.issues.length === 1) {
                            window.open(event.datum.issues[0].url, '_blank', 'noopener,noreferrer');
                        }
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
                    gridLine: {enabled: false},
                },
                y: {
                    type: 'number',
                    position: 'left',
                    min: 0,
                    title: {text: 'Days'},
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
