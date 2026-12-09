import {computed, Injectable, signal} from '@angular/core';
import {DateTime} from 'luxon';


/** The completion-date range the dashboard starts with (and returns to): this many days back from today. */
const DEFAULT_RANGE_DAYS = 90;
const DEFAULT_RANGE_KEY = '90-days';


/** A completion-date range, both ends whole days in the browser's time zone. */
export interface DateRange {
    start: DateTime;
    end: DateTime;
    /** The key of the quick option this range came from, or undefined for custom dates. */
    presetKey?: string;
}


/** A quick option: the range from this many days back through today. */
export interface DateRangePreset {
    key: string;
    label: string;
    days: number;
}


export const DATE_RANGE_PRESETS: readonly DateRangePreset[] = [
    {key: '4-weeks', label: 'Last 4 weeks', days: 28},
    {key: '12-weeks', label: 'Last 12 weeks', days: 84},
    {key: '26-weeks', label: 'Last 26 weeks', days: 182},
    {key: '52-weeks', label: 'Last 52 weeks', days: 364},
    {key: '90-days', label: 'Last 90 days', days: 90},
];


/** A completion-date range as epoch milliseconds, both ends inclusive. */
export interface DateRangeMillis {
    start: number;
    end: number;
}


/** The range from this many days back through today. */
export function lastDays(days: number, presetKey?: string): DateRange {
    const today = DateTime.now().startOf('day');
    return {start: today.minus({days}), end: today, presetKey};
}


export function defaultDateRange(): DateRange {
    return lastDays(DEFAULT_RANGE_DAYS, DEFAULT_RANGE_KEY);
}


/**
 * The dashboard's completion-date range. Provided by the dashboard page, which shows it and opens the dialog that
 * changes it, so the cards that filter by it (today the cycle time chart) read the applied range from here.
 */
@Injectable()
export class DashboardDateRange {


    private readonly _selected = signal<DateRange>(defaultDateRange());


    private readonly _explicit = signal(false);


    /** The range in force. */
    readonly selected = this._selected.asReadonly();


    /** [selected] as epoch milliseconds, the start of its first day to the end of its last. */
    readonly applied = computed((): DateRangeMillis => {
        const {start, end} = this._selected();
        return {start: start.startOf('day').toMillis(), end: end.endOf('day').toMillis()};
    });


    /**
     * [applied] when the user has chosen a range, null while the default is in force, which includes the user returning to it
     * with its quick option. For cards that do their own thing by default, such as the Forecast with its last 12 complete weeks.
     */
    readonly explicitlyApplied = computed((): DateRangeMillis | null => this._explicit() ? this.applied() : null);


    set(range: DateRange): void {
        this._selected.set(range);
        this._explicit.set(range.presetKey !== DEFAULT_RANGE_KEY);
    }


    reset(): void {
        this._selected.set(defaultDateRange());
        this._explicit.set(false);
    }


}
