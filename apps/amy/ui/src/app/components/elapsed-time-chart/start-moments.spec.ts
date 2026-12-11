import {ChartIssue} from '@app/services/amy-project-api';
import {cycleTimeStart} from './start-moments';


function issue(enteredStartedOrDoneAt: string | null): ChartIssue {
    return {
        key: 'A-1', summary: 'S', issueType: 'Story', url: 'https://jira/A-1', column: null, onBoard: true,
        enteredCurrentColumnAt: null, enteredStartedOrDoneAt, enteredDoneAt: '2024-02-01T00:00:00Z',
        createdAt: '2024-01-01T00:00:00Z',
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
