import {ChartIssue} from '@app/services/amy-project-api';


/**
 * Which moment of an issue's history starts the clock on an elapsed-time chart: an ISO timestamp, or null when the
 * issue is not plotted on that chart. The chart measures from here to the issue's most recent entry into Done.
 */
export type StartMoment = (issue: ChartIssue) => string | null;


/** Cycle time starts when work begins: the first entry into any Started column or the Done column. */
export const cycleTimeStart: StartMoment = issue => issue.enteredStartedOrDoneAt;


/**
 * Lead time starts when the issue is first accepted into a Backlog column; one that never entered a Backlog column
 * starts where its Cycle time starts. The field is absent in chart data cached before version 5.
 */
export const leadTimeStart: StartMoment = issue => issue.enteredBacklogAt ?? issue.enteredStartedOrDoneAt;
