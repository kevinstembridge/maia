# 01: Correctness card shows a weekly line

**What to build:** A new Correctness card is the second card on the project dashboard, between Ageing and Cycle time. It plots weekly **Correctness** as a line with a marker per week and a fixed 0 to 100% axis. To make this possible, each issue in the chart data carries its Jira created timestamp, and the chart data's version is increased so older cached data is not reused. Weeks run Monday to Sunday in the browser's time zone. A **bug** (Jira issue type named "Bug", any letter case) counts on the day it was logged, whatever its state now. Every other issue counts on the day it most recently entered the **Done column** or a later one, and a non-bug that is not done yet counts nowhere. Issues the board's filter excludes still count. A week's point is non-bugs finished divided by non-bugs finished plus bugs logged, and a week with nothing counted is a gap. The card uses the dashboard's current date range as it stands, has no issue-type filter, and has a visually hidden table of the weekly figures for screen readers and tests. See `spec.md`.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] The chart data returned for a project includes each issue's created timestamp, and a black-box test checks it
- [ ] The dashboard shows Ageing, Correctness, Cycle time in that order
- [ ] Weekly points follow the counting rules: bug by logged date, non-bug by most recent Done date, reopened issue counted once in its latest finishing week, unfinished non-bug excluded, off-board issue included, "bug" matched case-insensitively and Tech Debt counted as a non-bug
- [ ] A week with nothing counted is a gap, not 0% or 100%
- [ ] The y-axis is fixed at 0 to 100% and shown as percentages
- [ ] The card has no issue-type filter
- [ ] A hidden table lists each plotted week with its percentage and counts, and browser tests read it
- [ ] The card survives a refresh and works when another project is opened
