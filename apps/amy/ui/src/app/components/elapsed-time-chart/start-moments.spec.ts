import {ChartIssue} from '@app/services/amy-project-api';
import {cycleTimeStart} from './start-moments';


function issue(enteredStartOrLaterAt: string | null, everInProgress: boolean): ChartIssue {
    return {
        key: 'A-1', summary: 'S', issueType: 'Story', url: 'https://jira/A-1', column: null, onBoard: true,
        enteredCurrentColumnAt: null, enteredStartOrLaterAt, enteredDoneOrLaterAt: '2024-02-01T00:00:00Z',
        everInProgress, createdAt: '2024-01-01T00:00:00Z',
    };
}


describe('cycleTimeStart', () => {

    it('is when the issue first entered the Start column or later', () => {
        expect(cycleTimeStart(issue('2024-01-10T00:00:00Z', true))).toBe('2024-01-10T00:00:00Z');
    });

    it('is absent for an issue that went straight to done, so it is not plotted', () => {
        expect(cycleTimeStart(issue('2024-01-10T00:00:00Z', false))).toBeNull();
    });

    it('is absent for an issue that never started', () => {
        expect(cycleTimeStart(issue(null, true))).toBeNull();
    });

});
