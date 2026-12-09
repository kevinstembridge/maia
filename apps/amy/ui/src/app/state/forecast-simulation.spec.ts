import {MAX_WEEKS, seedFrom, simulateForecast, simulateWhen} from './forecast-simulation';


describe('simulateWhen, when will N be done', () => {

    it('gives the known week at every Confidence level when every week had the same Throughput', () => {
        // 3 issues a week: 10 issues are done in the 4th week
        const result = simulateWhen([3, 3, 3, 3], 10, 42);

        expect(result.levels).toEqual([
            {level: 50, weeks: 4}, {level: 70, weeks: 4}, {level: 85, weeks: 4}, {level: 95, weeks: 4},
        ]);
    });

    it('finishes in the first week when one week is enough', () => {
        expect(simulateWhen([5, 5, 5], 1, 1).levels.map(l => l.weeks)).toEqual([1, 1, 1, 1]);
    });

    it('never lets the weeks fall as confidence rises', () => {
        const weeks = simulateWhen([0, 1, 2, 8, 3, 0, 5, 13], 40, 99).levels.map(l => l.weeks as number);

        expect(weeks).toEqual([...weeks].sort((a, b) => a - b));
        expect(weeks[3]).toBeGreaterThan(weeks[0]);
    });

    it('gives identical output for identical counts, issues and seed', () => {
        const counts = [0, 2, 5, 1, 9, 3, 4];

        expect(simulateWhen(counts, 30, seedFrom('a'))).toEqual(simulateWhen(counts, 30, seedFrom('a')));
    });

    it('reports every level as not reached when nothing is ever finished', () => {
        const result = simulateWhen([0, 0, 0, 0], 1, 5);

        expect(result.levels.map(l => l.weeks)).toEqual([null, null, null, null]);
        expect(result.cappedTrials).toEqual(result.trials);
    });

    it('reports the levels beyond the 104-week cap as not reached when more than 5% of trials hit it', () => {
        // One issue in 100 weeks: about 35% of trials have not finished one issue in 104 weeks
        const counts = [...Array(99).fill(0), 1];
        const result = simulateWhen(counts, 1, 11);

        expect(result.cappedTrials / result.trials).toBeGreaterThan(0.05);
        expect(result.levels[0].weeks).not.toBeNull();
        expect(result.levels[0].weeks).toBeLessThanOrEqual(MAX_WEEKS);
        expect(result.levels.slice(1).map(l => l.weeks)).toEqual([null, null, null]);
    });

    it('reports every level when 5% or fewer of the trials hit the cap', () => {
        // One issue in 30 weeks: about 3% of trials have not finished one issue in 104 weeks
        const counts = [...Array(29).fill(0), 1];
        const result = simulateWhen(counts, 1, 11);

        expect(result.cappedTrials / result.trials).toBeLessThanOrEqual(0.05);
        expect(result.levels.every(l => l.weeks !== null && l.weeks <= MAX_WEEKS)).toBe(true);
    });

    it('accounts for every trial in the distribution and the capped trials', () => {
        const result = simulateWhen([0, 1, 2], 6, 3);

        expect(result.distribution.reduce((sum, b) => sum + b.trials, 0) + result.cappedTrials).toEqual(result.trials);
    });

});


describe('simulateForecast, how many by date', () => {

    it('gives the known answer at every Confidence level when every week had the same Throughput', () => {
        const result = simulateForecast([3, 3, 3, 3], {mode: 'howMany', weeks: 4}, 42);

        expect(result.levels).toEqual([
            {level: 50, value: 12}, {level: 70, value: 12}, {level: 85, value: 12}, {level: 95, value: 12},
        ]);
    });

    it('reports the count reached or exceeded in at least that share of trials', () => {
        // One week drawn from [0, 10, 10, 10]: 10 in 75% of trials, 0 in the rest
        const result = simulateForecast([0, 10, 10, 10], {mode: 'howMany', weeks: 1}, 7);

        expect(result.levels).toEqual([
            {level: 50, value: 10}, {level: 70, value: 10}, {level: 85, value: 0}, {level: 95, value: 0},
        ]);
    });

    it('gives identical output for identical counts, request and seed', () => {
        const counts = [0, 2, 5, 1, 9, 3, 4];
        const request = {mode: 'howMany' as const, weeks: 6};

        expect(simulateForecast(counts, request, seedFrom('a'))).toEqual(simulateForecast(counts, request, seedFrom('a')));
    });

    it('seeds differently for different text', () => {
        expect(seedFrom('2024-01-01|2024-03-01|5')).not.toEqual(seedFrom('2024-01-01|2024-03-01|6'));
    });

    it('never lets the level values increase as confidence rises', () => {
        const result = simulateForecast([0, 1, 2, 8, 3, 0, 5, 13], {mode: 'howMany', weeks: 5}, 99);
        const values = result.levels.map(l => l.value);

        expect(values).toEqual([...values].sort((a, b) => b - a));
        expect(values[0]).toBeGreaterThan(values[3]);
    });

    it('accounts for every trial in the distribution', () => {
        const result = simulateForecast([1, 2, 3], {mode: 'howMany', weeks: 3}, 1);

        expect(result.distribution.reduce((sum, b) => sum + b.trials, 0)).toEqual(result.trials);
        expect(result.distribution.map(b => b.value)).toEqual([...result.distribution.map(b => b.value)].sort((a, b) => a - b));
    });

});
