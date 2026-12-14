Status: ready-for-agent

# Flow Efficiency chart in Amy

## Problem Statement

Amy's dashboard shows how long work takes (Cycle time, Lead time), how much finishes (Throughput) and how right it is (Correctness), but not how much of that elapsed time is spent being worked on rather than held up. A team whose Cycle time is long cannot tell whether work is slow or just waiting in "Blocked" or "Ready for QA". Without that they cannot decide whether to speed up the work or remove the queues.

## Solution

A new **Flow efficiency** card on the project dashboard: a weekly line of **Weekly flow efficiency** (0 to 100%), with a summary figure for the whole date range. The project admin marks which Started columns are **waiting columns** in the project settings; every other Started column is an **active column**. Flow efficiency is active time divided by active plus waiting time, in calendar days, summed over every column visit inside an issue's Cycle time window. Triage and Backlog time is excluded. Marks apply retroactively.

## User Stories

1. As a project admin, I want to mark Started columns as waiting columns, so that Amy knows where work is held up rather than worked on.
2. As a project admin, I want the waiting-column choice limited to Started columns, so that I cannot mark Triage, Backlog or Done columns by mistake.
3. As a project admin, I want marking waiting columns to be optional, so that a project with no queues in its flow needs no setup.
4. As a project admin, I want a column I later re-mark as Triage, Backlog or Done to lose its waiting mark automatically, so that my change is not blocked by a stale mark.
5. As a project admin, I want a waiting mark on a column Jira has removed from the board to be harmless, so that board edits do not break the dashboard.
6. As a project admin, I want changed marks to apply to the whole history, so that the chart always reflects how I currently classify columns.
7. As a project member, I want a Flow efficiency card on the dashboard, so that I can see how much of our Cycle time is active work.
8. As a project member, I want a weekly line from 0 to 100%, so that I can see whether flow is improving or worsening.
9. As a project member, I want each week placed by when its issues most recently entered the Done column, so that the chart agrees with Throughput.
10. As a project member, I want weeks to run Monday to Sunday in my time zone, so that they match the other cards.
11. As a project member, I want a week's value to be total active time over total active plus waiting time for that week's issues, so that long issues are not drowned out by short ones.
12. As a project member, I want weeks with no counted issues to leave a gap in the line, so that a quiet week is not mistaken for 0% efficiency.
13. As a project member, I want issues with no active or waiting time left out, so that undefined ratios do not distort the line.
14. As a project member, I want the chart to follow the dashboard's date range, so that it shows the period I am looking at.
15. As a project member, I want the chart to follow the issue-type filter, so that I can compare, for example, stories against bugs.
16. As a project member, I want a tooltip on each week showing the percentage, the active days, the waiting days and the number of issues, so that I can see what produced the figure.
17. As a project member, I want one summary figure for the whole date range, so that I get a headline number.
18. As a project member, I want releases marked on the chart as on the other cards, so that I can relate flow to deliveries.
19. As a project member, I want a reopened or bouncing issue to count all its column visits, so that rework shows up as time spent.
20. As a project member, I want a return to a Backlog or Triage column inside an issue's Cycle time window to count as neither active nor waiting, so that queues before work starts do not count as waiting.
21. As a project member, I want an issue that skipped straight to Done to be left out, so that it does not appear as 100% or 0%.
22. As a project member, I want a prompt to mark waiting columns, shown instead of a chart when none are marked, so that I am not shown a meaningless flat 100% line.
23. As a project member, I want the prompt to point me to the project settings, so that I know how to fix it.
24. As a project member, I want the card in a consistent place in the dashboard order, so that I can find it.
25. As a project member, I want the same loading and error behaviour as the other cards, so that a Jira failure reads the same everywhere.
26. As a user without access to a project, I want the project and its chart data to be reported as not found, so that its existence is not leaked.
27. As a developer, I want `ChartData` to gain the new fields without removing or changing existing ones, so that older readers keep working.

## Implementation Decisions

