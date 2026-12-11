# 02: Fake Jira boards gain Triage and Backlog columns

**What to build:** the fake Jira test sites' boards read, left to right, Triage, Backlog columns, Started columns, Done, with Done the last column that has statuses. Issue histories are extended so some issues entered a Backlog column, some skipped it, and some skipped every Started column. Behaviour is unchanged: today's Start-and-Done projects and every existing scenario still pass. This gives the later tickets realistic data to test the roles and Lead time.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] Every site and fixture the tests use has Triage, at least one Backlog column, at least one Started column and Done last
- [ ] At least one board has two parallel Backlog columns, as the `LA board` does with Feature Backlog and Tech Backlog
- [ ] Issue histories cover: entered a Backlog column; never entered one; skipped every Started column; reopened after Done
- [ ] Columns with no statuses remain on at least one board, to keep covering that case
- [ ] All existing black-box and Playwright tests pass unchanged against the new boards

