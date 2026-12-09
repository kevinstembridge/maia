/** The Confidence levels a Monte Carlo forecast reports, in percent, lowest first. */
export const CONFIDENCE_LEVELS: readonly number[] = [50, 70, 85, 95];


/** The number of trials of every forecast. */
export const TRIALS = 10_000;


/** The question a forecast answers. Today only "how many by date"; "when will N be done" joins this union. */
export type ForecastRequest = {mode: 'howMany', weeks: number};


/** The result at one Confidence level: at least [value] issues done in at least [level] percent of the trials. */
export interface ForecastLevel {
    level: number;
    value: number;
}


/** How many trials ended on each total, ascending by total. */
export interface ForecastBucket {
    value: number;
    trials: number;
}


export interface ForecastResult {
    levels: ForecastLevel[];
    /** The spread of the trials' totals, for plotting. */
    distribution: ForecastBucket[];
    trials: number;
}


/** A 32-bit hash of [text], to seed the generator from the window and the inputs. */
export function seedFrom(text: string): number {
    let hash = 0x811c9dc5;
    for (let i = 0; i < text.length; i++) {
        hash ^= text.charCodeAt(i);
        hash = Math.imul(hash, 0x01000193);
    }
    return hash >>> 0;
}


/** Mulberry32: a small seeded generator returning numbers in [0, 1). */
function randomGenerator(seed: number): () => number {
    let state = seed >>> 0;
    return () => {
        state = (state + 0x6D2B79F5) >>> 0;
        let t = state;
        t = Math.imul(t ^ (t >>> 15), t | 1);
        t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
        return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
}


/**
 * A Monte Carlo forecast: [TRIALS] trials, each resampling (with replacement) the [weeklyCounts], the Throughput of the
 * Forecast window's weeks, once per week asked about. A pure function of its inputs: the same counts, request and [seed]
 * always give the same result. A level's value is the highest total reached or exceeded in at least that share of trials.
 */
export function simulateForecast(weeklyCounts: readonly number[], request: ForecastRequest, seed: number): ForecastResult {

    const random = randomGenerator(seed);
    const totals: number[] = [];

    for (let trial = 0; trial < TRIALS; trial++) {
        let total = 0;
        for (let week = 0; week < request.weeks; week++) {
            total += weeklyCounts[Math.floor(random() * weeklyCounts.length)];
        }
        totals.push(total);
    }

    totals.sort((a, b) => a - b);

    const levels = CONFIDENCE_LEVELS.map(level => ({
        level,
        // The trials from this index up, (100 - level)% of them skipped, are at least this total
        value: totals[Math.floor(TRIALS * (100 - level) / 100)],
    }));

    const buckets = new Map<number, number>();
    for (const total of totals) {
        buckets.set(total, (buckets.get(total) ?? 0) + 1);
    }
    const distribution = [...buckets].map(([value, trials]) => ({value, trials}));

    return {levels, distribution, trials: TRIALS};

}
