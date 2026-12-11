import {ChartIssue} from '@app/services/amy-project-api';


/**
 * Which moment of an issue's history starts the clock on an elapsed-time chart: an ISO timestamp, or null when the
 * issue is not plotted on that chart. The chart measures from here to the issue's most recent entry into Done.
 */
export type StartMoment = (issue: ChartIssue) => string | null;


/** Cycle time starts when work begins: the first entry into the Start column or later. Issues that never spent time in progress are not plotted. */
export const cycleTimeStart: StartMoment = issue => issue.everInProgress ? issue.enteredStartOrLaterAt : null;
