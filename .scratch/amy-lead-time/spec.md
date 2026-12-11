# Amy Lead Time chart and workflow roles

Status: ready-for-agent

## Problem Statement

A user of an Amy project can see Cycle time, how long issues take from when work begins to when they are done. They cannot see how long an issue takes from the moment it is accepted into the team's backlog, which is what the people who asked for the work experience. Amy also cannot express where the backlog is: a project admin picks a single Start column, and from that position alone Amy decides what is not started, in progress and done. A team's backlog is often more than one column (parallel Feature and Tech backlogs), and the Start column cannot say so.

## Solution

A new **Lead Time** card on the project dashboard, placed right after Cycle Time, is the same chart as Cycle Time in every respect except where the clock starts. Cycle time starts when work begins; Lead time starts when an issue first enters a Backlog column.

To say where the backlog is, the project admin no longer picks a Start column. They mark roles on the bound board's columns: exactly one **Triage column**, one or more **Backlog columns** and a **Done column**. Every other column is a **Started column**. The admin must choose all of them; nothing is pre-selected. Amy refuses selections and boards that do not read, left to right, as Triage, Backlog columns, Started columns, Done, with Done the last column that has statuses ("Done means Done"). A board that later changes to break this, or loses a marked column, shows the existing "board changed, ask a project admin to re-pick the columns" message.

Terms (Triage column, Backlog column, Started column, Done column, Workflow stage, Cycle time, Lead time) are defined in `GLOSSARY.md`. The decision is recorded in ADR 0015, which supersedes the Start column rule of ADR 0010.

## User Stories

