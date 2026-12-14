# 01: Mark waiting columns on a project

**What to build:** The project admin can mark Started columns as waiting columns on the existing project settings screen, and the marks persist through the project create and update APIs. Marking is optional. Only Started columns can be chosen. Re-marking a column as the Triage, Backlog or Done column silently clears its waiting mark. A mark on a column that has left the board stays stored and has no effect. Marks are not versioned.

**Blocked by:** None (can start immediately). Lead Time tickets 01-05 are merged (tip 16d668b44 when checked). Project roles are now stored as a Triage column, a list of Backlog columns and a Done column; the Start column is gone. Build on those. That session may make small follow-up fixes after its code review, so check for new commits before starting.

**Status:** ready-for-agent

- [ ] The settings screen offers a multi-select limited to Started columns, beside the Triage, Backlog and Done selections.
- [ ] Project create and update accept and return the waiting marks, and a project with none behaves as before.
- [ ] Marking a column that is not a Started column is refused.
- [ ] Re-marking a waiting column as Triage, Backlog or Done clears its waiting mark without error.
- [ ] A mark on a column no longer on the board does not break the project or the dashboard.
- [ ] Covered in `ChartDataBlackBoxTest` or the project API black-box tests for the rules, and in `DashboardPlaywrightTest` for the settings screen (deleted in commit 15d001ec2; no Playwright test covers this now).
- [ ] `GLOSSARY.md` terms Waiting column and active column are used in the UI wording.
