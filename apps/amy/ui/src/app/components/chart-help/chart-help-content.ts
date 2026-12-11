import {ChartHelpContent} from './chart-help';


export const AGEING_HELP: ChartHelpContent = {
    title: 'Ageing',
    purpose: 'Shows the work in progress and how long each work item has sat in its current column, so you can spot work items that are '
        + 'stuck before they finish. Points that reach the warning or later levels deserve a conversation.',
    calculation: [
        'There is one position for each board column, except the Done column and later ones. Each open work item on the board is a point in its current column.',
        'A work item\'s age is the number of days since it entered its current column, measured up to now.',
        'A point\'s colour is the highest age threshold it has reached in its column. Use the thresholds dialog to change them.',
        'The work item type options hide the types you are not interested in.',
    ],
};


export const CORRECTNESS_HELP: ChartHelpContent = {
    title: 'Correctness',
    purpose: 'Shows how much of the team\'s output is planned work rather than bug fixing: the higher the line, the fewer bugs '
        + 'are being found relative to the work finished. A falling line means quality is slipping.',
    calculation: [
        'Each point is a week or a month, as chosen in the options menu. Weeks run Monday to Sunday in your browser\'s time zone.',
        'Correctness = non-bugs finished ÷ (non-bugs finished + bugs logged), as a percentage.',
        'A non-bug counts in the period in which it most recently entered the Done column or a later one. A work item that was reopened counts once, at its latest finish.',
        'A bug counts in the period in which it was logged, whatever its state now.',
        'Only periods inside the dashboard date range are counted. A period with nothing counted leaves a gap in the line.',
    ],
};


export const THROUGHPUT_HELP: ChartHelpContent = {
    title: 'Throughput',
    purpose: 'Shows how many work items the team finishes per week or month, which is the basis for planning and for the Forecast. '
        + 'Stable columns mean a predictable flow of work.',
    calculation: [
        'Each column is a week (Monday to Sunday, in your browser\'s time zone) or a calendar month, as chosen in the options menu.',
        'A work item counts in the period in which it most recently entered the Done column or a later one. A reopened work item counts nowhere until it is done again.',
        'Each column is stacked by work item type. Only the work item types chosen in the options menu are counted, by default every type but Bug.',
        'Every period the dashboard date range touches is shown, including periods of zero, and only completions inside the range are counted. The period in progress is paler, as its count is still growing.',
    ],
};


export const CYCLE_TIME_HELP: ChartHelpContent = {
    title: 'Cycle Time',
    purpose: 'Shows how long work items take from the start of work to done, so you can say how long a typical work item takes and how long '
        + 'to allow to be reasonably sure. The percentile lines give those answers directly.',
    calculation: [
        'Each point is a work item finished inside the dashboard date range, placed at its finishing date.',
        'Cycle time is the number of days from the work item first entering a Started column or the Done column to it most recently entering the Done column.',
        'Work items that went straight to Done are plotted at 0 days when they never entered a Started column.',
        'The percentile lines (P50, P70, P85, P95) show the cycle time within which that share of the plotted work items were finished. They need enough points to appear.',
        'Only the work item types chosen in the options menu are included.',
    ],
};


export const LEAD_TIME_HELP: ChartHelpContent = {
    title: 'Lead Time',
    purpose: 'Shows how long work items take from being accepted into the backlog to done, which is what a requester waits. '
        + 'It differs from Cycle Time, which starts only when work begins, so the gap between the two is the time work items wait in a Backlog column. '
        + 'The percentile lines say how long to allow to be reasonably sure.',
    calculation: [
        'Each point is a work item finished inside the dashboard date range, placed at its finishing date. Release dates and date markers can be shown on the chart from the options menu, as on the other charts.',
        'Lead time is the number of days from the work item first entering any Backlog column to it most recently entering the Done column.',
        'A work item that never entered a Backlog column starts where its Cycle Time starts: its first entry into a Started column or the Done column.',
        'Work items that went straight to Done without time in a Backlog or Started column are plotted at 0 days.',
        'The percentile lines (P50, P70, P85, P95) show the lead time within which that share of the plotted work items were finished. They need enough points to appear.',
        'Only the work item types chosen in the options menu are included.',
        'If a Backlog column is no longer on the board, this chart shows a message instead until a project admin re-picks the columns in the project settings.',
    ],
};


export const FLOW_EFFICIENCY_HELP: ChartHelpContent = {
    title: 'Flow Efficiency',
    purpose: 'Shows how much of the time work items spend in progress is spent being worked on rather than held up, so you can tell '
        + 'whether a long Cycle Time is slow work or waiting in a queue. A falling line means more waiting.',
    calculation: [
        'Each point is a week, Monday to Sunday in your browser\'s time zone. A work item counts in the week it most recently entered the Done column.',
        'Flow efficiency = active time ÷ (active time + waiting time), in calendar days. The waiting columns are the Started columns a project admin marks in the project settings; every other Started column is active.',
        'Time is summed over every visit to a column between the work item first entering a Started column or the Done column and it most recently entering the Done column, so a reopened or bouncing work item counts all its visits.',
        'Time in the Triage and Backlog columns, even a return to one in that period, counts as neither active nor waiting.',
        'A week\'s value is its total active time over its total active plus waiting time, not the average of each work item\'s percentage. Work items with no active or waiting time are left out, and a week with nothing counted leaves a gap in the line.',
        'The figure at the top is the same calculation over every work item counted in the dashboard date range. Only the work item types chosen in the options menu are included.',
        'Without any waiting columns marked the chart shows a prompt instead, as every work item would read 100%.',
    ],
};


export const FORECAST_HELP: ChartHelpContent = {
    title: 'Forecast',
    purpose: 'Answers "how many work items will be done by a date?" or "when will a number of work items be done?" as a range of outcomes '
        + 'with a confidence level, rather than a single date or number.',
    calculation: [
        'The forecast is a Monte Carlo simulation. It repeatedly picks a past week at random from the sample window, as many times as there are weeks to forecast, and adds up the work items finished.',
        'The sample window is the whole weeks the forecast learns from: the last 12 complete weeks by default, or the date range you choose on this card, independent of the dashboard. The current week is never part of it.',
        'The forecast starts the Monday after today. The current week is not forecast.',
        'The 50, 70, 85 and 95 percent levels are the results that were met or beaten in that share of the trials. A higher level is a safer, more cautious answer.',
        'Only the work item types chosen in the options menu are counted, by default every type but Bug. A forecast needs enough history in the window, and says so when it does not.',
    ],
};
