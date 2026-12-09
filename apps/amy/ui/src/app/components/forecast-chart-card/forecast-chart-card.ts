import {ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, input, OnDestroy, signal, viewChild} from '@angular/core';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {DateTime} from 'luxon';
import {ChartData} from '@app/services/amy-project-api';
import {DashboardDateRange} from '@app/state/dashboard-date-range';
import {ForecastRequest, ForecastResult, seedFrom, simulateForecast} from '@app/state/forecast-simulation';
import {checkForecastHistory, historyMessage} from '@app/state/forecast-history';
import {forecastWindow, weeksThrough} from '@app/state/forecast-window';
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


/**
 * The Forecast card: a Monte Carlo forecast of the project's Throughput (see [simulateForecast]) over the Forecast
 * window, which is the dashboard date range minus the current week. "How many by date": the user enters a date and the
 * card shows how many issues will be done by the end of its week, at the 50, 70, 85 and 95 percent Confidence levels,
 * as text and marked on the chart of the share of trials reaching each count. Runs in the browser over the data already
 * loaded. Counts the default issue types (every type but Bug).
 */
@Component({
    selector: 'app-forecast-chart-card',
    templateUrl: './forecast-chart-card.html',
    styleUrl: './forecast-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ForecastChartCard implements OnDestroy {


    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    private readonly dateRange = inject(DashboardDateRange);


    /** The date the user entered, yyyy-MM-dd, or empty. */
    protected readonly date = signal('');


    protected readonly window = computed(() =>
        forecastWindow(this.data(), this.dateRange.applied(), defaultIssueTypes(this.data()), DateTime.now())
    );


    /** The Forecast start, as a short date for the note. */
    protected readonly forecastStartLabel = computed(() => DateTime.fromISO(this.window().forecastStart).toLocaleString(DateTime.DATE_MED));


    /** What the card is asked, or why it cannot be: the question, or a message for the user. */
    private readonly question = computed((): {request: ForecastRequest} | {problem: string} => {

        const history = checkForecastHistory(this.window().weeks);
        if (!history.enough) {
            return {problem: historyMessage(history)};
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


    protected readonly result = computed((): ForecastResult | null => {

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
        return simulateForecast(counts, question.request, seed);

    });


    /** The week-ending date of the week containing the entered date, for the heading of the result. */
    protected readonly throughDate = computed(() =>
        this.date() ? DateTime.fromISO(this.date()).endOf('week').toLocaleString(DateTime.DATE_MED) : ''
    );


    constructor() {
        effect(() => this.draw(this.result()));
    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    protected setDate(value: string): void {
        this.date.set(value);
    }


    private draw(result: ForecastResult | null): void {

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

        const options: AgCartesianChartOptions = {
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

        if (this.chart) {
            this.chart.update(options);
        } else {
            this.chart = AgCharts.create(options);
        }

    }


}
