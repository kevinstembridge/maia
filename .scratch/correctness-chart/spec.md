Status: ready-for-agent

# Correctness chart

## Problem Statement

A project's dashboard shows how old open work is (Ageing) and how long finished work took (Cycle time), but nothing about how much of the team's effort is going into new work rather than into bugs. A team lead cannot see whether the share of bug work is rising or falling, and cannot get from a bad week to the tickets behind it.

## Solution

A third dashboard card, **Correctness**, placed second, between Ageing and Cycle time. It plots **Correctness** per week as a line: the share of counted issues that are not **bugs**. A week's point shows the week, the percentage and the two counts behind it in its tooltip, and an icon in the tooltip, or a click on the point, opens a dialog listing every ticket that week counted, each linked to Jira. The dashboard's date range, now general rather than cycle-time-only, limits the weeks shown.

Terms are as defined in `GLOSSARY.md`: **Correctness**, **Bug**, **Done column**.

## User Stories

1. As a team lead, I want a Correctness chart on the project dashboard, so that I can see whether the share of bug work is changing.
2. As a team lead, I want it between the Ageing and Cycle time charts, so that the dashboard's order is Ageing, Correctness, Cycle time.
3. As a team lead, I want one point per week, so that the trend is readable and a quiet day cannot swing the line between 0% and 100%.
4. As a team lead, I want weeks to run Monday to Sunday in my browser's time zone, so that weeks match how I think about my calendar.
5. As a team lead, I want each bug counted on the day it was logged, whatever its state now, so that a bug lowers Correctness when it appears, not when it is fixed.
6. As a team lead, I want each non-bug counted on the day it most recently entered the Done column or a later one, so that Correctness reflects delivered work.
7. As a team lead, I want a non-bug that is not done yet to count nowhere, so that unfinished work does not distort the ratio.
8. As a team lead, I want an issue reopened and finished again to count in the week of its most recent finish, so that it is counted once.
9. As a team lead, I want a week's point to be non-bugs finished divided by non-bugs finished plus bugs logged, so that the ratio matches the glossary definition.
10. As a team lead, I want issues the board's filter excludes to count, as they do for Cycle time, so that a bug hidden from the board still lowers Correctness.
11. As a team lead, I want issues whose Jira type is "Bug" in any letter case to count as bugs, and every other type, including Tech Debt, as non-bugs, so that the classification is predictable.
12. As a team lead, I want the y-axis fixed at 0 to 100%, so that a small dip does not look like a collapse.
13. As a team lead, I want a week with no counted issues to be a gap in the line, so that it is not mistaken for 0% or 100%.
14. As a team lead, I want a marker on each week's point, so that I can hover and click even where neighbouring weeks are gaps.
15. As a team lead, I want hovering a point to show the week, the percentage and the two counts, so that I can check the ratio.
16. As a team lead, I want an icon in the tooltip that opens the full ticket list, so that I can go from a number to its tickets.
17. As a team lead, I want clicking a point to open the same dialog, so that I do not have to reach the tooltip icon.
18. As a team lead, I want the dialog titled with the week and its percentage, so that I know which point I opened.
19. As a team lead, I want the dialog to group tickets under "Non-bugs finished (n)" and "Bugs logged (n)", so that I can see each side of the ratio.
20. As a team lead, I want each ticket row to show its key as a Jira link, its summary and the date it was counted, so that I can open it in Jira and see why it is in this week.
21. As a team lead, I want each group sorted by date counted, oldest first, then by key, so that the order is stable.
22. As a team lead, I want the dialog to scroll when a week has many tickets and to have a Close button, so that long lists stay usable.
23. As a team lead, I want the dashboard's date range to limit the weeks plotted, counting each ticket by its counted date, so that one range controls every time-based chart.
24. As a team lead, I want the range's label and dialog title to say "Date range" rather than "Finished between", so that the wording is true for a chart that counts logged bugs.
25. As a team lead, I want a ticket whose counted date falls outside the range left out, even when its week is partly inside, so that edge weeks show only what the range covers.
26. As a team lead, I want a message "No issues finished or bugs logged in this range." when the whole range is empty, so that an empty chart is explained, not mistaken for a fault.
27. As a team lead, I want no issue-type filter on this card, so that I cannot filter out bugs and force the ratio to 100%.
28. As a team lead, I want the chart to survive a refresh and reset the range when I open another project, as the other cards do, so that it behaves like the rest of the dashboard.
29. As a screen reader user, I want the same weekly figures available as a table, so that I do not depend on the canvas.
30. As a project member, I want the chart to appear for every project without any configuration, so that nothing has to be set up.

