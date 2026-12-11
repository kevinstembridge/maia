import {Settings} from 'luxon';
import {DateTime} from 'luxon';
import {FORECAST_MODES, ForecastContext, ForecastQuestion} from './forecast-modes';


const context: ForecastContext = {forecastStart: '2026-12-14', forecastStartLabel: 'Dec 14, 2026', today: DateTime.fromISO('2026-12-10')};


function whenView(issues: number, counts: number[]) {
    const question = FORECAST_MODES.when.question(String(issues), context) as ForecastQuestion;
    return question.run(counts, 42);
}


describe('the "when will N be done" forecast view', () => {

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

    it('shows dates and no notice when everything finishes within 2 years', () => {
        const view = whenView(10, [5, 5, 5, 5]);

        expect(view.notice).toBeNull();
        expect(view.hideChart).toBe(false);
        expect(view.levels.every(l => l.weekEnding !== null && !l.label.includes('2 years'))).toBe(true);
    });

    it('allows up to 5 years, and says a level more than 2 years out is only a rough guide', () => {
        // 5 issues a week for 500 issues is 100 weeks: inside 2 years. 8 issues a week for 1,000 is 125 weeks: past it, within 5
        const view = whenView(1000, [8, 8, 8, 8]);

        expect(view.levels.every(l => l.weekEnding !== null)).toBe(true);
        expect(view.levels.every(l => l.label.includes('more than 2 years out'))).toBe(true);
        expect(view.notice).toContain('rough guide');
        expect(view.hideChart).toBe(false);
    });

    it('says in plain words, and hides the chart, when no trial finishes within 5 years', () => {
        // 835 issues at about 3 a week would take over 5 years
        const view = whenView(835, [2, 3, 4, 3]);

        expect(view.levels.every(l => l.weekEnding === null && l.label === 'not reached within 5 years')).toBe(true);
        expect(view.notice).toBe('At about 3 work items a week, 835 work items would take more than 5 years.');
        expect(view.hideChart).toBe(true);
    });

    it('names the levels that are not reached when only some trials finish within 5 years, and keeps the chart', () => {
        // One issue in 100 weeks: about 7% of trials have not finished within 260 weeks, so only the top level is out of reach
        const counts = [...Array(99).fill(0), 1];
        const view = whenView(2, counts);

        expect(view.levels.map(l => l.weekEnding === null).filter(x => x).length).toBeGreaterThan(0);
        expect(view.levels[0].weekEnding).not.toBeNull();
        expect(view.notice).toContain('not reached');
        expect(view.hideChart).toBe(false);
    });

});
