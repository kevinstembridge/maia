import {DateTime, Settings} from 'luxon';
import {ChartData, ChartIssue} from '@app/services/amy-project-api';
import {checkForecastWindow} from './forecast-window-check';
import {dateBeforeForecastStart, forecastWindow, weekEnding, weeksThrough} from './forecast-window';


describe('weekEnding', () => {

    it('is the Sunday ending the nth week counted from the Forecast start', () => {
        expect(weekEnding('2026-06-15', 1)).toEqual('2026-06-21');
        expect(weekEnding('2026-06-15', 3)).toEqual('2026-07-05');
    });

});


function issue(key: string, issueType: string, enteredDoneOrLaterAt: string | null): ChartIssue {
    return {
        key, summary: `Summary ${key}`, issueType, url: `https://jira/${key}`, column: null, onBoard: true,
        enteredCurrentColumnAt: null, enteredStartedOrDoneAt: null, enteredDoneAt: enteredDoneOrLaterAt,
        createdAt: '2024-01-01T00:00:00Z', columnVisits: [],
    };
}


function chartData(issues: ChartIssue[]): ChartData {
    return {issues} as ChartData;
}


function millis(iso: string): number {
    return new Date(iso).getTime();
}


describe('forecastWindow', () => {

    const zone = Settings.defaultZone;

    beforeAll(() => {
        Settings.defaultZone = 'UTC';
    });

    afterAll(() => {
        Settings.defaultZone = zone;
    });

    // Wednesday 2024-03-13: the current week starts Monday 11 March, the Forecast start is Monday 18 March
    const today = DateTime.fromISO('2024-03-13T10:00:00Z');
    const everyType = ['Story', 'Bug'];

    it('uses the last 12 complete weeks when no date range is set, zero weeks kept', () => {
        const window = forecastWindow(chartData([issue('A-1', 'Story', '2024-03-05T12:00:00Z')]), null, everyType, today);

        expect(window.weeks.length).toEqual(12);
        expect(window.weeks[0].monday).toEqual('2023-12-18');
        expect(window.weeks[11].monday).toEqual('2024-03-04');
        expect(window.weeks.map(w => w.count)).toEqual([0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1]);
    });

    it('leaves out the current week even when it holds completions or the range reaches it', () => {
        const data = chartData([issue('A-1', 'Story', '2024-03-05T12:00:00Z'), issue('A-2', 'Story', '2024-03-12T12:00:00Z')]);
        const window = forecastWindow(data, {start: millis('2024-02-26T00:00:00Z'), end: millis('2024-03-17T23:59:59.999Z')}, everyType, today);

        expect(window.weeks.map(w => w.monday)).toEqual(['2024-02-26', '2024-03-04']);
        expect(window.weeks.map(w => w.count)).toEqual([0, 1]);
    });

    it('starts the forecast on the Monday after today', () => {
        expect(forecastWindow(chartData([]), null, everyType, today).forecastStart).toEqual('2024-03-18');
        // On a Monday the current week still runs to Sunday
        expect(forecastWindow(chartData([]), null, everyType, DateTime.fromISO('2024-03-11T00:30:00Z')).forecastStart).toEqual('2024-03-18');
        expect(forecastWindow(chartData([]), null, everyType, DateTime.fromISO('2024-03-17T23:30:00Z')).forecastStart).toEqual('2024-03-18');
    });

    it('follows the date range, counting only the issue types it is given', () => {
        const data = chartData([
            issue('A-1', 'Story', '2024-02-07T12:00:00Z'), issue('A-2', 'Bug', '2024-02-08T12:00:00Z'),
            issue('A-3', 'Story', '2024-02-14T12:00:00Z'), issue('A-4', 'Story', '2024-01-10T12:00:00Z'),
        ]);
        const range = {start: millis('2024-02-05T00:00:00Z'), end: millis('2024-02-18T23:59:59.999Z')};

        expect(forecastWindow(data, range, ['Story'], today).weeks.map(w => w.count)).toEqual([1, 1]);
        expect(forecastWindow(data, range, everyType, today).weeks.map(w => w.count)).toEqual([2, 1]);
    });

    it('drops a week the range covers only partly at its start or end', () => {
        // Wednesday 2024-02-07 to Wednesday 2024-03-06: the first week (5 Feb) and the last (4 Mar) are only partly covered
        const data = chartData([issue('A-1', 'Story', '2024-02-08T12:00:00Z'), issue('A-2', 'Story', '2024-02-14T12:00:00Z'),
            issue('A-3', 'Story', '2024-03-05T12:00:00Z')]);
        const range = {start: millis('2024-02-07T00:00:00Z'), end: millis('2024-03-06T23:59:59.999Z')};

        const window = forecastWindow(data, range, everyType, today);

        expect(window.weeks.map(w => w.monday)).toEqual(['2024-02-12', '2024-02-19', '2024-02-26']);
        expect(window.weeks.map(w => w.count)).toEqual([1, 0, 0]);
    });

    it('drops the partial first week of a 90-day range that starts mid-week', () => {
        // 90 days ending Sunday 2024-03-10 start on Tuesday 2023-12-12, so the week of 11 Dec is only partly covered
        const range = {start: millis('2023-12-12T00:00:00Z'), end: millis('2024-03-10T23:59:59.999Z')};

        const window = forecastWindow(chartData([]), range, everyType, today);

        expect(window.weeks[0].monday).toEqual('2023-12-18');
        expect(window.weeks[window.weeks.length - 1].monday).toEqual('2024-03-04');
        expect(window.weeks.length).toEqual(12);
    });

    it('fails the 4-week window guard when only 3 whole weeks sit between partial edges', () => {
        // Wed 2024-02-07 to Tue 2024-03-05: whole weeks 12, 19 and 26 Feb, plus partial weeks of 5 Feb and 4 Mar
        const range = {start: millis('2024-02-07T00:00:00Z'), end: millis('2024-03-05T23:59:59.999Z')};

        const window = forecastWindow(chartData([issue('A-1', 'Story', '2024-02-14T12:00:00Z')]), range, everyType, today);

        expect(window.weeks.length).toEqual(3);
        expect(checkForecastWindow(window.weeks)).toEqual({enough: false, reason: 'tooFewWeeks', weeks: 3});
    });

    it('is empty when the range lies wholly in the current week or later', () => {
        const range = {start: millis('2024-03-12T00:00:00Z'), end: millis('2024-04-12T23:59:59.999Z')};

        expect(forecastWindow(chartData([]), range, everyType, today).weeks).toEqual([]);
    });

});