## Implementation Decisions

- **Chart data**: each issue gains its Jira created timestamp. The Jira client already fetches `created`; it is carried through to the chart data the browser receives. The chart data's version number is increased so cached data from before the change is not used. No other backend change.
- **Weekly counting** is done in the browser from the timestamps, as Ageing and Cycle time do. Bugs are dated by created timestamp; non-bugs by the most recent entry into the Done column or later. Non-bugs with no such timestamp are not counted. Bugs are counted whether or not they ever reached the board or Done.
- **Bug test** is by Jira issue type name, equal to "Bug" ignoring case. There is no per-project setting.
- **Date range** state is shared with Cycle time (the dashboard-level range already provided by the dashboard page). A ticket is in range when its counted date is within the range, both ends inclusive, whole days in the browser's time zone. The range's visible wording, in the header and the dialog, becomes general. The existing quick options and custom dates are unchanged.
- **Card**: a new dashboard card registered as the second entry in the dashboard's card list, so the page itself does not change. It takes the project's chart data like the other cards and reads the range from the shared range state.
- **Chart**: a line series with markers, y-axis ticks from 0 to 100 formatted as percentages, a week's x position being its Monday. The axis is padded slightly beyond 0 and 100 (and the x axis by half a week each side), so a marker on the first or last week, or at 0% or 100%, is not on the plot edge where it cannot be hovered. Weeks with nothing counted are omitted from the data so the line has gaps, not zeros.
- **Tooltip**: interactive and anchored to the marker, opening above it, with a small offset (6px) so the tooltip does not cover the marker and a click on the marker still reaches it; Ageing's tooltip uses the same placement and offset, which is the one change to the Ageing chart beyond the range wording. It shows the week, the percentage and the two counts, plus an icon button that opens the dialog.
- **Dialog**: a new dialog opened with one week's two ticket lists, sorted by date counted then key. Keys link to the issue's Jira URL in a new tab.
- **Click on a point** opens the same dialog.
- **Accessibility table**: a visually hidden table of the weekly figures, as the other two cards have, which is also what tests read.
- **Empty state**: a line of text shown when no week in the range has anything counted.
- **Glossary**: Correctness and Bug are already defined in `GLOSSARY.md`; no ADR is needed.

## Testing Decisions

- A good test checks behaviour a user can see (what the chart's accessible table, tooltip and dialog show) and what the backend returns, not component internals.
- **Seam 1, the dashboard browser test**: extend the existing dashboard browser test class and its page helpers, using the fake Jira. Cases: card order; weekly ratio including a gap week; each counting rule (bug by logged date, non-bug by finish date, reopened issue, unfinished non-bug excluded, off-board issue included, type name case); date range and quick option limiting weeks and counting by counted date; empty message; tooltip counts; tooltip icon and point click both opening the dialog with the right groups, links and order; no issue-type filter on the card; refresh and project switch behaviour; the range wording.
- **Seam 2, the chart data black-box test**: extend the existing one to check each issue carries its created timestamp.
- Prior art: the existing Ageing and Cycle time cases in the dashboard browser test, and the page helpers' reading of each card's hidden table.
- No separate unit tests for the weekly counting; the browser seam reaches it.

## Out of Scope

- A per-project setting for which issue types are bugs.
- An issue-type filter on this card.
- Periods other than weeks, or choosing the period.
- Reconstructing a bug's logged date from anything but Jira's created timestamp.
- Showing correctness for a single week as a headline figure or gauge.
- Any change to the Ageing and Cycle time charts beyond the range wording and the shared tooltip placement.

## Further Notes

- The range's dialog title and input labels read "Date range" (replacing "Finished between"), and the dashboard header shows a "Date range" title beside the dates and the quick option's name.
- A week at the edge of the range is partial: only tickets whose counted date is in the range are counted.
- The fake Jira's large-site generator already produces Bug and Tech Debt issues, and the small fake sites may need a bug with a known created date for the tests.
