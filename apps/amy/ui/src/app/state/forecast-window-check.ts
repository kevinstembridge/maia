import {ThroughputWeekCount} from './weekly-throughput';


/** The fewest weeks a Forecast window may hold for a Monte Carlo forecast will resample. */
export const MIN_WINDOW_WEEKS = 4;


/** Whether the Forecast window holds enough weeks to forecast from, and if not, why. */
export type WindowCheck =
    | {enough: true}
    | {enough: false, reason: 'tooFewWeeks', weeks: number}
    | {enough: false, reason: 'noThroughput'};


/**
 * Guards a forecast against a misleading Forecast window: fewer than [MIN_WINDOW_WEEKS] weeks, or every week with zero Throughput.
 * Every forecast mode and issue type goes through this before forecasting.
 */
export function checkForecastWindow(weeks: readonly ThroughputWeekCount[]): WindowCheck {

    if (weeks.length < MIN_WINDOW_WEEKS) {
        return {enough: false, reason: 'tooFewWeeks', weeks: weeks.length};
    }
    if (weeks.every(w => w.count === 0)) {
        return {enough: false, reason: 'noThroughput'};
    }
    return {enough: true};

}


/** The empty-state message for a failed [check], naming what to widen. */
export function windowMessage(check: Exclude<WindowCheck, {enough: true}>): string {

    if (check.reason === 'tooFewWeeks') {
        const weeks = check.weeks === 1 ? '1 week' : `${check.weeks} weeks`;
        return `Only ${weeks} of history, at least ${MIN_WINDOW_WEEKS} are needed: widen the date range`;
    }
    return 'No work items were done in this date range: widen the date range or the work item types';

}