1. As a project member, I want a Lead Time card on the project dashboard, so that I can see how long issues take from entering the backlog to being done
2. As a project member, I want the Lead Time card right after the Cycle Time card, so that I can compare the two clocks side by side
3. As a project member, I want the Lead Time chart to look and behave exactly like the Cycle Time chart, so that I do not have to learn a second chart
4. As a project member, I want the Lead Time chart to plot each finished issue by its completion date and its Lead time, so that I can see the spread over time
5. As a project member, I want percentile lines on the Lead Time chart, so that I can quote how long most issues take from backlog to done
6. As a project member, I want to filter the Lead Time chart by issue type, so that I can look at stories separately from bugs
7. As a project member, I want the Lead Time chart to follow the dashboard's date range and its quick options, so that all charts show the same period
8. As a project member, I want to choose release dates and defined date markers from the Lead Time chart's options menu, so that I can see when things shipped against how long they took
9. As a project member, I want to open the Lead Time chart's help dialog, so that I can read what it shows and how Lead time is calculated
10. As a project member, I want to click a point on the Lead Time chart and see the issue behind it, so that I can investigate outliers
11. As a project member, I want an issue's Lead time to start the first time it entered any Backlog column, so that time spent waiting in the backlog is counted
12. As a project member, I want an issue that never entered a Backlog column to start its Lead time where its Cycle time starts, so that it still appears with a sensible Lead time
13. As a project member, I want Lead time to end at the issue's most recent entry into the Done column, so that reopened issues are measured to their latest completion
14. As a project member, I want an issue never plotted twice on the same chart, so that the chart counts issues once
15. As a project member, I want Cycle time to start at an issue's first entry into any Started column or the Done column, so that the chart keeps measuring when work begins
16. As a project member, I want an issue that skipped every Started column and went straight to Done still counted on the Cycle Time chart as before, so that the numbers I already trust do not change
17. As a project admin, I want to mark exactly one Triage column when I create a project, so that Amy knows where new work arrives before it is accepted
18. As a project admin, I want to mark one or more Backlog columns when I create a project, so that Amy knows where accepted work waits before it begins
19. As a project admin, I want to mark the Done column when I create a project, so that Amy knows where work ends
20. As a project admin, I want nothing pre-selected for the Triage, Backlog and Done roles, so that I make a deliberate choice for my team's board
21. As a project admin, I want the form to offer the board's columns that have statuses, so that I can only pick columns an issue can actually be in
22. As a project admin, I want to be unable to create the project until I have chosen a Triage column, at least one Backlog column and a Done column, so that no project exists without the roles the charts need
23. As a project admin, I want a column I have marked with one role to be unavailable for another, so that no column plays two roles
24. As a project admin, I want every column not marked Triage, Backlog or Done to be treated as started, so that I do not have to mark each one
25. As a project admin, I want the form to tell me when the Triage column is not the first column with statuses, so that I can pick the right one or fix the board
26. As a project admin, I want the form to tell me when a Backlog column sits before the Triage column or after a Started column, so that I understand the order the board must follow
27. As a project admin, I want the form to tell me when the Done column has columns with statuses after it, with the message "Done means Done: work needed after it should be raised as a new ticket", so that I understand why the board is refused
28. As a project admin, I want a board with no column with statuses between the Backlog columns and the Done column to be refused with a clear message, so that I know the board has no started work to measure
29. As a project admin, I want Create to stay disabled while the roles are invalid, so that I cannot submit a project that would be refused
30. As a project admin, I want the backend to refuse invalid roles even if the form is bypassed, so that no project with broken roles is ever stored
31. As a project admin, I want to change the Triage, Backlog and Done columns in the project settings, so that I can fix them when the team changes its board
32. As a project admin, I want the settings page to apply the same rules as the create form, so that I cannot save an arrangement the create form would refuse
33. As a project admin, I want the settings page to say which marked columns are no longer on the board, so that I know what to re-pick
34. As a project member, I want the Lead Time chart to show the "board changed, ask a project admin to re-pick the columns" message when any Backlog column is no longer on the board, so that I am not shown a chart that measures something else
35. As a project member, I want the same message on every chart that needs the Triage, Backlog or Done columns when one is missing, so that I am told rather than shown wrong numbers
36. As a project member, I want the same message when a column is later added after the Done column, so that a changed board never silently changes my charts
37. As a project member, I want the other charts to keep working when only a Backlog column is missing and the Done column is intact, so that one problem does not blank the dashboard
38. As a project member, I want the Ageing chart left as it is, plotting every column before Done including Triage and the Backlog columns, so that I can still see issues waiting too long
39. As a project member, I want Throughput and Correctness to count an issue when it most recently entered the Done column, so that they keep their meaning now that Done is the last column
40. As a project admin, I want all user-visible text to say "work item" and name the roles Triage, Backlog and Done, so that the vocabulary is the same everywhere
41. As a developer, I want Cycle Time and Lead Time to share one chart component driven by the moment the clock starts, so that the two charts cannot drift apart
42. As a developer, I want the fake Jira site boards to include a Triage column, Backlog columns and a Done column, so that tests can exercise the new roles
43. As a developer, I want existing development projects corrected by hand, so that there is no migration default that guesses roles

## Implementation Decisions

