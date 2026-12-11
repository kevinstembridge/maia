import {AgCartesianChartOptions} from 'ag-charts-community';
import {DateTime} from 'luxon';
import {CAUTION_WEEKS, runForecast, runWhenForecast} from './forecast-monte-carlo';
import {dateBeforeForecastStart, weekEnding, weeksThrough} from './forecast-window';


const LINE = '#1976d2';
const MARKER = '#d32f2f';


/** The two questions a forecast answers. */
export type ForecastModeKey = 'howMany' | 'when';


/** What a mode needs to read its input: the Forecast start (yyyy-MM-dd) and today. */
export interface ForecastContext {
    forecastStart: string;
    /** The Forecast start as a short date, for messages. */
    forecastStartLabel: string;
    today: DateTime;
}


/** The input a mode asks for, as the card's input element. */
export interface ForecastInputSpec {
    id: string;
    label: string;
    type: 'date' | 'number';
    testId: string;
    min?: string;
    step?: string;
}


/** One Confidence level of a forecast result, ready to show. */
export interface ForecastLevelView {
    level: number;
    /** The level's value as shown, for example "4 issues" or a week-ending date. */
    label: string;
    /** "How many" only: the number of issues. */
    value: number | null;
    /** "When" only: the week-ending yyyy-MM-dd, null when not reached within 5 years. */
    weekEnding: string | null;
}


/** A forecast result, ready to show as text and to draw. */
export interface ForecastView {
    /** The sentence introducing the levels. */
    heading: string;
    levels: ForecastLevelView[];
    /** The points of the chart's curve and its marked Confidence levels, in the shape of the mode that made them. */
    curve: object[];
    marks: object[];
    /** A sentence to show with the levels, explaining a result that needs it; null when there is nothing to add. */
    notice: string | null;
    /** True when there is nothing to plot, so the card hides the chart rather than showing it empty. */
    hideChart: boolean;
}


/** A question the card can ask: what to run, and under what name to seed it. */
export interface ForecastQuestion {
    /** Identifies the question, so the same window and question always give the same numbers. */
    seedKey: string;
    /** Runs the forecast over the Forecast window's weekly [counts] with [seed]. */
    run(counts: readonly number[], seed: number): ForecastView;
}


/**
 * One of the forecast's questions: everything the card needs to know about it. The card picks a mode and asks it, so it
 * never branches on which mode it is.
 */
export interface ForecastMode {
    key: ForecastModeKey;
    /** The mode's button text. */
    label: string;
    input: ForecastInputSpec;
    /** Reads the user's [raw] input: the question to run, or a message saying what is wrong with it. */
    question(raw: string, context: ForecastContext): ForecastQuestion | {problem: string};
    /** The chart of a [view], or the empty chart of the mode when null. Without its container. */
    chartOptions(view: ForecastView | null): AgCartesianChartOptions;
}


/** A point of the "how many" curve: the share of trials that reached at least [value] issues. */
interface CurvePoint {
    value: number;
    share: number;
}


