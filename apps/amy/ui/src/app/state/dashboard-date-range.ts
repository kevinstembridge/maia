import {computed, Injectable, signal} from '@angular/core';
import {DateTime} from 'luxon';


/** The completion-date range the dashboard starts with: this many days back from today. It is not one of the quick options. */
const DEFAULT_RANGE_DAYS = 90;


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
    return lastDays(DEFAULT_RANGE_DAYS);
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
     * [applied] when the user has chosen a range, null while the default is in force (until the user chooses one, or the
     * dashboard is shown for another project). For cards that do their own thing by default, such as the Forecast with its
     * last 12 complete weeks.
     */
    readonly explicitlyApplied = computed((): DateRangeMillis | null => this._explicit() ? this.applied() : null);


    private projectId: string | null = null;


    set(range: DateRange): void {
        this._selected.set(range);
        this._explicit.set(true);
        this.save(range);
    }


    /**
     * Starts showing the project [projectId]: the range the browser remembers for it, else the default. A remembered quick
     * option is recomputed from today, so "Last 4 weeks" stays the last 4 weeks.
     */
    open(projectId: string): void {
        this.projectId = projectId;
        const remembered = this.load();
        if (remembered) {
            this._selected.set(remembered);
            this._explicit.set(true);
        } else {
            this.reset();
        }
    }


    reset(): void {
        this._selected.set(defaultDateRange());
        this._explicit.set(false);
    }


    private storageKey(): string | null {
        return this.projectId ? `amy.date-range.${this.projectId}` : null;
    }


    private save(range: DateRange): void {
        const key = this.storageKey();
        if (!key) {
            return;
        }
        try {
            localStorage.setItem(key, JSON.stringify(
                {start: range.start.toISODate(), end: range.end.toISODate(), presetKey: range.presetKey ?? null}));
        } catch {
            // Storage full or blocked: the range lasts until the page closes
        }
    }


    private load(): DateRange | null {
        const key = this.storageKey();
        if (!key) {
            return null;
        }
        try {
            const saved = JSON.parse(localStorage.getItem(key) ?? 'null');
            const preset = DATE_RANGE_PRESETS.find(p => p.key === saved?.presetKey);
            if (preset) {
                return lastDays(preset.days, preset.key);
            }
            const start = DateTime.fromISO(saved?.start);
            const end = DateTime.fromISO(saved?.end);
            return start.isValid && end.isValid && start <= end ? {start, end} : null;
        } catch {
            return null;
        }
    }


}
