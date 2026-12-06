import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, input, OnDestroy, signal, untracked, viewChild
} from '@angular/core';
import {MatDialog} from '@angular/material/dialog';
import {MatBadgeModule} from '@angular/material/badge';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatMenuModule} from '@angular/material/menu';
import {
    AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry
} from 'ag-charts-community';
import {AgeThresholdDays, AgeThresholds, AmyProjectApi, ChartData} from '@app/services/amy-project-api';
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


/** How far a marker's Age has reached: below Warning is healthy. */
type AgeLevel = 'healthy' | 'Warning' | 'Overdue' | 'Critical';


/** Accessible marker colours: green, yellow, orange and red, each with a darker outline so none rests on colour alone. */
const LEVEL_COLOURS: Record<AgeLevel, {fill: string; stroke: string}> = {
    healthy: {fill: '#43a047', stroke: '#1b5e20'},
    Warning: {fill: '#fdd835', stroke: '#8d6e00'},
    Overdue: {fill: '#fb8c00', stroke: '#8a4b00'},
    Critical: {fill: '#e53935', stroke: '#7f1d1b'},
};


/** What the chart plots: every issue in the same column at the same whole-day age shares one marker. */
interface AgeingMarker {
    columnIndex: number;
    age: number;
    /** Null until the project's thresholds have loaded. */
    level: AgeLevel | null;
    issues: AgeingPoint[];
}


// ag-charts needs its modules registered once before any chart is created
ModuleRegistry.registerModules([AllCommunityModule]);


/** The level an Age has reached: the highest threshold it is at or past, or healthy below Warning. */
function levelOf(age: number, t: AgeThresholdDays): AgeLevel {
    if (age >= t.criticalDays) {
        return 'Critical';
    }
    if (age >= t.overdueDays) {
        return 'Overdue';
    }
    return age >= t.warningDays ? 'Warning' : 'healthy';
}


/** The column's stored thresholds, or the server's defaults when it has no stored row. */
function thresholdsFor(all: AgeThresholds, column: string): AgeThresholdDays {
    return all.thresholds.find(t => t.columnName === column) ?? all.defaults;
}


/** Jira summaries are user text going into tooltip HTML. */
function escapeHtml(text: string): string {
    return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}


const MILLIS_PER_DAY = 24 * 60 * 60 * 1000;


/**
 * The ageing chart: one position per board column (the Done column and later ones, and columns with no statuses, are
 * left out; other columns show even when empty), each open issue a point whose height is its days in the current
 * column. Ages are worked out here from the timestamps, so they are current without a refetch.
 */
@Component({
    selector: 'app-ageing-chart-card',
    imports: [MatBadgeModule, MatButtonModule, MatIconModule, MatMenuModule],
    templateUrl: './ageing-chart-card.html',
    styleUrl: './ageing-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AgeingChartCard implements OnDestroy {


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private readonly dialog = inject(MatDialog);


    private readonly selection = inject(ProjectSelectionStore);


    private readonly api = inject(AmyProjectApi);


    private chart: AgChartInstance | null = null;


    /** The project's Age thresholds as the server holds them, fetched by this card; null until they arrive. */
    private readonly loadedThresholds = signal<AgeThresholds | null>(null);


    /**
     * The Age thresholds the user last saved from this card, or null until they save. Colouring prefers it so a save
     * takes effect from the save's response, without refetching anything.
     */
    readonly savedThresholds = signal<AgeThresholds | null>(null);


    private readonly thresholds = computed(() => this.savedThresholds() ?? this.loadedThresholds());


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


    /** How many of the issue types present are currently hidden by the filter; 0 when none is. */
    protected readonly hiddenTypeCount = computed(() => {
        const selected = this.selectedTypes();
        return selected === null ? 0 : this.issueTypes().filter(t => !selected.includes(t)).length;
    });


    protected clearTypeFilter(): void {
        this.selectedTypes.set(null);
    }


    /** The candidates with their level; the issue type filter is applied after, so it cannot change any level. */
    private readonly levelled = computed(() => {
        const thresholds = this.thresholds();
        return this.candidates().map(p => ({...p, level: thresholds ? levelOf(p.age, thresholdsFor(thresholds, p.column)) : null}));
    });


    protected readonly points = computed(() => {
        const selected = this.selectedTypes();
        return selected === null ? this.levelled() : this.levelled().filter(p => selected.includes(p.issueType));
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
                byPosition.set(position, {columnIndex: point.columnIndex, age: point.age, level: point.level, issues: [point]});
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

        // Fetch the project's thresholds; an answer for a project that is no longer shown is dropped
        effect(onCleanup => {
            const projectId = this.projectId();
            untracked(() => this.loadedThresholds.set(null));
            const subscription = this.api.ageThresholds(projectId).subscribe({
                next: loaded => this.loadedThresholds.set(loaded),
                error: () => this.loadedThresholds.set(null),
            });
            onCleanup(() => subscription.unsubscribe());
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
                fillOpacity: 0.85,
                itemStyler: ({datum}: {datum: AgeingMarker}) =>
                    datum.level ? {fill: LEVEL_COLOURS[datum.level].fill, stroke: LEVEL_COLOURS[datum.level].stroke} : {},
                tooltip: {
                    // Interactive, so the pointer can move from the marker onto the tooltip and click a link
                    interaction: {enabled: true},
                    // No gap between marker and tooltip (the default is 12px), or the tooltip closes while the pointer crosses it
                    showArrow: false,
                    position: {anchorTo: 'node', placement: ['top', 'bottom', 'right', 'left'], offset: 6},
                    // One row per issue: its key, linked to the issue in Jira, and its summary
                    renderer: ({datum}: {datum: AgeingMarker}) => {
                        const heading = `${datum.age} ${datum.age === 1 ? 'day' : 'days'} in column`
                            + (datum.level && datum.level !== 'healthy' ? ` · ${datum.level}` : '');
                        const rows = datum.issues.map(issue =>
                            `<div class="ageing-tooltip-row">`
                            + `<a href="${escapeHtml(issue.url)}" target="_blank" rel="noopener noreferrer"`
                            + ` data-testid="ageing-tooltip-link" data-key="${escapeHtml(issue.key)}">${escapeHtml(issue.key)}</a>`
                            + ` ${escapeHtml(issue.summary)}</div>`
                        ).join('');
                        return `<div class="ag-charts-tooltip-content ageing-tooltip-body">`
                            + `<div class="ag-charts-tooltip-heading">${escapeHtml(heading)}</div>${rows}</div>`;
                    },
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
