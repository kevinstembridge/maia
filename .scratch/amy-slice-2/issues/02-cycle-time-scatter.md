# 02: Cycle time scatter and the "never in progress" count

**What to build:** The dashboard gets a second card, a cycle time scatterplot. Each finished issue is one point: its horizontal position is the date it most recently entered the Done column or a later one (shown in the viewer's browser time zone) and its height is its cycle time in calendar days to one decimal. The tooltip shows the issue key, summary, days and finishing date, and clicking a point opens the issue in Jira in a new tab. The points are also available as a visually hidden table. The card shows a count of issues left off because they never spent time in progress, and that count is a whole-project figure.

Cycle time is measured from the first entry into the Start column or a later one to the most recent entry into the Done column or a later one. An issue is plotted when its current column is the Done column or later and it spent time in a column from Start up to, but not including, Done at some point. Finished issues that the bound board's filter hides still count (ADR-0010). An issue that went straight to done, or that was finished, sent back before the Start column and finished again, is never in progress: it is left off and counted.

To support this the chart data gains a per-issue flag saying whether the issue ever spent time in progress, and a response-level count of issues that are done now but never went through in-progress. Both are worked out in the backend from the issue's column timeline. The chart data version goes from 1 to 2 (it only grows by fields), the browser still never receives raw transitions, and there is no new endpoint and no new Jira call. The browser derives the days and does the plotting. The edge-case fixtures gain the two issues that do not yet exist: finished, reopened and finished again (cycle time runs to its latest finish); and finished, sent back before Start and finished again (never in progress).

**Blocked by:** 01: Dashboard builds its cards from a list.

**Status:** ready-for-agent

- [ ] The chart data carries the "ever in progress" flag per issue and the never-in-progress count, its version is 2, and it still contains no raw transitions
- [ ] Black-box tests against the edge board cover: a reopened issue that is open again (not plotted), an issue that skipped in progress (counted, not plotted), a plainly finished issue, finished-reopened-finished (cycle time to the latest finish), finished-sent-back-before-Start-finished (never in progress), and a finished issue the board filter hides (still plotted)
- [ ] The edge-case fixtures include the two new issues, built through the existing fixture generator
- [ ] The cycle time card appears beside the ageing card on a large viewport and below it on a smaller one, with a clear empty state when nothing finished
- [ ] Each plotted point shows the right key, cycle time days (one decimal) and finishing date in the browser's time zone; the hidden table lists them
- [ ] The tooltip shows key, summary, days and finishing date; clicking a point opens the Jira issue in a new tab
- [ ] The "never in progress" count is shown on the card and matches the fixture
- [ ] Refresh updates both cards in one step from the same fetch; the ageing card is unaffected
- [ ] Playwright tests on the edge board verify the points, the count, the tooltip and the click-through; the slice 1 journey still passes
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
