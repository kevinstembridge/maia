Type: prototype
Status: resolved
Blocked by: 04

# What the ageing chart and cycle time scatterplot look like

## Question

What should the two charts look like and how should they behave? Build a cheap throwaway prototype with `ag-charts-community` using real data from the `LA` project: the ageing chart (columns from the board, one dot per issue by current column, age on the vertical axis) and the cycle time scatterplot (completion date against cycle time). Settle percentile lines, tooltips, linking each dot to its Jira issue, date-range and issue-type filters, how to show the excluded-issue count, and how the user picks the Amy project and chart.

## Answer

Prototype: `.scratch/amy/prototype/PROTOTYPE-amy-charts.html` with `la-data.js` (real `LA` data, three variants per chart, built with `ag-charts-community`). The files are uncommitted, contain real issue titles, and must not go to main.

- **Ageing chart:** variant A, a scatter with one x position per board column and age in days on the y axis. No percentile lines. Rejected: ranked oldest-first bars (B) and board lanes with an age rail (C).
- **Cycle time chart:** variant A, a scatter of completion date (x) against cycle time in days (y), with percentile lines P50, P70, P85 and P95, drawn only when there are five or more completed issues. Rejected: histogram (B) and strip plot by issue type (C).
- **Points:** the tooltip shows the issue key, its summary, and the days in the current column (ageing) or the days and completion date (cycle time). Clicking a point opens the issue in Jira in a new tab.
- **Filters:** a completion-date range on the cycle time chart (default last 90 days) and an issue-type multi-select on both charts (default all). Filtering happens in the browser from the SignalStore, never calls Jira, and resets when the user switches Amy project. The ageing chart has no date filter.
- **Excluded counts:** the "status not on the board" and "never in progress" counts stay visible beside the charts and ignore the filters.
- **Start and Done columns:** project settings, not chart controls.
- **Not prototyped:** how users pick an Amy project and a chart, which goes to the project setup and navigation ticket. Ageing is the ageing-chart prototype only; the cycle time chart's percentile lines could not be judged on real `LA` data (2 completed issues), so the verdict used 140 synthetic issues.
