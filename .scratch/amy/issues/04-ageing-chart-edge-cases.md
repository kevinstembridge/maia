Type: grilling
Status: resolved
Blocked by:

# Ageing chart edge cases and the definition of age

## Question

The ageing chart shows every issue not in the final Done status, with columns taken from the bound board. Decide:

- What age means for an issue that has never entered the in-progress stage, such as one in Triage or Backlog. Proposal on the table (not yet confirmed): time since first entry into in progress for started issues, time since creation for not-yet-started ones.
- Whether age is calendar days or working days, and which timezone day boundaries use.
- How the board's status-less Backlog column and statuses not mapped to any board column are handled, including whether the Backlog column appears as a chart column at all.
- How an issue that skipped in progress and went straight to done is treated on the cycle time scatterplot (proposal: excluded, with a visible count).
- Whether epics and sub-tasks are included, and how a reopened issue is treated.

Record the resolved definitions of "age" and any further terms in GLOSSARY.md.

## Answer

- **Ageing chart membership:** every issue the bound board's filter returns, except those in or after the Done column. Issues whose status maps to no board column are not plotted, and the chart shows a count of them.
- **X axis:** the board's columns in order, excluding the Done column and any after it, and omitting columns that have no statuses (the Kanban Backlog column on `LA board`). Other columns appear even when empty. An issue sits in the column that holds its current status.
- **Age (y axis):** elapsed calendar days to one decimal, from the issue's first-ever entry into its current column (any of the column's statuses). Time spent elsewhere in between counts. This replaces the earlier proposal of age since first start.
- **No `statusCategory`:** Jira's `statusCategory` and the per-status mapping are dropped entirely. The Amy project admin binds a board at setup and picks two of its columns: a start column (default: the one named "In Progress") and a Done column. Stages come from column order: before the start column is not started, from the start column up to the Done column is in progress, the Done column onward is done. Statuses map to columns through the board configuration, so issues outside the board filter still get a stage.
- **Cycle time:** first entry into the start column or a later one, to the most recent entry into the Done column or a later one. Elapsed calendar days to one decimal. The horizontal axis is the entry date into the Done column in the viewer's browser timezone. Working days, holiday calendars and per-project timezones are out of scope for v1.
- **Skipped issues:** an issue never in a column between the start column and the Done column is excluded from the cycle time scatterplot, with a visible count.
- **Reopened issues:** the issue's current column decides its chart. In or after the Done column means a cycle time point; before it means the ageing chart only.
- **Issue types:** no hard-coded rule. The ageing chart shows what the board filter returns; cycle time shows what the Amy project's scope (Jira projects plus optional JQL) returns. On `LA`, the board filter excludes the 13 epics. A chart-level type filter is a question for the chart prototype ticket.

Facts checked on the real site: `LA board` returns 64 of 77 `LA` issues (the 13 excluded are exactly the epics). All 8 project statuses map to a column; the status named "Backlog" maps to the Triage column, so the board's Backlog column is empty. "Ready for Release" has Jira's Done category but is the second-to-last column, which is why `statusCategory` was dropped.
