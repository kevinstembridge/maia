# 01: Mark waiting columns on a project

**What to build:** The project admin can mark Started columns as waiting columns on the existing project settings screen, and the marks persist through the project create and update APIs. Marking is optional. Only Started columns can be chosen. Re-marking a column as the Triage, Backlog or Done column silently clears its waiting mark. A mark on a column that has left the board stays stored and has no effect. Marks are not versioned.

**Blocked by:** Lead Time tickets 03, 04 and 05 (`.scratch/amy-lead-time/issues/`), which are in flight in another session and must be merged first. They replace the Start column with the Triage, Backlog and Done roles and rework the project spec, the project API and the settings screen. This ticket builds on those roles, not on the Start column. Rebase on them before starting, and check the working tree for overlap.

**Status:** ready-for-agent

- [ ] The settings screen offers a multi-select limited to Started columns, beside the Triage, Backlog and Done selections.
- [ ] Project create and update accept and return the waiting marks, and a project with none behaves as before.
- [ ] Marking a column that is not a Started column is refused.
- [ ] Re-marking a waiting column as Triage, Backlog or Done clears its waiting mark without error.
- [ ] A mark on a column no longer on the board does not break the project or the dashboard.
- [ ] Covered in `ChartDataBlackBoxTest` or the project API black-box tests for the rules, and in `DashboardPlaywrightTest` for the settings screen.
- [ ] `GLOSSARY.md` terms Waiting column and active column are used in the UI wording.
