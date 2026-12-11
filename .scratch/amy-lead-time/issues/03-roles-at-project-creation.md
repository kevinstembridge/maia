# 03: Projects mark Triage, Backlog and Done columns at creation

**What to build:** creating a project means marking roles on the bound board's columns instead of picking a Start and a Done column. The admin chooses exactly one Triage column, one or more Backlog columns and a Done column, with nothing pre-selected, and Create stays disabled until the selection is valid. Every other column is a Started column. One shared validation rule decides validity, with the same messages in the form and the backend (the backend is the authority): the Triage column is the first column with statuses; the Backlog columns follow it with no Started column between them; at least one Started column exists; the Done column is last, with a message that Done means Done and further work should be a new ticket; no column has two roles. The Start column is removed from the stored project, the API and the form. Workflow stages, Cycle time (first entry into a Started column or Done to the most recent entry into Done), Throughput, Correctness and Ageing now follow the roles, and the dashboard works on the ticket 02 boards. See ADR 0015 and the glossary.

**Blocked by:** 02 (Fake Jira boards gain Triage and Backlog columns).

**Status:** ready-for-agent

- [ ] The create form offers the board's columns that have statuses for each role, with no pre-selection, and a column taken by one role is not offered to another
- [ ] Create is disabled until one Triage, at least one Backlog and one Done column are chosen and the rule holds
- [ ] Each rule violation shows its message in the form: Triage not first, Backlog out of order, no Started column, columns after Done ("Done means Done"), a column with two roles
- [ ] The backend refuses every invalid combination with the same message and stores nothing, even when the form is bypassed
- [ ] A valid project is stored with its roles by column name and returned by the API
- [ ] The Start column no longer exists in the schema, the API, the form or the chart data
- [ ] Cycle Time, Throughput, Correctness and Ageing show the same results as before for equivalent boards
- [ ] Black-box tests cover valid creation and each refusal; Playwright covers the form's states and a created project's dashboard
- [ ] Existing development projects are corrected by hand; no migration default or backfill is added
