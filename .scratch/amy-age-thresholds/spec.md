Status: ready-for-agent

# Amy: Age thresholds on the Ageing chart

## Problem Statement

The Ageing chart shows how many days each open issue has sat in its board column, but every marker looks the same. A team has to read the number and judge for themselves whether an issue has been in a column too long, and different people judge differently. Teams want to say, per column, how long is too long, and have the chart show it. A column like "In Review" should tolerate fewer days than a column like "Waiting on Customer".

## Solution

Each Amy project gets **Age thresholds**: for every column the Ageing chart plots, three Ages in whole days, **Warning**, **Overdue** and **Critical**. Each is the Age at which that level starts. An issue whose Age has reached none of its column's thresholds is healthy.

An "Age Thresholds" item in the Ageing chart's Options menu opens a dialog showing a matrix: plotted columns down the left, Warning, Overdue and Critical across the top. Project admins edit the cells and save. Everyone else with access to the project sees the same matrix read-only. Columns with nothing saved use defaults of 5, 10 and 15 days.

The Ageing chart colours its markers by level: green (healthy), yellow (Warning), orange (Overdue), red (Critical). The level is also given in words, in the tooltip and in the hidden table that screen readers and tests read, so colour is never the only signal.

## User Stories

1. As a project admin, I want to open an "Age Thresholds" item from the Ageing chart's Options menu, so that I can set how long is too long without leaving the dashboard.
2. As a project admin, I want to see every plotted column down the left of a matrix with Warning, Overdue and Critical across the top, so that I can see and compare all the thresholds at once.
3. As a project admin, I want to edit any cell in the matrix, so that each column can have its own tolerance.
4. As a project admin, I want columns I have never edited to show 5, 10 and 15 days, so that the chart is useful from the first visit without any setup.
5. As a project admin, I want nothing stored until I press Save, so that I can check all my values before they apply.
6. As a project admin, I want Cancel to close the dialog and discard my edits, so that a slip of the keyboard changes nothing.
7. As a project admin, I want a Reset to defaults button that refills every cell with 5, 10 and 15, so that I can undo a bad set of edits quickly.
8. As a project admin, I want Reset to defaults to leave the values unsaved until I press Save, so that resetting is as safe as any other edit.
9. As a project admin, I want an inline error on a cell whose value is not a whole number of at least 1, so that I know what to fix.
10. As a project admin, I want an inline error when a column's values are not strictly increasing (Warning < Overdue < Critical), so that I cannot make a level unreachable.
11. As a project admin, I want a blank cell to be an error rather than meaning "use the default", so that what I save is exactly what I see.
12. As a project admin, I want Save disabled until the whole matrix is valid, so that I cannot submit something the server will refuse.
13. As a project admin, I want the chart to recolour as soon as I save, without a Jira refetch, so that I see the effect straight away.
14. As a project admin, I want the dialog to list the same columns the chart plots (before the Done column, with statuses), so that every row in the matrix can affect the chart.
15. As a project admin, I want a column renamed or removed in Jira to fall back to the defaults, so that the dashboard never breaks because of a Jira change.
16. As a project admin, I want rows for columns that no longer exist dropped the next time I save, so that the stored thresholds do not collect clutter.
17. As a project viewer, I want to open the Age Thresholds dialog, so that I know what "Overdue" means for this project's columns.
18. As a project viewer, I want the matrix shown read-only with only a Close button, so that I cannot change a team policy by accident.
19. As a project viewer, I want my save attempt to be refused by the server even if I call it directly, so that read-only is a real rule, not a cosmetic one.
20. As a user without access to the project, I want the thresholds to be unavailable to me, so that a project's data stays with its group.
21. As a team member, I want everyone on the project to see the same thresholds, so that "overdue" means the same thing to all of us.
22. As a team member, I want Ageing chart markers coloured green, yellow, orange or red by Age, so that I can spot problem issues at a glance.
23. As a team member, I want an issue below its column's Warning Age to be green, so that healthy issues stay quiet.
24. As a team member, I want an issue to take a level's colour exactly at that level's Age, so that "Warning at 5" means 5 days, not 6.
25. As a team member, I want a marker with several issues (same column, same Age) to show one colour, so that the chart is not ambiguous.
26. As a team member, I want the tooltip heading to include the level in words, such as "12 days in column · Overdue", so that I do not have to rely on colour.
27. As a team member, I want a healthy marker's tooltip to say nothing extra about level, so that the tooltip is not noisy.
28. As a colour-blind team member, I want the level available as text, so that I can use the chart.
29. As a screen reader user, I want each row of the hidden table to carry its level, so that I get the same information as sighted users.
30. As a test author, I want a `data-level` attribute on each hidden-table row, so that tests can check levels without reading canvas colours.
31. As a team member, I want the issue-type filter to leave the thresholds alone, so that filtering never changes what "Overdue" means.
32. As a project admin, I want thresholds to be per Amy project, so that one project's policy does not leak into another.
33. As a project admin, I want a new board column added in Jira to get the defaults automatically, so that no one has to remember to set it up.
34. As a project admin, I want a change to the defaults to apply to columns I never edited, so that unedited columns follow the standard.
35. As a project admin, I want columns I have saved, even with values equal to the defaults, to keep those values, so that my explicit choice stays put.

## Implementation Decisions

