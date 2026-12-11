# 04: Project settings edit the roles, and the board-changed cases

**What to build:** the project settings page edits the same Triage, Backlog and Done roles as the create form, with the same rule and messages, and says which marked columns are no longer on the board so the admin knows what to re-pick. A missing Triage or Done column, or a column with statuses added after the Done column, shows the existing "board changed, ask a project admin to re-pick the columns" message on every chart that needs those columns. The other charts keep working when only a Backlog column is missing (the Lead Time card handles that case in ticket 05).

**Blocked by:** 03 (Projects mark Triage, Backlog and Done columns at creation).

**Status:** ready-for-agent

- [ ] The settings page shows the project's current roles and lets an admin change each, with the same offered columns and messages as the create form
- [ ] Save is disabled while the roles are invalid, and the backend refuses invalid roles with the same messages
- [ ] A marked column that is no longer on the board is named on the settings page
- [ ] When the Triage or Done column is missing, every chart that needs it shows the "board changed" message instead of data
- [ ] When a column with statuses is added after the Done column, those charts show the same message
- [ ] A missing Backlog column does not affect Cycle Time, Throughput, Correctness, Ageing or Forecast
- [ ] Black-box tests cover saving valid roles, each refusal, and the missing and after-Done cases in chart data; Playwright covers the settings page and the message
