import {
    ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, input, OnDestroy, signal, untracked, viewChild
} from '@angular/core';
import {AgCartesianChartOptions, AgChartInstance, AgCharts, AllCommunityModule, ModuleRegistry} from 'ag-charts-community';
import {MatButtonModule} from '@angular/material/button';
import {MatDialog} from '@angular/material/dialog';
import {MatIconModule} from '@angular/material/icon';
import {MatDatepickerModule} from '@angular/material/datepicker';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {DateTime} from 'luxon';
import {ChartData} from '@app/services/amy-project-api';
import {DateRangeDialog, DateRangeDialogData} from '../date-range-dialog/date-range-dialog';
import {DateRange, lastDays} from '@app/state/dashboard-date-range';
import {seedFrom} from '@app/state/forecast-monte-carlo';
import {FORECAST_MODES, ForecastModeKey, ForecastView} from '@app/state/forecast-modes';
import {checkForecastWindow, windowMessage} from '@app/state/forecast-window-check';
import {DEFAULT_WINDOW_WEEKS, forecastWindow} from '@app/state/forecast-window';
import {createIssueTypeSelection} from '@app/state/issue-type-selection';
import {defaultIssueTypes} from '@app/state/weekly-throughput';
import {IssueTypeMenu, IssueTypeSummary} from '../issue-type-filter/issue-type-filter';
import {ChartHelp} from '../chart-help/chart-help';
import {FORECAST_HELP} from '../chart-help/chart-help-content';


// Registering again is harmless; the card must not rely on another card having done it
ModuleRegistry.registerModules([AllCommunityModule]);


/**
 * The Forecast card: a Monte Carlo forecast of the project's Throughput (see [FORECAST_MODES]) over the Forecast
 * window: the last 12 complete weeks until the user chooses a sample window with the card's own date range, which is independent of the dashboard's, then that range minus the current week. The
 * user picks a mode ("how many by date" or "when will N be done"), enters its input, and sees the result at the 50, 70,
 * 85 and 95 percent Confidence levels as text and marked on a chart. Runs in the browser over the data already loaded.
 * Counts the chosen issue types, by default every type but Bug.
 */
