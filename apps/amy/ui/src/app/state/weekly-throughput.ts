import {DateTime} from 'luxon';
import {ChartData} from '@app/services/amy-project-api';
import {WeekTicket} from '../components/week-tickets-dialog/week-tickets-dialog';


/** The period the Throughput chart groups completions by. */
export type ThroughputGrouping = 'week' | 'month';


/** The issues completed in one Monday-to-Sunday week, or, when grouped by month, in one calendar month. */
export interface ThroughputWeekCount {
    /** The period's first day (a week's Monday, or a month's first), as a yyyy-MM-dd date in the browser's time zone. */
    monday: string;
    /** The number of issues counted. */
    count: number;
    /** The same issues counted by issue type; only the types with at least one issue in the week are present. */
    byType: Record<string, number>;
    /** The issues counted, for the week's dialog. */
    tickets: WeekTicket[];
}


/** A bug is an issue whose Jira type is named "Bug", in any letter case. */
export function isBug(issueType: string): boolean {
    return issueType.toLowerCase() === 'bug';
}


/** The issue types the Throughput and Forecast cards count by default: every type but Bug (all of them when there is no Bug). */
export function defaultIssueTypes(data: ChartData): string[] {
    return [...new Set(data.issues.map(i => i.issueType))].sort().filter(t => !isBug(t));
}


/**
 * The Throughput of each Monday-to-Sunday week (browser time zone) that the range [start, end] (epoch millis) touches,
 * oldest first, zero weeks included. An issue of one of the [issueTypes] counts in the week of its most recent entry into
 * the Done column or a later one, provided that falls inside the range; an issue with no such entry counts nowhere.
 * Never reads the current time.
 * With [grouping] 'month' the periods are calendar months instead, each keyed by its first day.
 */
export function weeklyThroughput(
    data: ChartData, range: {start: number, end: number}, issueTypes: readonly string[], grouping: ThroughputGrouping = 'week'
): ThroughputWeekCount[] {

    const completed = new Map<string, WeekTicket[]>();
    const typeCounts = new Map<string, Record<string, number>>();

    for (const issue of data.issues) {
        if (issue.enteredDoneOrLaterAt === null || !issueTypes.includes(issue.issueType)) {
            continue;
        }
        const at = DateTime.fromISO(issue.enteredDoneOrLaterAt);
        if (at.toMillis() < range.start || at.toMillis() > range.end) {
            continue;
        }
        const key = at.startOf(grouping).toISODate()!;
        const ticket: WeekTicket = {
            key: issue.key, summary: issue.summary, url: issue.url, countedAt: issue.enteredDoneOrLaterAt,
            countedLabel: at.toLocaleString(DateTime.DATE_MED),
        };
        completed.set(key, [...(completed.get(key) ?? []), ticket]);
        const counts = typeCounts.get(key) ?? {};
        counts[issue.issueType] = (counts[issue.issueType] ?? 0) + 1;
        typeCounts.set(key, counts);
    }

    const weeks: ThroughputWeekCount[] = [];
    const last = DateTime.fromMillis(range.end).startOf(grouping);
    for (let monday = DateTime.fromMillis(range.start).startOf(grouping); monday <= last; monday = monday.plus({[`${grouping}s`]: 1}).startOf(grouping)) {
        const key = monday.toISODate()!;
        weeks.push({monday: key, count: completed.get(key)?.length ?? 0, byType: typeCounts.get(key) ?? {}, tickets: completed.get(key) ?? []});
    }
    return weeks;

}
