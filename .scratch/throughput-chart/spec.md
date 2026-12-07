Status: ready-for-agent

# Throughput chart

## Problem Statement

A project's dashboard shows how old open work is (Ageing), how long finished work took (Cycle time) and how much of the finished work was bug-free (Correctness), but not how much work the team finishes each week. A team lead cannot see whether the team's output is steady, rising or falling, and cannot get from an unusual week to the tickets that made it up.

## Solution

A **Throughput** chart card on the project dashboard, third in order, between Correctness and Cycle time. It shows one column per Monday–Sunday week across the dashboard date range, each column being the **Throughput** for that week (see `GLOSSARY.md`). The card has its own issue-type filter in its options menu, with Bug off by default. Hovering a column shows the week and its count; the tooltip icon or a click on a column opens a dialog listing the issues behind it, each with a Jira link.

## User Stories

1. As a team lead, I want a Throughput chart on the dashboard, so that I can see how much work the team finishes each week.
2. As a team lead, I want the chart third, between Correctness and Cycle time, so that the dashboard reads Ageing, Correctness, Throughput, Cycle time.
3. As a team lead, I want one column per Monday–Sunday week, so that weeks are comparable.
4. As a team lead, I want weeks bounded in my own time zone, so that a Friday-evening completion lands in the week I experienced it.
5. As a team lead, I want the chart to cover the dashboard's selected date range, so that every card on the dashboard shows the same period.
6. As a team lead, I want the chart to follow the quick range options and a custom range, so that I can look at the last month or a specific stretch.
7. As a team lead, I want the most recent column to be the previous week when the range ends today, so that I can see how last week went.
8. As a team lead, I want the current, unfinished week drawn in a lighter fill, so that it is not mistaken for a drop in output.
9. As a team lead, I want the in-progress week's tooltip to say "week in progress", so that I know why its count is short.
10. As a team lead, I want a week with no completions drawn as a column of zero height, so that a quiet week is visible as a quiet week.
11. As a team lead, I want a y-axis that starts at zero with whole-number ticks, so that columns are honest and counts are readable.
12. As a team lead, I want a plain message "No issues completed in this date range" when nothing in the range was completed, so that an empty chart is not mistaken for a broken one.
13. As a team lead, I want an issue counted in the week of its most recent entry into the Done column or a later one, so that Throughput agrees with Cycle time and Correctness.
14. As a team lead, I want issues that have since left the board to still count, so that archiving or moving work does not erase its completion.
15. As a team lead, I want an issue that was reopened to stop counting for its earlier completion, and to count again when it re-enters Done, so that only genuinely finished work is counted.
16. As a team lead, I want issues that have not reached Done excluded, so that open work never inflates throughput.
17. As a team lead, I want to choose which issue types the chart counts from the card's options menu, so that I can look at feature work, or any mix of types.
18. As a team lead, I want Bug off by default, so that the chart shows feature work without my having to configure anything.
19. As a team lead, I want issue-type matching on "Bug" to ignore case, so that a differently capitalised type name is still treated as a bug.
20. As a team lead, I want a project with no Bug type to start with every type selected, so that nothing is hidden for no reason.
21. As a team lead, I want a badge on the options button and a summary line ("Showing N of M issue types") whenever types are deselected, including the default with Bug off, so that I can always see the chart is filtered.
22. As a team lead, I want a "Reset" action on the summary line that returns the selection to the default (Bug off), so that I can undo my changes in one click.
23. As a team lead, I want the card's selection independent of the Ageing and Cycle time cards, so that changing one chart does not silently change another.
24. As a team lead, I want the selection to reset to the default when I switch project, so that a stale selection from another project's issue types never applies.
25. As a team lead, I want the selection to survive a refresh of the dashboard data, so that pulling fresh data does not undo my filter.
26. As a team lead, I want a tooltip on hover showing the week and the number of issues completed, so that I can read exact figures.
27. As a team lead, I want a tooltip that I can move the mouse onto, so that its icon is reachable.
28. As a team lead, I want a tooltip placed clear of the column, so that a click still reaches the column.
29. As a team lead, I want an icon in the tooltip that opens the list of the week's issues, so that I can see what was finished.
30. As a team lead, I want a click on a column to open the same list, so that I do not have to aim at the icon.
31. As a team lead, I want the dialog to list only issues of the currently selected types, so that it adds up to the column I clicked.
32. As a team lead, I want each issue in the dialog to show its key, summary and a link that opens it in Jira, so that I can go straight to any ticket.
33. As a team lead, I want the dialog sorted by completion day and then by key, so that the list reads in the order work finished.
34. As a team lead, I want a zero-count week to offer no dialog, so that I am not shown an empty list.
35. As a team lead, I want the chart accessible to assistive technology through a table of weeks and counts, so that the figures are not locked inside a canvas.
36. As a project member without access to the project's data, I want the same no-access behaviour as the other cards, so that Throughput exposes nothing the dashboard otherwise withholds.
37. As a team lead, I want the date range header wording to cover Throughput as it does the other charts, so that the header is truthful about what the range limits.
38. As a developer, I want Throughput to reuse the existing chart data, so that no backend change or data version bump is needed.

