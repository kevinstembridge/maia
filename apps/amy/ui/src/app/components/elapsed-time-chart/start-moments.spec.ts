import {ChartIssue} from '@app/services/amy-project-api';
import {cycleTimeStart, leadTimeStart} from './start-moments';


function issue(enteredStartedOrDoneAt: string | null, enteredBacklogAt?: string | null): ChartIssue {
    return {
        key: 'A-1', summary: 'S', issueType: 'Story', url: 'https://jira/A-1', column: null, onBoard: true,
        enteredCurrentColumnAt: null, enteredBacklogAt, enteredStartedOrDoneAt, enteredDoneAt: '2024-02-01T00:00:00Z',
        createdAt: '2024-01-01T00:00:00Z', columnVisits: [],
    };
}


describe('cycleTimeStart', () => {

    it('is when the issue first entered a Started column or the Done column', () => {
        expect(cycleTimeStart(issue('2024-01-10T00:00:00Z'))).toBe('2024-01-10T00:00:00Z');
    });

    it('is absent for an issue that never started, so it is not plotted', () => {
        expect(cycleTimeStart(issue(null))).toBeNull();
    });

});


describe('leadTimeStart', () => {

    it('is when the issue first entered a Backlog column', () => {
        expect(leadTimeStart(issue('2024-01-10T00:00:00Z', '2024-01-05T00:00:00Z'))).toBe('2024-01-05T00:00:00Z');
    });

    it('falls back to where Cycle time starts for an issue that never entered a Backlog column', () => {
        expect(leadTimeStart(issue('2024-01-10T00:00:00Z', null))).toBe('2024-01-10T00:00:00Z');
    });

    it('falls back too when the field is absent from older cached data', () => {
        expect(leadTimeStart(issue('2024-01-10T00:00:00Z'))).toBe('2024-01-10T00:00:00Z');
    });

    it('is null for an issue that never started or finished, so it is not plotted', () => {
        expect(leadTimeStart(issue(null, null))).toBeNull();
    });

});
