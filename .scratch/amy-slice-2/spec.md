# Slice 2: cycle time chart, percentile lines, per-card filters and excluded counts

**Status:** ready-for-agent

Source of truth: `.scratch/amy/spec.md` (sections 7.3, 7.4, 7.5 and 8) and ADRs 0009, 0010 and 0012. This is slice 2 of section 11.1 of that spec. It builds on slice 1 (`.scratch/amy-slice-1/spec.md`), which is merged: the project dashboard, the per-project store and the ageing chart already exist.

## Problem Statement

A team lead can now see how long unfinished work has sat in its current column, but not how long finished work took. They cannot answer "how long does an item usually take from starting to done?" or "how long should I tell a stakeholder a new item will take?". They also cannot narrow a chart to the kind of work or the period they care about, and they cannot tell how many finished issues are missing from a chart because they skipped the in-progress stage.

## Solution

The project dashboard gets a second card beside the ageing card: a cycle time scatterplot. Each finished issue is a point whose horizontal position is the date it entered the Done column (or a later one) and whose height is its cycle time in days. Percentile lines (P50, P70, P85 and P95) show how long work usually takes, and appear only when there are enough points to mean something. The card has its own issue-type filter and a completion-date range (the last 90 days by default). The count of issues left off because they never spent time in progress stays visible and does not change with the filters. Everything on the card is worked out in the browser from data the dashboard already holds, so filtering never calls Jira.

## User Stories

1. As a team lead, I want a cycle time chart on the project dashboard, so that I can see how long finished work took.
2. As a team lead, I want each finished issue shown as one point, so that I can see the spread and not only an average.
3. As a team lead, I want a point's horizontal position to be the date the issue was finished, so that I can see whether cycle time is changing over time.
4. As a team lead, I want a point's height to be the issue's cycle time in calendar days to one decimal, so that I can read it against the same unit as the ageing chart.
5. As a team lead, I want cycle time measured from the issue's first entry into the Start column or a later one, so that waiting before work began does not count.
6. As a team lead, I want cycle time to end at the issue's most recent entry into the Done column or a later one, so that an issue that was reopened and finished again is measured to its final finish.
7. As a team lead, I want finishing dates shown in my own browser's time zone, so that the dates match my calendar.
8. As a team lead, I want a tooltip on a point showing the issue key, its summary, its cycle time in days and the date it was finished, so that I can identify it.
9. As a team lead, I want to click a point to open the issue in Jira in a new tab, so that I can act on an outlier.
10. As a team lead, I want issues that are still open left off the chart, so that only finished work is measured.
11. As a team lead, I want an issue that was finished and then reopened to leave the chart until it is finished again, so that the chart never shows work that is back in progress.
12. As a team lead, I want an issue that skipped the in-progress stage, going straight from not started to done, left off the chart, so that a zero-length cycle time does not distort the percentiles.
13. As a team lead, I want a count of those left-off issues ("never in progress") shown on the card, so that nothing is dropped silently.
14. As a team lead, I want that count to stay the same whatever filters I set, so that it always tells me about the whole project.
15. As a team lead, I want an issue finished more than once, with a trip back before the Start column in between, counted as never in progress, so that cycle time is only measured for work that really passed through the in-progress stage.
16. As a team lead, I want finished issues that the bound board's filter hides to still appear in the cycle time chart, so that cycle time covers the whole Amy project and not just what the board shows.
17. As a team lead, I want percentile lines for P50, P70, P85 and P95 drawn across the chart, so that I can tell how long most work takes.
18. As a team lead, I want each line labelled with its percentile and its value in days, so that I can read it without guessing.
19. As a team lead, I want a percentile line to be an actual observed cycle time (the nearest-rank percentile), so that "85% of issues finished within N days" is true of real issues.
20. As a team lead, I want percentile lines drawn only when five or more issues are plotted, so that I am not shown percentiles that mean nothing.
21. As a team lead, I want a short note on the card when there are too few points for percentile lines, so that I know why they are missing.
22. As a team lead, I want the percentile lines to follow the filters, so that I can see how long work of one type, or in one period, usually takes.
23. As a team lead, I want an issue-type multi-select on the cycle time card, defaulting to all types, so that I can look at bugs or stories on their own.
24. As a team lead, I want only the issue types that appear among the finished issues offered, so that I am not offered choices that would show nothing.
25. As a team lead, I want a completion-date range on the cycle time card, so that I can look at a recent period.
26. As a team lead, I want the range to default to the last 90 days, so that the chart shows recent performance without my having to set it.
27. As a team lead, I want to pick the start and end of the range with a date range picker, so that I can enter exact dates easily.
28. As a team lead, I want both ends of the range to include their whole day in my time zone, so that an issue finished late on the last day is not lost.
29. As a team lead, I want a half-entered range, with only one end chosen, to leave the chart as it was, so that I do not see a blank chart while I am still choosing.
30. As a team lead, I want to clear the range back to the default, so that I can undo my change quickly.
31. As a team lead, I want filtering to change the chart straight away without waiting for Jira, so that exploring is fast.
32. As a team lead, I want the cycle time card's filters to be separate from the ageing card's, so that setting one does not surprise me on the other.
33. As a team lead, I want both cards' filters to reset when I switch to another Amy project, so that I never read a chart under a filter I forgot I had set.
34. As a team lead, I want my filters to survive a refresh, so that I can see how the numbers moved.
35. As a team lead, I want the Refresh button to update both charts in one step, so that they always show the same fetch.
36. As a team lead, I want a clear empty state when no finished issues fall in the range, so that an empty chart is not mistaken for a fault.
37. As a team lead, I want the cycle time card to appear beside the ageing card on a large viewport and below it on a smaller one, so that I can compare them or read them one at a time.
38. As a team lead, I want the ageing card to keep working exactly as before, so that the new card costs me nothing I already had.
39. As a screen reader user, I want the cycle time points available as a table, so that I can read the data without the chart.
40. As a project member, I want the dashboard to take no longer to load, so that a second chart does not slow my first view.
41. As a developer, I want the dashboard to build its cards from a single list, so that adding a chart means writing one component and adding one entry.
42. As a developer, I want the chart data to say for each issue whether it ever spent time in progress, so that the browser never has to see raw status history to decide cycle time membership.
43. As a developer, I want the chart data to carry the count of issues that never went through the in-progress stage, so that the count is right even when the browser's filters hide most issues.
44. As a developer, I want the chart data's version to change when its fields grow, so that a reader can tell which fields it can rely on.
45. As a developer, I want the whole path covered by tests that run against the fake Jira, with no live Jira or token, so that CI stays stable.

