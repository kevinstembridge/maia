import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, input, OnDestroy, signal, untracked, viewChild
} from '@angular/core';
import {MatBadgeModule} from '@angular/material/badge';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatMenuModule} from '@angular/material/menu';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {DateTime} from 'luxon';
import {ChartData} from '@app/services/amy-project-api';
import {DashboardDateRange} from '@app/state/dashboard-date-range';
import {ForecastRequest, ForecastResult, seedFrom, simulateForecast, simulateWhen, WhenResult} from '@app/state/forecast-simulation';
import {checkForecastHistory, historyMessage} from '@app/state/forecast-history';
import {forecastWindow, weekEnding, weeksThrough} from '@app/state/forecast-window';
import {defaultIssueTypes} from '@app/state/weekly-throughput';


// Registering again is harmless; the card must not rely on another card having done it
ModuleRegistry.registerModules([AllCommunityModule]);


const LINE = '#1976d2';
const MARKER = '#d32f2f';


/** A point of the curve: the share of trials that reached at least [value] issues. */
interface CurvePoint {
    value: number;
    share: number;
}


/** A marked Confidence level on the curve. */
interface LevelPoint {
    value: number;
    share: number;
    label: string;
}


/** A point of the "when" curve: the share of trials that had finished by the week ending on [date]. */
interface WhenPoint {
    date: Date;
    share: number;
}


/** A marked Confidence level on the "when" curve. */
interface WhenMark extends WhenPoint {
    label: string;
}


/** What the card shows in "when" mode. */
interface WhenView {
    trials: number;
    /** [weekEnding] is a yyyy-MM-dd Sunday, null when the level is not reached within 2 years. */
    levels: {level: number, weeks: number | null, weekEnding: string | null, label: string}[];
    curve: WhenPoint[];
    marks: WhenMark[];
}


/**
 * The Forecast card: a Monte Carlo forecast of the project's Throughput (see [simulateForecast]) over the Forecast
 * window, which is the dashboard date range minus the current week. "How many by date": the user enters a date and the
 * card shows how many issues will be done by the end of its week, at the 50, 70, 85 and 95 percent Confidence levels,
 * as text and marked on the chart of the share of trials reaching each count. Runs in the browser over the data already
 * loaded. Counts the chosen issue types, by default every type but Bug.
 */
