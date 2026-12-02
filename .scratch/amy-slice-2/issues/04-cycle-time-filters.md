# 04: Cycle time filters

**What to build:** The cycle time card gets its own filters: an issue-type multi-select (default all types, offering only the types present among the completed issues) and a completion-date range (default the last 90 days ending today) chosen with a Material date range picker. Both work in the browser from the data the dashboard already holds, so changing them never calls Jira or the backend. The percentile lines follow the filters, and they are computed over the points left after filtering. The "never in progress" count ignores both filters. Both ends of the range include their whole day in the browser's time zone; a half-entered range (one end picked) leaves the chart as it was; clearing the range restores the default. Filters are separate from the ageing card's, reset when the dashboard is shown for another Amy project, and survive a refresh. When no finished issue falls in the range the card shows a clear empty state.

**Blocked by:** 02: Cycle time scatter and the "never in progress" count; 03: Percentile lines on the cycle time chart.

**Status:** ready-for-agent

- [ ] The type multi-select defaults to all types and lists only types present among completed issues; choosing types changes the plotted points and the percentiles
- [ ] The range picker defaults to the last 90 days; choosing a range changes the plotted points and the percentiles; both ends include their whole day in the browser's time zone
- [ ] A half-entered range leaves the chart unchanged; clearing the range returns to the default
- [ ] Changing a filter makes no request to Jira or the backend (the fake Jira's request log is unchanged)
- [ ] The "never in progress" count does not change with either filter
- [ ] Filters reset when switching to another Amy project and survive a refresh; the ageing card's filters are independent
- [ ] An empty range shows the empty state, not a blank chart
- [ ] The large-site generator accepts a "now" parameter so its dates are relative to today; a Playwright test using it shows only the last 90 days by default, and clearing the range returns to that default. Tests on the fixed-date fixtures set the range explicitly
- [ ] Playwright tests cover the type filter, the range, percentiles following the filters, the unchanged count and no Jira call on filtering
- [ ] The slice 1 journey still passes
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