## Implementation Decisions

- **Definitions** (from the amy spec and ADR-0010, restated so this spec stands alone). Cycle time is the elapsed calendar days, to one decimal, from an issue's first entry into the Start column or a later one to its most recent entry into the Done column or a later one. Workflow stages follow column order, and the board configuration maps every status to a column, so issues the board filter hides still get a stage.
- **Cycle time membership.** An issue is plotted when it is in scope, its current column is the Done column or a later one, and it spent time in a column from the Start column up to but not including the Done column at some point in its history. The board filter does not limit it: the chart covers the whole Amy project, as ADR-0010 says.
- **"Never in progress".** An issue whose current column is the Done column or later, but which never spent time in a column from Start up to but not including Done, is left off the chart and counted. This includes an issue that went straight to done, and one that was finished, sent back before the Start column and finished again, since it never passed through in-progress.
- **Chart data additions (the backend).** The per-issue record gains a flag saying whether the issue ever spent time in progress, worked out exactly from the issue's column timeline. The response gains the count of issues that are done now but never went through in-progress. Both are added to the existing chart-data response, which only grows by adding fields, so its version number goes from 1 to 2. The browser still never receives raw transitions. No new endpoint, no new Jira call, and no change to how the response is fetched or shared.
- **The browser derives everything else.** Cycle time is the difference between two timestamps the response already carries (first entry into Start-or-later, and latest entry into Done-or-later). Membership, the date range, the type filter, the percentiles and the "too few points" note are all computed in the browser from the store's data. Changing a filter never calls the backend.
- **Chart.** A scatter drawn with `ag-charts-community` (ADR-0012): the horizontal axis is a time axis showing the finishing date in the viewer's browser time zone, and the vertical axis is cycle time in days. The tooltip shows the issue key, summary, days and finishing date. A click opens the issue in Jira in a new tab. The chart's modules are already registered by the ageing card.
- **Percentile lines.** P50, P70, P85 and P95 drawn as horizontal reference lines across the chart (the cross-lines ADR-0012 anticipated), each labelled with its percentile and days. Computed over the points currently plotted, that is after the type filter and the date range, by the nearest-rank method: with the plotted cycle times sorted ascending, the P-th percentile is the value at rank ceil(P / 100 x N). Drawn only when five or more points are plotted; otherwise a short note explains their absence.
- **Filters.** The card has an issue-type multi-select (default all; only types present among completed issues are offered) and a completion-date range (default the last 90 days ending today). Both live in the card, work from the store's data, and reset when the dashboard is shown for another Amy project. They are kept across a refresh. The range is a Material date range picker (the Luxon date adapter is already a dependency). Both ends include their whole day in the browser's time zone. An incomplete range (one end picked) leaves the chart unchanged. Clearing the range restores the default.
- **Excluded counts.** The "never in progress" count lives on the cycle time card and, like the ageing card's "not on the board" count, ignores both filters.
- **Dashboard structure.** The dashboard builds its cards from one list of card definitions, so a chart is one component plus one entry (amy spec section 7.5). The ageing card moves onto the list without any change in behaviour. On a large viewport the ageing and cycle time cards sit side by side at half width each, using the existing large-viewport breakpoint; below it they stack with the ageing card first.
- **Refresh and store.** Unchanged: one store per Amy project, fetched on first visit, a refresh a full pull that swaps in one step. Both cards read the same data, so they always agree. The "as of" time and the banner and retry behaviour apply to both.
- **Accessibility.** As with the ageing card, the points are also rendered as a visually hidden table, which screen readers read and tests use.
- **Authorisation.** No change. The chart data endpoint stays admin-only until the access slice.
- **Schema, modules.** No database change. Backend changes are confined to the chart data derivation; the rest is the Angular app. No new dependency.

