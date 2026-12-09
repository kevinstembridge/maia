import {DateTime} from 'luxon';
import {ChartData} from '@app/services/amy-project-api';
import {ThroughputWeekCount, weeklyThroughput} from './weekly-throughput';


/** The weeks a Monte Carlo forecast resamples, and where it starts. */
export interface ForecastWindow {
    /** The Throughput of each complete week, oldest first, zero weeks included. */
    weeks: ThroughputWeekCount[];
    /** The Forecast start: the Monday after [today], as a yyyy-MM-dd date in the browser's time zone. */
    forecastStart: string;
}


/** The number of complete weeks used when the dashboard has no date range. */
export const DEFAULT_WINDOW_WEEKS = 12;


/**
 * The Forecast window: the Throughput of the whole Monday-to-Sunday weeks lying fully inside [range] (epoch millis), or of
 * the last [DEFAULT_WINDOW_WEEKS] complete weeks when [range] is null, counting only the [issueTypes]. A week the range
 * covers only partly at its start or end is never in it, nor is the current week; weeks with no Throughput are. Takes [today] rather than reading the clock.
 */
export function forecastWindow(
    data: ChartData, range: {start: number, end: number} | null, issueTypes: readonly string[], today: DateTime
): ForecastWindow {

    const thisMonday = today.startOf('week');
    const lastCompleteEnd = thisMonday.toMillis() - 1;

    const start = range?.start ?? thisMonday.minus({weeks: DEFAULT_WINDOW_WEEKS}).toMillis();
    const end = Math.min(range?.end ?? lastCompleteEnd, lastCompleteEnd);

    return {
        weeks: start > end ? [] : weeklyThroughput(data, {start, end}, issueTypes).filter(w => isWholeWeekWithin(w.monday, start, end)),
        forecastStart: thisMonday.plus({weeks: 1}).startOf('week').toISODate()!,
    };

}


/**
 * The number of whole weeks from the Forecast start through the week containing [date] (both yyyy-MM-dd dates); 0 when the
 * date lies before the Forecast start.
 */
export function weeksThrough(forecastStart: string, date: string): number {

    const first = DateTime.fromISO(forecastStart).startOf('week');
    const last = DateTime.fromISO(date).startOf('week');
    return last < first ? 0 : Math.round(last.diff(first, 'weeks').weeks) + 1;

}


/** The week-ending Sunday (yyyy-MM-dd) of the [weeks]th week counted from the Forecast start; 1 is the Forecast start's own week. */
export function weekEnding(forecastStart: string, weeks: number): string {

    return DateTime.fromISO(forecastStart).startOf('week').plus({weeks: weeks - 1}).endOf('week').toISODate()!;

}


/** Whether the Monday-to-Sunday week starting [monday] (yyyy-MM-dd) lies wholly inside [start, end] (epoch millis). */
function isWholeWeekWithin(monday: string, start: number, end: number): boolean {

    const first = DateTime.fromISO(monday);
    return first.toMillis() >= start && first.plus({weeks: 1}).toMillis() - 1 <= end;

}


/**
 * Why [date] (yyyy-MM-dd) cannot be forecast to, or null when it can: 'past' when it is today or earlier, 'currentWeek'
 * when it is later than [today] but before the Forecast start, because the current week is not forecast.
 */
export function dateBeforeForecastStart(forecastStart: string, date: string, today: DateTime): 'past' | 'currentWeek' | null {

    if (date >= forecastStart) {
        return null;
    }
    return date > today.toISODate()! ? 'currentWeek' : 'past';

}
