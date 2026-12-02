# 08: Dashboard with the ageing chart

**What to build:** A user opens an Amy project and sees its ageing chart. The project page is a dashboard: a header with the project name, a project switcher, the "as of" time (the fetch time in the data) and a refresh button, and a card with the ageing chart, drawn with `ag-charts-community`. The chart is a scatter with one position per board column in board order, leaving out the Done column and later ones and columns with no statuses, and showing other columns even when empty. Each point's height is the issue's days in its current column (calendar days, one decimal, computed in the browser from the timestamps), the tooltip shows the issue key, summary and days, and a click opens the issue in Jira in a new tab. The card has an issue-type multi-select (default all) and shows the "not on the board" count, which ignores the filter. A SignalStore keyed per Amy project holds the data for the session: first visit fetches, later visits reuse it, a refresh is a full pull that keeps the old data on screen with a progress indicator and swaps in one step, a failed refresh keeps the old data with a banner, a failed first load shows the error with a retry, and a 403 drops the project's data and shows a "no access" page. Percentile lines are not drawn on this chart.

**Blocked by:** 03 (amy Angular shell with login), 07 (Chart data for an Amy project)

**Status:** ready-for-agent

- [ ] Opening a project fetches once and shows the chart; switching away and back reuses the store with no second Jira call
- [ ] The columns, point positions, tooltip content and click-through match the rules above, verified in a Playwright journey against the fake Jira
- [ ] The issue-type filter changes the plotted points without calling the backend, and resets when the user switches Amy project
- [ ] The "not on the board" count is visible and unaffected by the filter
- [ ] Refresh behaves as described for success, failure and the Jira credential error, and first-load failure offers a retry
- [ ] A user without access sees the "no access" page and no data
- [ ] The end-to-end slice-1 Playwright journey passes: sign in as the seeded system admin, add an allowlist entry, create an Amy project, open the dashboard, see ageing points