## Implementation Decisions

- **Front-end only.** The existing chart data already carries, per issue, its key, summary, issue type, Jira URL and the most recent entry into the Done column or a later one. No backend, API or chart-data version change.
- **New card on the dashboard**, registered third in the dashboard's card list, between Correctness and Cycle time. It follows the existing card pattern: it reads the dashboard's chart data and the shared dashboard date range.
- **Counting rule** is the glossary's **Throughput**: an issue belongs to the week containing its most recent entry into the Done column or a later one, in the viewer's time zone, Monday to Sunday. Off-board issues count. An issue that has been reopened has no such entry in force and is not counted until it re-enters Done. Only issues whose type is currently selected are counted.
- **Weeks shown**: every Monday–Sunday week overlapping the dashboard date range, with the range limiting which completion dates are counted, as for Correctness. Weeks with no completions are real zero-height columns, not gaps.
- **Chart**: AG Charts Community column (bar) series, one column per week, y-axis from 0 with whole-number ticks and a modest headroom above the tallest column; x-axis labelled by week start. The current week's column uses a lighter fill. ADR 0012 (AG Charts Community) applies.
- **Issue-type filter**: the card has its own options menu with an issue-types submenu, the same pattern as the Ageing and Cycle time cards. The selection is held per card, in memory. Unlike those cards, the default selection is every issue type except "Bug" (case-insensitive). When the project has no Bug type, the default is every type. The selection resets to the default when the project changes, and survives a data refresh.
- **Filter indicators**: the options button badge and the summary line show whenever the selection differs from "all types", which includes the default. The summary line's action is labelled "Reset" and restores the default, not "all types".
- **Tooltip**: shows the week (or "week in progress" for the current week) and the count, plus an icon. It uses the shared interactive tooltip configuration (hover-able, 6px offset, placed so a click still reaches the column) and the shared HTML escaping used by the Ageing and Correctness cards.
- **Week dialog**: a new dialog, or the existing Correctness week dialog generalised if that is the smaller change, listing the week's selected-type issues with key, summary and Jira link, sorted by local completion day then key. Opened by the tooltip icon or a click on a column; not offered for a zero-count week.
- **Accessible table**: a hidden table of weeks with the week start, count and an in-progress flag, in the same style as the Correctness card's table, with stable test ids for the card, chart, table and empty message.
- **Date range header**: the wording that explains what the date range limits is extended to mention Throughput.
- **Glossary**: **Throughput** is already added to `GLOSSARY.md`. No ADR is needed: nothing here is hard to reverse or surprising.

## Testing Decisions

- A good test checks behaviour a user can see (what the chart's accessible table, tooltip and dialog show), not component internals.
- **Single seam: the dashboard browser test.** Extend the existing dashboard browser test class and its page helpers, using the fake Jira and the hidden-table reading used for the other cards. Cases:
  - card order: Ageing, Correctness, Throughput, Cycle time
  - weekly counts, including a zero week and a week with several issues
  - each counting rule: most recent Done entry, reopened issue, issue past Done, unfinished issue excluded, off-board issue included
  - the in-progress week flagged and its tooltip saying so
  - date range and quick options limiting the weeks and the counted dates
  - empty-range message
  - default selection with Bug off, with the badge and summary showing; "Bug" matched case-insensitively; a project without a Bug type starting with everything selected
  - choosing types from the menu changes the counts; Reset restores the default
  - selection independent of the Ageing and Cycle time cards
  - selection reset on project switch and kept on refresh
  - tooltip content; tooltip icon and column click both opening the dialog with the right issues, links and order, limited to selected types; no dialog for a zero week
  - the date range header wording
- Prior art: the Correctness cases in the dashboard browser test and the page helpers' reading of each card's hidden table; the Ageing and Cycle time issue-type filter cases.
- No separate unit tests for the weekly counting; the browser seam reaches it. No backend test is needed because the backend is unchanged.

## Out of Scope

- A per-project setting for which issue types count as features.
- Saving the issue-type selection between visits or sharing it between cards.
- Periods other than weeks, or choosing the period.
- A headline figure, gauge, trend line or moving average.
- Weighting by story points or any size measure.
- Any change to the Ageing, Correctness and Cycle time charts beyond the date range header wording.

## Further Notes

- The Correctness spec (`.scratch/correctness-chart/spec.md`) and its implementation are the closest prior art: weekly bucketing, tooltip, week dialog, hidden table and test helpers should be reused rather than re-created.
- The default selection excludes Bug but is only a default: a viewer can include Bug, or exclude any other type.