- **Domain language.** Terms follow `GLOSSARY.md`. **Age threshold** has been added there: an Age in whole days at which an Amy project considers issues in a board column to have reached a level of concern; a column has three, Warning, Overdue and Critical; an issue that has reached none is healthy. Colours (green, yellow, orange, red) are presentation, not domain terms.
- **Level rule.** An issue's level is the highest of Warning, Overdue and Critical whose Age its Age has reached (Age ≥ threshold). Below Warning is healthy. Age is the whole-day Age the chart already computes.
- **Scope.** Thresholds belong to the Amy project: not per user, not per browser.
- **Rows.** The matrix lists the columns the Ageing chart plots, meaning columns before the Done column that have statuses. No row for the Done column or later ones, or for empty ones.
- **Keyed by column name.** As ADR-0010 does for the Start and Done columns, because Jira board columns have no stable id. A stored row whose name matches no plotted column is ignored on read and dropped on the next save. A renamed column falls back to the defaults. Thresholds have no effect on whether charts load, so they never trigger the "board changed" message. No new ADR; this follows ADR-0010.
- **Defaults.** 5, 10 and 15 days, applied at read time to any plotted column with no stored row. They are never seeded at project creation or backfilled. A saved row always wins, even when equal to the defaults. The server is the only place the defaults are defined.
- **Validation (server and dialog).** Each value a whole number ≥ 1; strictly increasing within a column (Warning < Overdue < Critical); no blanks. The server rejects violations with a clear error; the dialog shows inline errors and disables Save until the matrix is valid.
- **Storage.** A new generated entity in the Amy spec: one row per Amy project and column name, holding the three day values, with a foreign key to the Amy project and a unique key on (project, column name). Saving replaces the project's whole set of rows in one transaction. Generated code is regenerated, never hand-edited.
- **Endpoint.** `GET` and `PUT` on the Amy project's `age-thresholds` resource. `GET` is open to anyone with access to the project and returns the stored rows plus the default values. `PUT` needs the project admin authority, takes the whole matrix, validates it and replaces the project's rows. Neither touches Jira or the session store of chart data (ADR-0009). Thresholds are Amy's own data, so saving never needs a Jira refetch.
- **Chart data is unchanged.** Thresholds are not part of the chart-data response, which comes from Jira and is cached; the Ageing card loads thresholds separately and fills in the defaults for any plotted column with no stored row.
- **Options menu and dialog.** An "Age Thresholds" item is added to the Ageing card's Options menu, alongside Issue types. It opens a dialog: a matrix of number inputs, plotted columns down the left, Warning, Overdue and Critical across the top. Admins get Save, Cancel and Reset to defaults. Viewers get disabled inputs and Close only. Reset to defaults fills 5, 10 and 15 into every cell without saving; saving stores them as explicit values that no longer follow any later change to the defaults.
- **Chart presentation.** Markers are green, yellow, orange or red by level. A marker holding several issues has one colour because they share column and Age. The tooltip heading adds the level in words for non-healthy markers (for example "12 days in column · Overdue"); a healthy marker's tooltip is unchanged. The hidden table gains a level column and a `data-level` attribute per row (healthy, Warning, Overdue or Critical). After a save the card recolours from the response with no refetch. The issue-type filter does not affect thresholds.

## Testing Decisions

- **What makes a good test.** Test external behaviour only: what the API returns and refuses, what a user sees in the dialog and chart. Do not test the entity's internals or the card's private state. Colours on the canvas cannot be read, so levels are asserted through the hidden table's `data-level` and the tooltip text.
- **Seam 1: HTTP black box.** In the style of the existing project settings black box test. Covers: defaults for a project with nothing stored; stored values winning over defaults; the whole-matrix `PUT` replacing rows and dropping rows for columns that no longer exist; each validation rule (non-integer, below 1, not strictly increasing, blank) refused; `PUT` refused for a viewer and for a user with no access; `GET` allowed for a viewer; no Jira refetch on save.
- **Seam 2: Playwright.** In the style of the existing dashboard Playwright test. Covers: the Options menu item opens the dialog; the matrix lists the plotted columns; an admin edits, saves and sees levels change in the hidden table without a refetch; Save disabled and inline errors on invalid input; Cancel discards; Reset to defaults refills but does not save; a viewer sees a read-only dialog with Close only; the level boundaries (Age exactly at a threshold takes that level; one day below does not); the tooltip heading carries the level in words.
- **No unit-level seam.** The level rule and validation are exercised through these two seams.
- **Prior art.** The existing Amy black box tests for project settings and access, and the Playwright dashboard test with its page helpers (including the hidden-table helpers and the Options menu helper for issue types).

## Out of Scope

- Thresholds on the Cycle time chart, or colouring cycle time points.
- Thresholds on the Done column or any column the Ageing chart does not plot.
- Per-user or per-issue-type thresholds.
- Notifications or alerts when an issue reaches a level.
- A threshold history or audit trail.
- Automatic migration of a renamed column's thresholds to its new name.
- Changing the default values from a UI.

## Further Notes

- The Ageing chart already shows whole-day Ages and groups issues that share a column and Age into one marker with a list tooltip; thresholds build on that.
- Related decisions: ADR-0009 (Jira data is pulled on demand into a session store) is why thresholds have their own endpoint; ADR-0010 (board columns define workflow stages, keyed by name) is why thresholds are keyed by column name.
- Authority names: `AMY_PROJECT_VIEW` reads, `AMY_PROJECT_ADMIN` writes.