@Component({
    selector: 'app-forecast-chart-card',
    imports: [MatBadgeModule, MatButtonModule, MatIconModule, MatMenuModule],
    templateUrl: './forecast-chart-card.html',
    styleUrl: './forecast-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ForecastChartCard implements OnDestroy {


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    private readonly dateRange = inject(DashboardDateRange);


    /** The question being asked: how many issues by a date, or when a number of issues will be done. */
    protected readonly mode = signal<'howMany' | 'when'>('howMany');


    /** The number of issues the user entered for "when", as typed, or empty. */
    protected readonly issues = signal('');


    /** The date the user entered, yyyy-MM-dd, or empty. */
    protected readonly date = signal('');


    /** Every issue type the project's issues have. */
    protected readonly issueTypes = computed(() => [...new Set(this.data().issues.map(i => i.issueType))].sort());


    /** The types chosen by the viewer; null means the default, every type but Bug. */
    private readonly chosenTypes = signal<string[] | null>(null);


    /** The types counted: the viewer's choice, or by default every type but Bug (all of them when there is no Bug). */
    protected readonly selectedTypes = computed(() => this.chosenTypes() ?? defaultIssueTypes(this.data()));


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


    protected readonly window = computed(() =>
        forecastWindow(this.data(), this.dateRange.applied(), this.selectedTypes(), DateTime.now())
    );


    /** The Forecast start, as a short date for the note. */
    protected readonly forecastStartLabel = computed(() => DateTime.fromISO(this.window().forecastStart).toLocaleString(DateTime.DATE_MED));


    /** What the card is asked, or why it cannot be: the question, or a message for the user. */
    private readonly question = computed((): {request: ForecastRequest} | {problem: string} => {

        const history = checkForecastHistory(this.window().weeks);
        if (!history.enough) {
            return {problem: historyMessage(history)};
        }

        if (this.mode() === 'when') {
            const issues = Number(this.issues());
            if (this.issues().trim() === '') {
                return {problem: 'Enter a number of issues to forecast when they will be done'};
            }
            if (!Number.isInteger(issues) || issues < 1) {
                return {problem: 'Enter a whole number of issues, 1 or more'};
            }
            return {request: {mode: 'when', issues}};
        }

        const date = this.date();
        if (!date) {
            return {problem: 'Enter a date to forecast how many issues will be done by then'};
        }
        const weeks = weeksThrough(this.window().forecastStart, date);
        if (weeks === 0) {
            return {problem: `Enter a date on or after the forecast start, the week of ${this.forecastStartLabel()}`};
        }
        return {request: {mode: 'howMany', weeks}};

    });


    protected readonly problem = computed(() => {
        const question = this.question();
        return 'problem' in question ? question.problem : null;
    });


    /** The simulation of the current question over the window, or null when it cannot be asked. */
    private readonly simulation = computed((): ForecastResult | WhenResult | null => {

        const question = this.question();
        if ('problem' in question) {
            return null;
        }
        const weeks = this.window().weeks;
        if (weeks.length === 0) {
            return null;
        }
        const counts = weeks.map(w => w.count);
        const seed = seedFrom(`${weeks.map(w => w.monday).join(',')}|${counts.join(',')}|${JSON.stringify(question.request)}`);
        return question.request.mode === 'when'
            ? simulateWhen(counts, question.request.issues, seed)
            : simulateForecast(counts, question.request, seed);

    });


    protected readonly result = computed((): ForecastResult | null => {
        const simulation = this.simulation();
        return simulation && !('cappedTrials' in simulation) ? simulation : null;
    });


    /** "When" mode: each Confidence level as a week-ending date (or not reached), and the curve of trials finished by each week. */
    protected readonly whenResult = computed((): WhenView | null => {

        const simulation = this.simulation();
        if (!simulation || !('cappedTrials' in simulation)) {
            return null;
        }
        const start = this.window().forecastStart;
        const levels = simulation.levels.map(l => ({
            level: l.level,
            weekEnding: l.weeks === null ? null : weekEnding(start, l.weeks),
            weeks: l.weeks,
            label: l.weeks === null ? 'not reached within 2 years' : DateTime.fromISO(weekEnding(start, l.weeks)).toLocaleString(DateTime.DATE_MED),
        }));

        const curve: WhenPoint[] = [];
        let finished = 0;
        for (const bucket of simulation.distribution) {
            finished += bucket.trials;
            curve.push({date: DateTime.fromISO(weekEnding(start, bucket.weeks)).toJSDate(), share: 100 * finished / simulation.trials});
        }
        const marks = levels.filter(l => l.weekEnding !== null)
            .map(l => ({date: DateTime.fromISO(l.weekEnding!).toJSDate(), share: l.level, label: `${l.level}%`}));

        return {trials: simulation.trials, levels, curve, marks};

    });


    /** The week-ending date of the week containing the entered date, for the heading of the result. */
    protected readonly throughDate = computed(() =>
        this.date() ? DateTime.fromISO(this.date()).endOf('week').toLocaleString(DateTime.DATE_MED) : ''
    );


    constructor() {

        // Another project starts with the default selection
        effect(() => {
            this.data().projectId;
            untracked(() => this.chosenTypes.set(null));
        });

        effect(() => this.draw(this.result(), this.whenResult()));
    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    protected setDate(value: string): void {
        this.date.set(value);
    }


    private draw(result: ForecastResult | null, when: WhenView | null): void {

        const options = when ? this.whenOptions(when) : this.howManyOptions(result);

        if (this.chart) {
            this.chart.update(options);
        } else {
            this.chart = AgCharts.create(options);
        }

    }


    /** "When": the share of trials finished by each week-ending date, with the Confidence levels marked. */
    private whenOptions(when: WhenView): AgCartesianChartOptions {

        return {
            container: this.container().nativeElement,
            data: when.curve,
            legend: {enabled: false},
            series: [
                {
                    type: 'line', xKey: 'date', yKey: 'share', stroke: LINE, strokeWidth: 2,
                    marker: {enabled: true, size: 4, fill: LINE, stroke: LINE},
                    tooltip: {renderer: ({datum}: {datum: WhenPoint}) => ({
                        heading: `Week ending ${DateTime.fromJSDate(datum.date).toLocaleString(DateTime.DATE_MED)}`,
                        data: [{label: 'Trials finished', value: `${datum.share.toFixed(0)}%`}],
                    })},
                },
                {
                    type: 'scatter', data: when.marks, xKey: 'date', yKey: 'share', labelKey: 'label',
                    size: 10, fill: MARKER, stroke: MARKER,
                    label: {enabled: true, color: MARKER},
                    tooltip: {renderer: ({datum}: {datum: WhenMark}) => ({
                        heading: `${datum.label} confidence`,
                        data: [{label: 'By week ending', value: DateTime.fromJSDate(datum.date).toLocaleString(DateTime.DATE_MED)}],
                    })},
                },
            ],
            axes: {
                x: {type: 'time', position: 'bottom', nice: false, title: {text: 'Week ending'}, gridLine: {enabled: false}},
                y: {type: 'number', position: 'left', min: 0, max: 100, nice: false, interval: {step: 25}, title: {text: 'Trials finished (%)'}},
            },
        };

    }


    private howManyOptions(result: ForecastResult | null): AgCartesianChartOptions {

        const curve: CurvePoint[] = [];
        const levels: LevelPoint[] = [];

        if (result) {
            let remaining = result.trials;
            for (const bucket of result.distribution) {
                curve.push({value: bucket.value, share: 100 * remaining / result.trials});
                remaining -= bucket.trials;
            }
            levels.push(...result.levels.map(l => ({value: l.value, share: l.level, label: `${l.level}%`})));
        }

        return {
            container: this.container().nativeElement,
            data: curve,
            legend: {enabled: false},
            series: [
                {
                    type: 'line', xKey: 'value', yKey: 'share', stroke: LINE, strokeWidth: 2,
                    marker: {enabled: true, size: 4, fill: LINE, stroke: LINE},
                    tooltip: {renderer: ({datum}: {datum: CurvePoint}) => ({
                        heading: `${datum.value} issues`, data: [{label: 'Trials reaching it', value: `${datum.share.toFixed(0)}%`}],
                    })},
                },
                {
                    type: 'scatter', data: levels, xKey: 'value', yKey: 'share', labelKey: 'label',
                    size: 10, fill: MARKER, stroke: MARKER,
                    label: {enabled: true, color: MARKER},
                    tooltip: {renderer: ({datum}: {datum: LevelPoint}) => ({
                        heading: `${datum.label} confidence`, data: [{label: 'At least', value: `${datum.value} issues`}],
                    })},
                },
            ],
            axes: {
                x: {type: 'number', position: 'bottom', nice: false, title: {text: 'Issues done'}, gridLine: {enabled: false}},
                y: {type: 'number', position: 'left', min: 0, max: 100, nice: false, interval: {step: 25}, title: {text: 'Trials reaching it (%)'}},
            },
        };

    }


}
