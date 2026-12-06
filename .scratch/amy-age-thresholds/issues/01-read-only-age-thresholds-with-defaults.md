# 01: Read-only Age thresholds with defaults

**What to build:** A user with access to an Amy project opens the Ageing chart's Options menu, chooses "Age Thresholds", and sees a dialog with a matrix: the plotted columns (before the Done column, with statuses) down the left, and Warning, Overdue and Critical across the top. Each cell shows the Age threshold in whole days. Nothing is stored yet, so every cell shows the defaults of 5, 10 and 15 days. The dialog has a Close button. Thresholds belong to the Amy project and are keyed by column name (ADR-0010); a new generated entity holds one row per project and column name, with a unique key on (project, column name). The server is the only place the defaults are defined, and they are applied at read time. Thresholds have their own endpoint and never touch Jira or the chart-data session store (ADR-0009).

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] A generated entity stores Age thresholds per Amy project and column name, unique on (project, column name), with no hand-edited generated code
- [ ] `GET` on the project's `age-thresholds` resource returns the stored rows plus the defaults (5, 10, 15), for any user with `AMY_PROJECT_VIEW`; a user with no access to the project is refused
- [ ] Stored rows for columns that are not plotted are ignored on read
- [ ] The Ageing card's Options menu has an "Age Thresholds" item that opens the dialog
- [ ] The dialog lists exactly the plotted columns, with Warning, Overdue and Critical headings, and shows 5, 10 and 15 for a column with no stored row
- [ ] The dialog is read-only with a Close button
- [ ] Black box test covers the defaults, stored rows winning over defaults, ignored stale rows, and access rules
- [ ] Playwright test covers opening the dialog from the Options menu and the rows and values shown
