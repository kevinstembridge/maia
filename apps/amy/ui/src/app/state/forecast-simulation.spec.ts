import {seedFrom, simulateForecast} from './forecast-simulation';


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