@Component({
    selector: 'app-forecast-chart-card',
    imports: [ChartHelp, IssueTypeMenu, IssueTypeSummary, MatButtonModule, MatDatepickerModule, MatIconModule, MatFormFieldModule, MatInputModule],
    templateUrl: './forecast-chart-card.html',
    styleUrl: './forecast-chart-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ForecastChartCard implements OnDestroy {


    protected readonly help = FORECAST_HELP;



    readonly data = input.required<ChartData>();


    private readonly container = viewChild.required<ElementRef<HTMLElement>>('chart');


    private chart: AgChartInstance | null = null;


    private readonly dialog = inject(MatDialog);


    /** The sample window the user chose for this card, or null while the default (the last 12 complete weeks) is in force. */
    protected readonly windowRange = signal<DateRange | null>(null);


    /** [windowRange] as epoch milliseconds, the start of its first day to the end of its last. */
    private readonly windowMillis = computed(() => {
        const range = this.windowRange();
        return range ? {start: range.start.startOf('day').toMillis(), end: range.end.endOf('day').toMillis()} : null;
    });


    /** The forecast's modes, in the order the card offers them. */
    protected readonly modes = Object.values(FORECAST_MODES);


    /** The question being asked: how many issues by a date, or when a number of issues will be done. */
    protected readonly modeKey = signal<ForecastModeKey>('howMany');


    /** The mode being asked, which knows its input, its forecast and its chart. */
    protected readonly mode = computed(() => FORECAST_MODES[this.modeKey()]);


    /** What the user typed for each mode, as typed (a yyyy-MM-dd date for "how many", an issue count for "when"), or empty. */
    private readonly inputs = signal<Record<ForecastModeKey, string>>({howMany: '', when: ''});


    /** The user's input for the mode being asked. */
    protected readonly input = computed(() => this.inputs()[this.modeKey()]);


    /** The types the viewer counts, by default every type but Bug. */
    protected readonly issueTypeSelection = createIssueTypeSelection(
        computed(() => this.data().issues.map(i => i.issueType)),
        computed(() => defaultIssueTypes(this.data())),
        computed(() => this.data().projectId)
    );


    /** The Forecast window: the whole weeks the forecast learns from, and the Forecast start. */
    protected readonly forecastWindowData = computed(() =>
        forecastWindow(this.data(), this.windowMillis(), this.issueTypeSelection.selected(), DateTime.now())
    );


    /** Which weeks the forecast learns from: the last 12 complete weeks until the user chooses a date range, then that range. */
    protected readonly windowNote = computed(() => {
        const range = this.windowRange();
        if (!range) {
            return `Using the last ${DEFAULT_WINDOW_WEEKS} complete weeks`;
        }
        const {start, end} = range;
        return `Using the date range ${start.toLocaleString(DateTime.DATE_SHORT)} \u2013 ${end.toLocaleString(DateTime.DATE_SHORT)}`;
    });


    /** The Forecast start, as a short date for the note. */
    protected readonly forecastStartLabel = computed(() => DateTime.fromISO(this.forecastWindowData().forecastStart).toLocaleString(DateTime.DATE_MED));


    /** What the card is asked, or why it cannot be: the question to run, or a message for the user. */
    private readonly question = computed(() => {

        const windowCheck = checkForecastWindow(this.forecastWindowData().weeks);
        if (!windowCheck.enough) {
            return {problem: windowMessage(windowCheck)};
        }

        return this.mode().question(this.input(), {
            forecastStart: this.forecastWindowData().forecastStart, forecastStartLabel: this.forecastStartLabel(), today: DateTime.now(),
        });

    });


    protected readonly problem = computed(() => {
        const question = this.question();
        return 'problem' in question ? question.problem : null;
    });


    /** The forecast of the current question over the window, ready to show, or null when it cannot be asked. */
    protected readonly forecast = computed((): ForecastView | null => {

        const question = this.question();
        if ('problem' in question) {
            return null;
        }
        const weeks = this.forecastWindowData().weeks;
        if (weeks.length === 0) {
            return null;
        }
        const counts = weeks.map(w => w.count);
        return question.run(counts, seedFrom(`${weeks.map(w => w.monday).join(',')}|${counts.join(',')}|${question.seedKey}`));

    });


    /** The "how many" date as the date picker holds it: null until a valid date is entered. */
    protected readonly dateValue = computed(() => {
        const iso = this.inputs().howMany;
        const date = iso ? DateTime.fromISO(iso) : null;
        return date?.isValid ? date : null;
    });


    /** The date picker's value, kept as the yyyy-MM-dd the forecast reads; an incomplete or unreadable date is empty. */
    protected setDate(value: DateTime | null): void {
        this.setInput(value?.isValid ? value.toISODate()! : '');
    }


    protected editWindow(): void {
        const data: DateRangeDialogData = this.windowRange() ?? lastDays(DEFAULT_WINDOW_WEEKS * 7, '12-weeks');
        this.dialog.open<DateRangeDialog, DateRangeDialogData, DateRange>(DateRangeDialog, {data})
            .afterClosed().subscribe(range => {
                if (range) {
                    this.windowRange.set(range);
                }
            });
    }


    protected resetWindow(): void {
        this.windowRange.set(null);
    }


    protected setInput(value: string): void {
        this.inputs.update(inputs => ({...inputs, [this.modeKey()]: value}));
    }


    constructor() {

        // Another project starts with the default sample window
        effect(() => {
            this.data().projectId;
            untracked(() => this.windowRange.set(null));
        });

        effect(() => this.draw(this.mode().chartOptions(this.forecast())));
    }


    ngOnDestroy(): void {
        this.chart?.destroy();
    }


    private draw(chartOptions: AgCartesianChartOptions): void {

        const options = {...chartOptions, container: this.container().nativeElement};

        if (this.chart) {
            this.chart.update(options);
        } else {
            this.chart = AgCharts.create(options);
        }

    }


}
