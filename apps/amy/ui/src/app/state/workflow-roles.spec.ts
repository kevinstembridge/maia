import {DONE_MEANS_DONE_MESSAGE, workflowRolesViolation} from './workflow-roles';


// The board of the fake Jira's LA site: Feature Backlog and Tech Backlog sit between Triage and the started columns
const COLUMNS = ['Triage', 'Feature Backlog', 'Tech Backlog', 'In Progress', 'Ready for Release', 'Cleanup', 'Done'];


describe('workflowRolesViolation', () => {

    it('accepts Triage first, the Backlog columns after it, Started columns, then Done last', () => {
        expect(workflowRolesViolation(COLUMNS, 'Triage', ['Feature Backlog', 'Tech Backlog'], 'Done')).toBeNull();
    });

    it('accepts a single Backlog column, leaving the next column Started', () => {
        expect(workflowRolesViolation(COLUMNS, 'Triage', ['Feature Backlog'], 'Done')).toBeNull();
    });

    it('says nothing until all three roles are chosen', () => {
        expect(workflowRolesViolation(COLUMNS, null, ['Feature Backlog'], 'Done')).toBeNull();
        expect(workflowRolesViolation(COLUMNS, 'Triage', [], 'Done')).toBeNull();
        expect(workflowRolesViolation(COLUMNS, 'Triage', ['Feature Backlog'], null)).toBeNull();
    });

    it('refuses a Triage column that is not first', () => {
        expect(workflowRolesViolation(COLUMNS, 'Feature Backlog', ['Tech Backlog'], 'Done'))
            .toBe('The Triage column must be the first column of the board that has statuses.');
    });

    it('refuses a Backlog column before Triage', () => {
        expect(workflowRolesViolation(COLUMNS, 'Feature Backlog', ['Triage'], 'Done'))
            .toBe('The Backlog columns must come after the Triage column.');
    });

    it('refuses a Backlog column after a Started column', () => {
        expect(workflowRolesViolation(COLUMNS, 'Triage', ['Feature Backlog', 'In Progress'], 'Done'))
            .toBe('The Backlog columns must follow the Triage column with no Started column between them.');
    });

    it('refuses columns after Done: Done means Done', () => {
        expect(workflowRolesViolation(COLUMNS, 'Triage', ['Feature Backlog'], 'Cleanup')).toBe(DONE_MEANS_DONE_MESSAGE);
        expect(DONE_MEANS_DONE_MESSAGE).toBe('Done means Done: work needed after it should be raised as a new work item');
    });

    it('refuses a board with no Started column', () => {
        expect(workflowRolesViolation(['Triage', 'Backlog', 'Done'], 'Triage', ['Backlog'], 'Done'))
            .toBe('The board needs at least one Started column between the Backlog columns and the Done column.');
    });

    it('refuses a column with two roles', () => {
        expect(workflowRolesViolation(COLUMNS, 'Triage', ['Triage', 'Tech Backlog'], 'Done'))
            .toBe("The column 'Triage' cannot be both the Triage column and the Backlog column.");
        expect(workflowRolesViolation(COLUMNS, 'Triage', ['Feature Backlog'], 'Feature Backlog'))
            .toBe("The column 'Feature Backlog' cannot be both the Backlog column and the Done column.");
    });

});