- **Domain language** is in `GLOSSARY.md`: Flow efficiency, Waiting column (and active column), Weekly flow efficiency. Use these terms in code, UI and tests.
- **Definition**: Flow efficiency = active time ÷ (active + waiting time), calendar days. The window is the issue's Cycle time window: from its first entry into a Started column or the Done column to its most recent entry into the Done column. Time is summed over every visit to a column in that window. Time in Triage or Backlog columns inside the window is in neither the numerator nor the denominator. Lead time is never the denominator.
- **Weekly flow efficiency** is the ratio of sums over the issues whose most recent Done entry falls in that week, not the mean of per-issue ratios. Weeks are Monday to Sunday in the viewer's time zone. An issue with zero active plus waiting time is excluded. A week with no counted issues has no value (a gap).
- **Project configuration**: add an optional set of waiting columns to the Amy project, chosen only from Started columns. Re-marking a column as Triage, Backlog or Done silently clears its waiting mark. A mark on a column no longer on the board stays stored and has no effect. Marks are not versioned; changes apply retroactively.
- **Project settings screen**: a multi-select of Started columns beside the existing Triage, Backlog and Done selections. Project create and update APIs accept and return the marks.
- **Sequencing**: the Lead Time work (`.scratch/amy-lead-time/`) is in flight and edits the same areas. It replaces the Start column with the Triage, Backlog and Done column roles and also bumps the `ChartData` version. This work starts only after Lead Time tickets 03-05 are merged, and builds on the new roles.
- **Chart data (additive, one version above whatever Lead Time leaves)**: each chart issue carries its column visits as (column, entered, left) intervals, derived from the status history the server already pulls. A visit still open has no left time. `ChartData` also carries the waiting-column marks. The version constant moves up by one from the value Lead Time ticket 05 leaves, and existing fields are unchanged. Raw status transitions must still not appear in the response.
- **Computation**: in the browser, like the other charts. No new endpoint. The browser classifies each visit as active, waiting or neither using the marks and the project's Triage, Backlog and Done columns.
- **Card**: a new dashboard card with a weekly line (axis 0 to 100%), release markers as on the other cards, a per-week tooltip (percentage, active days, waiting days, issues counted), and a whole-range summary figure computed as total active over total active plus waiting across all counted issues. When no waiting columns are marked, the card shows a prompt to mark them in the project settings and no chart. It follows the dashboard's date range and issue-type filter and sits in the dashboard's card order.
- **Authorisation and errors** are unchanged from the existing chart-data endpoint.

## Testing Decisions

- A good test asserts external behaviour only: what the endpoint returns and what the rendered dashboard shows, never internal classification code.
- **Seam 1, `ChartDataBlackBoxTest`** (endpoint, against the fake Jira edge-case board): the v5 shape carries column visits and the waiting marks; the reopened, finished-and-reopened and straight-to-Done issues produce the expected visits; raw transitions stay out of the response; the project API stores waiting marks only for Started columns, and clears a mark when its column is re-marked as Triage, Backlog or Done.
- **Seam 2, `DashboardPlaywrightTest`** (top seam, rendered card; the test class was deleted in commit 15d001ec2, so this seam has no tests today): known fixtures give known weekly values, the summary figure and tooltip contents; a bouncing issue counts every visit; a Backlog return inside the window is excluded; an issue with no active or waiting time is left out; a week with no issues leaves a gap; the date-range and issue-type filters change the line; the "no waiting columns" prompt shows when none are marked; the card appears in the expected order; marking a waiting column on the settings screen changes the chart.
- No separate unit tests for the browser calculation: Playwright with known fixtures covers it, keeping the seams to two.
- **Prior art**: `ChartDataBlackBoxTest` and `DashboardPlaywrightTest` (since deleted, commit 15d001ec2), with page objects in the project pages test helper and fixtures in the fake Jira module. The fake edge-case board needs a waiting column (for example splitting Review) and transitions with known dates so the expected days are exact.

## Out of Scope

- A per-issue flow efficiency view or blotter column.
- Business-day arithmetic; all time is calendar days.
- Recording a history of waiting-mark changes.
- Using Lead time, or including Triage and Backlog time, in any form of the metric.
- Waiting classification of Triage, Backlog or Done columns.
- Automatically inferring waiting columns from Jira statuses, flags or blocked links.

## Further Notes

- The working tree has uncommitted changes to the chart data, Jira models, chart cards and the project specification (including the move to Triage, Backlog and Done columns). Build on that work and check for overlap before starting.
- No ADR: the decisions are cheap to reverse.
