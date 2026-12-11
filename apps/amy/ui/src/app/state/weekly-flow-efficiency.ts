import {DateTime} from 'luxon';
import {ChartData, ChartIssue} from '@app/services/amy-project-api';


const DAY_MS = 86_400_000;


/** The Weekly flow efficiency of one Monday-to-Sunday week that has at least one counted issue. */
export interface FlowEfficiencyWeekValue {
    /** The week's Monday, as a yyyy-MM-dd date in the browser's time zone. */
    monday: string;
    /** [monday] at local midnight as epoch milliseconds. */
    mondayMs: number;
    /** Calendar days the week's counted issues spent in active columns, to at most two decimals. */
    activeDays: number;
    /** Calendar days the week's counted issues spent in waiting columns, to at most two decimals. */
    waitingDays: number;
    /** The number of issues counted. */
    issues: number;
    /** Active over active plus waiting time, 0 to 100, unrounded. */
    percentExact: number;
    /** [percentExact] rounded to a whole percent. */
    percent: number;
}


/** What the Flow efficiency card shows for a date range: the weeks with a value, oldest first, and the whole-range figure. */
export interface FlowEfficiency {
    weeks: FlowEfficiencyWeekValue[];
    /** Total active over total active plus waiting time across every counted issue, or null when none is counted. */
    summaryPercent: number | null;
}


/** Days to at most two decimals. */
function roundDays(days: number): number {
    return Math.round(days * 100) / 100;
}


/** The waiting columns the project marked that are still on the board; a mark on a column Jira has removed has no effect. */
export function effectiveWaitingColumns(data: ChartData): string[] {
    const onBoard = new Set(data.columns.map(c => c.name));
    return data.waitingColumns.filter(name => onBoard.has(name));
}


/**
 * An issue's active and waiting days: its time in every visit to an active or a waiting column between its Cycle time
 * start (first entry into a Started column or the Done column) and its most recent entry into the Done column. Visits to
 * the Triage, Backlog and Done columns count for neither. Null for an issue that is not in the Done column.
 */
function activeAndWaitingDays(issue: ChartIssue, data: ChartData, waitingColumns: ReadonlySet<string>): {active: number, waiting: number} | null {

    if (issue.enteredDoneAt === null) {
        return null;
    }
    const end = DateTime.fromISO(issue.enteredDoneAt).toMillis();
    const notStarted = new Set([data.triageColumn, ...data.backlogColumns, ...data.missingBacklogColumns]);
    const known = new Set(data.columns.map(c => c.name));
    let active = 0;
    let waiting = 0;
    for (const visit of issue.columnVisits) {
        const from = DateTime.fromISO(visit.enteredAt).toMillis();
        const to = Math.min(visit.leftAt === null ? end : DateTime.fromISO(visit.leftAt).toMillis(), end);
        if (!known.has(visit.column) || notStarted.has(visit.column) || visit.column === data.doneColumn || to <= from) {
            continue;
        }
        if (waitingColumns.has(visit.column)) {
            waiting += to - from;
        } else {
            active += to - from;
        }
    }
    return {active: active / DAY_MS, waiting: waiting / DAY_MS};

}


/**
 * The Weekly flow efficiency of the [issueTypes] issues whose most recent entry into the Done column falls in [range]
 * (epoch millis), by Monday-to-Sunday week in the browser's time zone: the sum of their active days over the sum of their
 * active plus waiting days. An issue with no active or waiting time is left out, and a week with no counted issue is absent
 * from the result, so the line has a gap there. Never reads the current time.
 */
export function weeklyFlowEfficiency(data: ChartData, range: {start: number, end: number}, issueTypes: readonly string[]): FlowEfficiency {

    const waitingColumns = new Set(effectiveWaitingColumns(data));
    const byWeek = new Map<string, {monday: DateTime, active: number, waiting: number, issues: number}>();
    let totalActive = 0;
    let totalWaiting = 0;

    for (const issue of data.issues) {
        if (issue.enteredDoneAt === null || !issueTypes.includes(issue.issueType)) {
            continue;
        }
        const doneAt = DateTime.fromISO(issue.enteredDoneAt);
        if (doneAt.toMillis() < range.start || doneAt.toMillis() > range.end) {
            continue;
        }
        const days = activeAndWaitingDays(issue, data, waitingColumns);
        if (days === null || days.active + days.waiting === 0) {
            continue;
        }
        const monday = doneAt.startOf('week');
        const key = monday.toISODate()!;
        const week = byWeek.get(key) ?? {monday, active: 0, waiting: 0, issues: 0};
        week.active += days.active;
        week.waiting += days.waiting;
        week.issues += 1;
        byWeek.set(key, week);
        totalActive += days.active;
        totalWaiting += days.waiting;
    }

    const weeks = [...byWeek.values()]
        .sort((a, b) => a.monday.toMillis() - b.monday.toMillis())
        .map(week => {
            const percentExact = week.active / (week.active + week.waiting) * 100;
            return {
                monday: week.monday.toISODate()!, mondayMs: week.monday.toMillis(),
                activeDays: roundDays(week.active), waitingDays: roundDays(week.waiting), issues: week.issues,
                percentExact, percent: Math.round(percentExact),
            };
        });

    return {weeks, summaryPercent: totalActive + totalWaiting === 0 ? null : Math.round(totalActive / (totalActive + totalWaiting) * 100)};

}