/** A marked Confidence level on the "how many" curve. */
interface LevelPoint extends CurvePoint {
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


/** What both modes' charts share: a line of the share of trials against [xKey], with the Confidence levels as labelled markers. */
function curveOptions<C, M>(spec: {
    curve: C[], marks: M[], xKey: string,
    xAxis: {type: 'number' | 'time', title: {text: string}}, yTitle: string,
    curveTooltip: (datum: C) => {heading: string, data: {label: string, value: string}[]},
    markTooltip: (datum: M) => {heading: string, data: {label: string, value: string}[]},
}): AgCartesianChartOptions {

    return {
        data: spec.curve,
        legend: {enabled: false},
        series: [
            {
                type: 'line', xKey: spec.xKey, yKey: 'share', stroke: LINE, strokeWidth: 2,
                marker: {enabled: true, size: 4, fill: LINE, stroke: LINE},
                tooltip: {renderer: ({datum}: {datum: C}) => spec.curveTooltip(datum)},
            },
            {
                type: 'scatter', data: spec.marks, xKey: spec.xKey, yKey: 'share', labelKey: 'label',
                size: 10, fill: MARKER, stroke: MARKER,
                label: {enabled: true, color: MARKER},
                tooltip: {renderer: ({datum}: {datum: M}) => spec.markTooltip(datum)},
            },
        ],
        axes: {
            x: {...spec.xAxis, position: 'bottom', nice: false, gridLine: {enabled: false}},
            y: {type: 'number', position: 'left', min: 0, max: 100, nice: false, interval: {step: 25}, title: {text: spec.yTitle}},
        },
    } as AgCartesianChartOptions;

}


/** "How many by date": the issues done by the end of the week of the entered date, with the chart of trials reaching each count. */
const howMany: ForecastMode = {

    key: 'howMany',
    label: 'How many by date',
    input: {id: 'forecast-date', label: 'How many work items will be done by', type: 'date', testId: 'forecast-date'},

    question(date, {forecastStart, forecastStartLabel, today}) {

        if (!date) {
            return {problem: 'Enter a date to forecast how many work items will be done by then'};
        }
        const early = dateBeforeForecastStart(forecastStart, date, today);
        if (early === 'past') {
            return {problem: `That date has passed: enter a date on or after the forecast start, the week of ${forecastStartLabel}`};
        }
        if (early === 'currentWeek') {
            return {problem: `The forecast starts ${forecastStartLabel}; choose a date on or after it`};
        }

        const weeks = weeksThrough(forecastStart, date);
        const through = DateTime.fromISO(date).endOf('week').toLocaleString(DateTime.DATE_MED);

        return {
            seedKey: JSON.stringify({mode: 'howMany', weeks}),
            run(counts, seed): ForecastView {

                const result = runForecast(counts, {mode: 'howMany', weeks}, seed);

                const curve: CurvePoint[] = [];
                let remaining = result.trials;
                for (const bucket of result.distribution) {
                    curve.push({value: bucket.value, share: 100 * remaining / result.trials});
                    remaining -= bucket.trials;
                }

                return {
                    heading: `How many work items could be finished by the end of the week of ${through}? Each percentage is how often that many or more were finished across ${result.trials.toLocaleString()} simulated futures built from your recent weeks.`,
                    levels: result.levels.map(l => ({
                        level: l.level, value: l.value, weekEnding: null, label: `${l.value} ${l.value === 1 ? 'work item' : 'work items'}`,
                    })),
                    curve,
                    marks: result.levels.map((l): LevelPoint => ({value: l.value, share: l.level, label: `${l.level}%`})),
                    notice: null,
                    hideChart: false,
                };

            },
        };

    },

    chartOptions(view) {

        return curveOptions({
            curve: (view?.curve ?? []) as CurvePoint[], marks: (view?.marks ?? []) as LevelPoint[], xKey: 'value',
            xAxis: {type: 'number', title: {text: 'Work items done'}}, yTitle: 'Trials reaching it (%)',
            curveTooltip: (datum: CurvePoint) => ({
                heading: `${datum.value} work items`, data: [{label: 'Trials reaching it', value: `${datum.share.toFixed(0)}%`}],
            }),
            markTooltip: (datum: LevelPoint) => ({
                heading: `${datum.label} confidence`, data: [{label: 'At least', value: `${datum.value} work items`}],
            }),
        });

    },

};


/** "When will N be done": the week-ending date by which each Confidence level of trials had finished N issues. */
const when: ForecastMode = {

    key: 'when',
    label: 'When will N be done',
    input: {id: 'forecast-issues', label: 'When will this many work items be done', type: 'number', testId: 'forecast-issues', min: '1', step: '1'},

    question(raw, {forecastStart}) {

        const issues = Number(raw);
        if (raw.trim() === '') {
            return {problem: 'Enter a number of work items to forecast when they will be done'};
        }
        if (!Number.isInteger(issues) || issues < 1) {
            return {problem: 'Enter a whole number of work items, 1 or more'};
        }

        return {
            seedKey: JSON.stringify({mode: 'when', issues}),
            run(counts, seed): ForecastView {

                const result = runWhenForecast(counts, issues, seed);

                const levels = result.levels.map(l => {
                    const ending = l.weeks === null ? null : weekEnding(forecastStart, l.weeks);
                    const date = ending === null ? null : DateTime.fromISO(ending).toLocaleString(DateTime.DATE_MED);
                    return {
                        level: l.level, value: null, weekEnding: ending,
                        label: ending === null ? 'not reached within 5 years'
                            : l.weeks! > CAUTION_WEEKS ? `${date} (more than 2 years out)` : date!,
                    };
                });

                const curve: WhenPoint[] = [];
                let finished = 0;
                for (const bucket of result.distribution) {
                    finished += bucket.trials;
                    curve.push({date: DateTime.fromISO(weekEnding(forecastStart, bucket.weeks)).toJSDate(), share: 100 * finished / result.trials});
                }
                const marks = levels.filter(l => l.weekEnding !== null)
                    .map((l): WhenMark => ({date: DateTime.fromISO(l.weekEnding!).toJSDate(), share: l.level, label: `${l.level}%`}));

                // What to say when the result needs more than the levels: nothing finishes, some levels do not, or a date is far out
                const perWeek = Math.round(10 * counts.reduce((a, b) => a + b, 0) / counts.length) / 10;
                const notReached = levels.filter(l => l.weekEnding === null).length;
                const farOut = result.levels.some(l => l.weeks !== null && l.weeks > CAUTION_WEEKS);
                const notices: string[] = [];
                if (notReached === levels.length) {
                    notices.push(`At about ${perWeek} work items a week, ${raw} ${issues === 1 ? 'work item' : 'work items'} would take more than 5 years.`);
                } else if (notReached > 0) {
                    notices.push(`At about ${perWeek} work items a week, the levels marked not reached would take more than 5 years.`);
                }
                if (farOut) {
                    notices.push('A date more than 2 years out is a rough guide: the pace of the last weeks may not hold that long.');
                }

                return {
                    heading: `When could ${raw} ${issues === 1 ? 'work item' : 'work items'} be finished? Each percentage is how often that was done by the week ending shown, across ${result.trials.toLocaleString()} simulated futures built from your recent weeks.`,
                    levels, curve, marks,
                    notice: notices.length > 0 ? notices.join(' ') : null,
                    hideChart: notReached === levels.length,
                };

            },
        };

    },

    chartOptions(view) {

        return curveOptions({
            curve: (view?.curve ?? []) as WhenPoint[], marks: (view?.marks ?? []) as WhenMark[], xKey: 'date',
            xAxis: {type: 'time', title: {text: 'Week ending'}}, yTitle: 'Trials finished (%)',
            curveTooltip: (datum: WhenPoint) => ({
                heading: `Week ending ${DateTime.fromJSDate(datum.date).toLocaleString(DateTime.DATE_MED)}`,
                data: [{label: 'Trials finished', value: `${datum.share.toFixed(0)}%`}],
            }),
            markTooltip: (datum: WhenMark) => ({
                heading: `${datum.label} confidence`,
                data: [{label: 'By week ending', value: DateTime.fromJSDate(datum.date).toLocaleString(DateTime.DATE_MED)}],
            }),
        });

    },

};


/** The forecast's modes, in the order the card offers them. */
export const FORECAST_MODES: Record<ForecastModeKey, ForecastMode> = {howMany, when};
