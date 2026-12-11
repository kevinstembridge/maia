# 02: Chart data carries column visits and waiting marks

**What to build:** The chart-data endpoint returns, for each issue, its column visits as (column, entered, left) intervals, and returns the project's waiting-column marks. The change is additive: the `ChartData` version moves from 5 to 6 (Lead Time did not bump it), and existing fields are unchanged. Per-issue fields already there include the entered-Backlog, entered-Started-or-Done and entered-Done times and the created time; top-level fields include the Triage column, Backlog columns, missing Backlog columns and the Done column. Raw status transitions still do not appear in the response. The fake Jira edge board gets a waiting column and dated transitions with known days, so expected values are exact.

**Blocked by:** 01 (the marks must exist). Confirm the current version is 5 before bumping to 6.

**Status:** ready-for-agent

- [ ] Each issue lists its visits in order, with a still-open visit having no left time.
- [ ] A reopened issue, a bouncing issue and a straight-to-Done issue each produce the expected visits.
- [ ] The waiting marks appear in the response, empty when none are set.
- [ ] The version is 6 and older fields are untouched.
- [ ] The chart data cache (`ProjectDataStore`) discards stored data older than the version readers rely on. It currently discards anything older than 5, so raise that to 6 so cached v5 data without column visits is never served.
- [ ] The response still contains no raw transitions.
- [ ] A fake Jira site has a waiting column and exact, dated transitions: either extend the `LT` site (Triage, Feature/Tech Backlog, In Progress, In Review, Parking, Done; issues LT-1..LT-7) or the edge board, whichever keeps existing tests unchanged.
- [ ] Covered in `ChartDataBlackBoxTest`.
