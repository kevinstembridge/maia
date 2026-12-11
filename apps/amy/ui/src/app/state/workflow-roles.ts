export const DONE_MEANS_DONE_MESSAGE = 'Done means Done: work needed after it should be raised as a new work item';


/**
 * The rule that decides whether the Triage, Backlog and Done columns a person marked are valid for a board (ADR-0015).
 * The backend holds the same rule with the same messages and is the authority; this only lets the form say so before
 * anything is sent. [columns] are the board's column names in order, those with no statuses left out.
 *
 * Returns the first violation, or null when the roles are valid or not all chosen yet.
 */
export function workflowRolesViolation(
    columns: readonly string[], triage: string | null, backlog: readonly string[], done: string | null
): string | null {

    if (triage === null || backlog.length === 0 || done === null) {
        return null;
    }

    const named: [string, string[]][] = [['Triage', [triage]], ['Backlog', [...backlog]], ['Done', [done]]];

    const taken = new Map<string, string>();
    for (const [role, names] of named) {
        for (const name of names) {
            if (!columns.includes(name)) {
                return `The ${role} column '${name}' is not a column of the board.`;
            }
            const other = taken.get(name);
            if (other !== undefined) {
                return other === role
                    ? `The ${role} column '${name}' is chosen twice.`
                    : `The column '${name}' cannot be both the ${other} column and the ${role} column.`;
            }
            taken.set(name, role);
        }
    }

    const triageIndex = columns.indexOf(triage);
    const backlogIndexes = backlog.map(name => columns.indexOf(name)).sort((a, b) => a - b);
    const doneIndex = columns.indexOf(done);

    if (backlogIndexes.some(index => index < triageIndex)) {
        return 'The Backlog columns must come after the Triage column.';
    }
    if (triageIndex !== 0) {
        return 'The Triage column must be the first column of the board that has statuses.';
    }
    if (backlogIndexes.some((index, position) => index !== position + 1)) {
        return 'The Backlog columns must follow the Triage column with no Started column between them.';
    }
    if (doneIndex !== columns.length - 1) {
        return DONE_MEANS_DONE_MESSAGE;
    }
    if (1 + backlogIndexes.length >= doneIndex) {
        return 'The board needs at least one Started column between the Backlog columns and the Done column.';
    }

    return null;

}