## Testing Decisions

- **What a good test is.** It drives external behaviour only: it calls the chart-data endpoint, or signs in and reads what the dashboard shows. It does not assert on internal classes, private helpers or call counts. Percentile and date-range logic are tested through the dashboard, not as separate unit tests.
- **Seams (confirmed with the user, no new seam).** (1) A Playwright journey on the full app against the fake Jira; (2) HTTP black-box tests of the chart-data endpoint with MockMvcTester; (3) the fake Jira at the HTTP boundary. Stage and membership logic is tested through the endpoint using edge-case fixtures, as in slice 1.
- **Black-box tests (the endpoint).** Against the edge-case board: the new flag and the new count are right for a reopened issue that is open again (not plotted), an issue that skipped in progress, a plainly finished issue, an issue finished, reopened and finished again (cycle time to its latest finish), an issue finished, sent back before the Start column and finished again (never in progress), and a finished issue that the board filter hides (still counts). The response's version is 2 and still carries no raw transitions. The edge-case fixtures gain the two issues that do not yet exist (finished, reopened and finished again; finished, sent back before Start and finished again), through the existing fixture generator.
- **Playwright tests (the dashboard).**
  - The cycle time card shows the right points (keys, cycle time days, finishing dates) and the "never in progress" count on the edge board; the tooltip content and click-through are verified as they are for the ageing chart.
  - Percentile lines: on the LA-shaped site (eleven finished issues, so at least five) the four lines are drawn and labelled; on the edge board (fewer than five finished issues) they are absent and the note shows.
  - Filters: the type filter and a chosen date range change the plotted points and the percentiles without a Jira call (the fake's request log is unchanged); the "never in progress" count does not move; the filters reset on switching project and survive a refresh.
  - The default range: a test using a generated site whose dates are relative to today (the large-site generator gains a "now" parameter) shows only the last 90 days by default, and clearing the range returns to that default.
  - Layout: the two cards are side by side on a large viewport and stacked on a small one.
  - The slice-1 end-to-end journey still passes.
- **Prior art.** The slice-1 dashboard Playwright tests (hidden points table, marker hover and click on the canvas, request-count assertions against the fake), the chart-data black-box tests with the swappable fake site, and the edge-case fixture generator.
- **Fixtures with dates.** The fixture sites use fixed dates, so tests that depend on the date range set it explicitly; only the default-range test uses the relative-date generator.

## Out of Scope

- Throughput, cumulative flow and a cycle time histogram (section 7.5 of the amy spec says how they could be added later).
- Working days, holiday calendars and per-project time zones.
- Label and component filters.
- Saving filter settings between sessions, or per user.
- Configurable percentiles, or percentile lines on the ageing chart.
- Exporting chart data.
- Incremental refresh or paging of the chart data (the payload budget was met in slice 1).
- Per-project access checks, groups and invites (slices 3 and 4).

## Further Notes

- Four tickets are planned, each a vertical slice: (1) the dashboard builds from a card list (a prefactor with no behaviour change, also moving the two cards to half width on a large viewport); (2) the cycle time scatter with the new data fields and the "never in progress" count; (3) percentile lines; (4) the cycle time filters.
- The fixture sites are synthetic and fixed-date; the LA-shaped fixtures remain an open item to replace with scrubbed recordings from the live site.
- Decisions taken with the user while writing this spec: percentile lines follow the filters and use the nearest-rank method; the two cards sit side by side at half width on a large viewport; the date range uses the Material date range picker. The version bump of the chart data to 2 was recommended and is assumed.
