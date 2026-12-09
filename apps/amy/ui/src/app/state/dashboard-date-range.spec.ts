import {DateTime} from 'luxon';
import {DashboardDateRange, DATE_RANGE_PRESETS, lastDays} from './dashboard-date-range';


describe('DashboardDateRange explicitly applied range', () => {

    it('is null until the user sets a range, though the default range is in force for the other cards', () => {
        const range = new DashboardDateRange();

        expect(range.explicitlyApplied()).toBeNull();
        expect(range.applied().end).toBeGreaterThan(range.applied().start);
    });

    it('is the applied range once the user sets one', () => {
        const range = new DashboardDateRange();

        range.set({start: DateTime.fromISO('2026-05-18'), end: DateTime.fromISO('2026-06-14')});

        expect(range.explicitlyApplied()).toEqual(range.applied());
        expect(range.applied().start).toEqual(DateTime.fromISO('2026-05-18').startOf('day').toMillis());
    });

    it('is the chosen range for a quick option other than the default one', () => {
        const range = new DashboardDateRange();
        const preset = DATE_RANGE_PRESETS.find(p => p.key === '12-weeks')!;

        range.set(lastDays(preset.days, preset.key));

        expect(range.explicitlyApplied()).not.toBeNull();
    });

    it('is null again after the user returns to the default range with its quick option', () => {
        const range = new DashboardDateRange();
        range.set(lastDays(28, '4-weeks'));

        range.set(lastDays(90, '90-days'));

        expect(range.explicitlyApplied()).toBeNull();
    });

    it('is null again after reset', () => {
        const range = new DashboardDateRange();
        range.set(lastDays(28, '4-weeks'));

        range.reset();

        expect(range.explicitlyApplied()).toBeNull();
    });

});
