# 07: Chart data for an Amy project

**What to build:** The backend returns everything the ageing chart needs for one Amy project, derived from Jira, so the browser never sees raw status history. One endpoint pulls the issues in the Amy project's scope (its allowlisted Jira project keys plus optional JQL), reads the status history and the bound board's configuration, and returns a versioned DTO: per issue the key, summary, type, Jira URL, current board column (or none), whether the board filter returns it, the time it first entered its current column, the time it first entered the Start column or a later one, and the time it most recently entered the Done column or a later one; plus the board's column order, the Start and Done columns, the fetch time, and the count of issues whose status maps to no column. Concurrent requests for one Amy project share a single in-flight Jira fetch and nothing is cached afterwards. The allowlist is checked at query time, so removing a Jira project takes its issues out on the next request; a project whose keys are all disallowed gets a clear "no accessible Jira projects" answer. If a stored column no longer exists on the board, the endpoint says so instead of guessing. Until slice 3 adds per-project checks, the endpoint requires `AMY_SYSADMIN`.

**Blocked by:** 04 (Jira client and fake Jira with recorded fixtures), 06 (Create an Amy project)

**Status:** ready-for-agent

- [ ] Through the endpoint and the fake Jira, an issue's current column and first-entry timestamps are correct, including a reopened issue, an issue that skipped in progress, a column holding several statuses (a move between its statuses does not change the first-entry time), and a status mapped to no column (counted, not listed as in a column)
- [ ] Issues outside the Amy project's scope are never returned, and issues the board filter excludes are returned with the board-filter flag false
- [ ] Two simultaneous requests for one Amy project cause one Jira fetch; a request after they finish causes a new one
- [ ] Removing a Jira project from the allowlist removes its issues from the next response; re-adding it restores them; all keys disallowed yields the clear message
- [ ] A missing Start or Done column produces the "board changed, ask a project admin to re-pick the columns" error, not a wrong answer
- [ ] A Jira credential failure produces the single clear error from the Jira client ticket
- [ ] The DTO carries a version field and the raw status transitions are not in it
