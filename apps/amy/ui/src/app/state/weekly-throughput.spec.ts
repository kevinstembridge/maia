import {Settings} from 'luxon';
import {ChartData, ChartIssue} from '@app/services/amy-project-api';
import {defaultIssueTypes, weeklyThroughput} from './weekly-throughput';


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


describe('weeklyThroughput', () => {

    const zone = Settings.defaultZone;
    const locale = Settings.defaultLocale;

    beforeAll(() => {
        Settings.defaultZone = 'UTC';
        Settings.defaultLocale = 'en-US';
    });

    afterAll(() => {
        Settings.defaultZone = zone;
        Settings.defaultLocale = locale;
    });

    // Mon 2024-01-01 to Sun 2024-01-28 is four weeks
    const range = {start: new Date('2024-01-01T00:00:00Z').getTime(), end: new Date('2024-01-28T23:59:59Z').getTime()};
    const everyType = ['Story', 'Bug'];

    it('groups by calendar month, zero months included', () => {
        const monthRange = {start: new Date('2024-01-15T00:00:00Z').getTime(), end: new Date('2024-03-10T00:00:00Z').getTime()};
        const months = weeklyThroughput(chartData([
            issue('A-1', 'Story', '2024-01-20T10:00:00Z'),
            issue('A-2', 'Bug', '2024-03-05T10:00:00Z'),
            issue('A-3', 'Story', '2024-03-06T10:00:00Z'),
        ]), monthRange, everyType, 'month');
        expect(months.map(m => [m.monday, m.count])).toEqual([['2024-01-01', 1], ['2024-02-01', 0], ['2024-03-01', 2]]);
        expect(months[2].byType).toEqual({Bug: 1, Story: 1});
    });

    it('counts each week by issue type, with only the types of that week', () => {
        const weeks = weeklyThroughput(chartData([
            issue('A-1', 'Story', '2024-01-10T12:00:00Z'),
            issue('A-2', 'Story', '2024-01-11T12:00:00Z'),
            issue('A-3', 'Bug', '2024-01-12T12:00:00Z'),
            issue('A-4', 'Story', '2024-01-17T12:00:00Z'),
        ]), range, everyType);

        expect(weeks.map(w => w.byType)).toEqual([{}, {Story: 2, Bug: 1}, {Story: 1}, {}]);
        weeks.forEach(w => expect(Object.values(w.byType).reduce((a, b) => a + b, 0)).toBe(w.count));
    });

    it('returns one entry per Monday-to-Sunday week the range touches, zero weeks included', () => {
        const weeks = weeklyThroughput(chartData([issue('A-1', 'Story', '2024-01-10T12:00:00Z')]), range, everyType);

        expect(weeks.map(w => [w.monday, w.count])).toEqual([
            ['2024-01-01', 0], ['2024-01-08', 1], ['2024-01-15', 0], ['2024-01-22', 0],
        ]);
    });

    it('counts a Sunday completion in that week and a Monday completion in the next', () => {
        const weeks = weeklyThroughput(chartData([
            issue('A-1', 'Story', '2024-01-14T23:00:00Z'),
            issue('A-2', 'Story', '2024-01-15T00:30:00Z'),
        ]), range, everyType);

        expect(weeks.map(w => w.count)).toEqual([0, 1, 1, 0]);
    });

    it('ignores completions outside the date range', () => {
        const weeks = weeklyThroughput(chartData([
            issue('A-1', 'Story', '2023-12-31T23:00:00Z'),
            issue('A-2', 'Story', '2024-01-29T00:00:00Z'),
        ]), range, everyType);

        expect(weeks.map(w => w.count)).toEqual([0, 0, 0, 0]);
    });

    it('counts only the chosen issue types', () => {
        const data = chartData([
            issue('A-1', 'Story', '2024-01-02T09:00:00Z'),
            issue('A-2', 'Bug', '2024-01-03T09:00:00Z'),
            issue('A-3', 'Task', '2024-01-04T09:00:00Z'),
        ]);

        expect(weeklyThroughput(data, range, ['Story', 'Task'])[0].count).toBe(2);
        expect(weeklyThroughput(data, range, ['Bug'])[0].count).toBe(1);
        expect(weeklyThroughput(data, range, [])[0].count).toBe(0);
    });

    it('counts an issue with no Done entry nowhere, and a reopened one only in its latest Done week', () => {
        // The data holds each issue's most recent entry into Done: null while it has not got there, the later date once re-done
        const weeks = weeklyThroughput(chartData([
            issue('A-1', 'Story', null),
            issue('A-2', 'Story', '2024-01-23T10:00:00Z'),
        ]), range, everyType);

        expect(weeks.map(w => w.count)).toEqual([0, 0, 0, 1]);
        expect(weeks[3].tickets.map(t => t.key)).toEqual(['A-2']);
    });

    it('lists the counted issues of each week as tickets', () => {
        const weeks = weeklyThroughput(chartData([issue('A-1', 'Story', '2024-01-09T10:00:00Z')]), range, everyType);

        expect(weeks[1].tickets).toEqual([{
            key: 'A-1', summary: 'Summary A-1', url: 'https://jira/A-1', countedAt: '2024-01-09T10:00:00Z',
            countedLabel: 'Jan 9, 2024',
        }]);
    });

});


describe('defaultIssueTypes', () => {

    it('is every issue type but Bug in any letter case, sorted', () => {
        const data = chartData([issue('A-1', 'Story', null), issue('A-2', 'BUG', null), issue('A-3', 'Epic', null), issue('A-4', 'Story', null)]);

        expect(defaultIssueTypes(data)).toEqual(['Epic', 'Story']);
    });

    it('is every type when there is no Bug', () => {
        expect(defaultIssueTypes(chartData([issue('A-1', 'Story', null)]))).toEqual(['Story']);
    });

});
