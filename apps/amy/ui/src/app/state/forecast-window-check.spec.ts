import {ThroughputWeekCount} from './weekly-throughput';
import {checkForecastWindow, MIN_WINDOW_WEEKS} from './forecast-window-check';


function weeks(...counts: number[]): ThroughputWeekCount[] {
    return counts.map((count, i) => ({monday: `2024-03-${String(4 + 7 * i).padStart(2, '0')}`, count, byType: {}, tickets: []}));
}


describe('checkForecastWindow', () => {

    it('needs at least 4 weeks', () => {
        expect(MIN_WINDOW_WEEKS).toEqual(4);
        expect(checkForecastWindow(weeks(1, 2, 3))).toEqual({enough: false, reason: 'tooFewWeeks', weeks: 3});
        expect(checkForecastWindow([])).toEqual({enough: false, reason: 'tooFewWeeks', weeks: 0});
        expect(checkForecastWindow(weeks(1, 2, 3, 4))).toEqual({enough: true});
    });

    it('reports too few weeks before all-zero weeks', () => {
        expect(checkForecastWindow(weeks(0, 0))).toEqual({enough: false, reason: 'tooFewWeeks', weeks: 2});
    });

    it('refuses a window where every week has zero Throughput', () => {
        expect(checkForecastWindow(weeks(0, 0, 0, 0, 0))).toEqual({enough: false, reason: 'noThroughput'});
    });

    it('accepts a window with a single non-zero week', () => {
        expect(checkForecastWindow(weeks(0, 0, 0, 1))).toEqual({enough: true});
    });

});
