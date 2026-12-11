# 02: Chart data carries column visits and waiting marks

**What to build:** The chart-data endpoint returns, for each issue, its column visits as (column, entered, left) intervals, and returns the project's waiting-column marks. The change is additive: the `ChartData` version moves up by one from whatever Lead Time ticket 05 leaves it at, and existing fields are unchanged. Raw status transitions still do not appear in the response. The fake Jira edge board gets a waiting column and dated transitions with known days, so expected values are exact.

**Blocked by:** 01 (the marks must exist), and transitively Lead Time tickets 03-05. Do not assume the version number is 5; read the current one first.

**Status:** ready-for-agent

- [ ] Each issue lists its visits in order, with a still-open visit having no left time.
- [ ] A reopened issue, a bouncing issue and a straight-to-Done issue each produce the expected visits.
- [ ] The waiting marks appear in the response, empty when none are set.
- [ ] The version is one above the pre-change value and older fields are untouched.
- [ ] The response still contains no raw transitions.
- [ ] The fake edge board has a waiting column and exact, dated transitions.
- [ ] Covered in `ChartDataBlackBoxTest`.