- **Roles replace Start and Done columns** (ADR 0015). A project stores exactly one Triage column name, a non-empty set of Backlog column names and one Done column name. The Start column is removed. Columns are stored by name, as in ADR 0010.
- **Stages by role.** Triage and Backlog columns are not started, every other column before Done is started, and the Done column is done. There is no "Done and after": the Done column is the last column that has statuses.
- **Validation rule, one place.** One shared rule decides whether a set of roles is valid for a board's columns: the Triage column is the first column with statuses; the Backlog columns follow it with no Started column between them; at least one Started column exists; the Done column is last. Columns with no statuses are ignored. The project create form, the settings form and the backend use the same rule and the same messages, and the backend is the authority.
- **Nothing pre-selected.** The create form offers the board's columns with statuses for each role and starts with no choice. A column taken by one role is not offered to another.
- **Create and settings.** Create is available only with a valid set of roles. The settings page edits the same three roles with the same rule, and shows which marked columns are missing from the board.
- **Chart data.** Each issue carries its first entry into any Backlog column (absent if it never entered one), its first entry into any Started column or the Done column, and its most recent entry into the Done column. Cycle time and Lead time are derived from these. Chart data's version is bumped, and consumers tolerate absent fields from older cached data.
- **Cycle time** starts at the first entry into a Started column or the Done column and ends at the most recent entry into the Done column. Throughput and Correctness use the most recent entry into the Done column. Ageing is unchanged.
- **Lead time** starts at the first entry into any Backlog column; an issue that never entered one starts at its Cycle time start. It ends where Cycle time ends.
- **Board changed.** A missing Triage, Backlog or Done column, or a column added after Done, produces the existing "board changed" message. A missing Backlog column replaces only the Lead Time chart; a missing Triage or Done column, or a column after Done, replaces every chart that needs them, as a missing Start or Done column does today.
- **One shared chart.** The Cycle Time card becomes a chart parameterised by which start moment it uses, so Cycle Time and Lead Time share rendering, options menu, release and marker overlays, help dialog, percentile lines and ticket dialog. Lead Time has its own test ids and help text. The card is registered in the dashboard's card list right after Cycle Time.
- **Existing data.** Amy is not in production. The database is changed in place; existing development projects are fixed by hand or recreated. No nullable columns, no backfill and no "ask an admin" state.
- **Fake Jira.** The test sites' boards gain a Triage column and Backlog columns before the Started columns, and keep Done last. Issue histories are extended so that some enter a Backlog column, some skip it, and some skip every Started column.
- **Docs.** `GLOSSARY.md` and ADR 0015 (with the superseded note on ADR 0010) are already written.

## Testing Decisions

- A good test checks behaviour through the system's outside: what the API accepts, refuses and returns, and what a user sees and can do in the browser. It does not check how the shared validation rule or the chart component are put together.
- **Black-box API tests (MockMvc against the fake Jira):**
  - project creation: valid roles are stored and returned; missing Triage, no Backlog column, no Done column, a column given two roles, wrong order, a Backlog column after a Started column, no Started column, and columns after Done are each refused with the expected message and nothing stored;
  - project settings: the same acceptance and refusals, and the missing-column report;
  - chart data: Cycle time and Lead time start moments for an issue that entered a Backlog column, one that skipped it, and one that skipped every Started column; most recent Done entry for a reopened issue; the "board changed" outcome for a missing Backlog column and for a column added after Done.
- **Playwright (browser):**
  - the create form: nothing pre-selected, Create disabled until the roles are valid, each rule's message, a column unavailable once given a role;
  - the settings page: editing the roles and the same messages;
  - the dashboard: the Lead Time card appears after Cycle Time, behaves as Cycle Time does (issue types, date range, releases, date markers, help dialog, ticket dialog) with different start moments, and shows the "board changed" message when a Backlog column is missing;
  - the existing Cycle Time, Throughput, Correctness, Ageing and Forecast scenarios keep passing against the new fake boards.
- A Vitest spec may sit beside any new pure function (for example one that picks the start moment), but no new seam is added.
- Prior art: the project creation and settings black-box tests, the chart data black-box test, and the dashboard and project settings Playwright tests, with their page-object helpers.

## Out of Scope

- Changing the Ageing chart or its age thresholds.
- Any default or suggestion for which columns are Triage or Backlog.
- A migration, backfill or compatibility state for existing projects.
- Allowing work after the Done column, or a Done column that is not last.
- Persisting the Lead Time card's choices differently from the Cycle Time card's.
- Per-status mapping, or use of Jira's `statusCategory`.
- Changes to the Forecast, Throughput and Correctness charts beyond using the most recent Done entry.

## Further Notes

- Amy is not in production, so the schema, the stored roles and the chart data version can change freely.
- The `LA board` in the fake Jira already has Triage, Feature Backlog and Tech Backlog columns with statuses before In Progress, and an empty Kanban Backlog column that is left out of the chart.
