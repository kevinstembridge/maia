import {ThroughputWeekCount} from './weekly-throughput';
import {checkForecastHistory, MIN_HISTORY_WEEKS} from './forecast-history';


function weeks(...counts: number[]): ThroughputWeekCount[] {
    return counts.map((count, i) => ({monday: `2024-03-${String(4 + 7 * i).padStart(2, '0')}`, count, tickets: []}));
}


describe('checkForecastHistory', () => {

    it('needs at least 4 weeks', () => {
        expect(MIN_HISTORY_WEEKS).toEqual(4);
        expect(checkForecastHistory(weeks(1, 2, 3))).toEqual({enough: false, reason: 'tooFewWeeks', weeks: 3});
        expect(checkForecastHistory([])).toEqual({enough: false, reason: 'tooFewWeeks', weeks: 0});
        expect(checkForecastHistory(weeks(1, 2, 3, 4))).toEqual({enough: true});
    });

    it('reports too few weeks before all-zero weeks', () => {
        expect(checkForecastHistory(weeks(0, 0))).toEqual({enough: false, reason: 'tooFewWeeks', weeks: 2});
    });

    it('refuses a window where every week has zero Throughput', () => {
        expect(checkForecastHistory(weeks(0, 0, 0, 0, 0))).toEqual({enough: false, reason: 'noThroughput'});
    });

    it('accepts a window with a single non-zero week', () => {
        expect(checkForecastHistory(weeks(0, 0, 0, 1))).toEqual({enough: true});
    });

});