describe('weeksThrough', () => {

    it('counts whole weeks from the Forecast start through the week containing the date', () => {
        expect(weeksThrough('2024-03-18', '2024-03-18')).toEqual(1);
        expect(weeksThrough('2024-03-18', '2024-03-24')).toEqual(1);
        expect(weeksThrough('2024-03-18', '2024-03-25')).toEqual(2);
        expect(weeksThrough('2024-03-18', '2024-04-14')).toEqual(4);
    });

    it('is 0 for a date before the Forecast start', () => {
        expect(weeksThrough('2024-03-18', '2024-03-17')).toEqual(0);
        expect(weeksThrough('2024-03-18', '2023-01-01')).toEqual(0);
    });

});


describe('dateBeforeForecastStart', () => {

    const today = DateTime.fromISO('2024-03-13T10:00:00Z');

    it('tells a past date from a later date in the current week', () => {
        expect(dateBeforeForecastStart('2024-03-18', '2024-03-12', today)).toEqual('past');
        expect(dateBeforeForecastStart('2024-03-18', '2024-03-13', today)).toEqual('past');
        expect(dateBeforeForecastStart('2024-03-18', '2024-03-14', today)).toEqual('currentWeek');
        expect(dateBeforeForecastStart('2024-03-18', '2024-03-17', today)).toEqual('currentWeek');
    });

    it('accepts the Forecast start and later', () => {
        expect(dateBeforeForecastStart('2024-03-18', '2024-03-18', today)).toBeNull();
        expect(dateBeforeForecastStart('2024-03-18', '2025-01-01', today)).toBeNull();
    });

});
