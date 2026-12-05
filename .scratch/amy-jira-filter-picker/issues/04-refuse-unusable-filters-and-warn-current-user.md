# 04: Refuse unusable filters and warn about `currentUser()`

**What to build:** A filter that can't be run as a project scope can't be saved, and the user sees why. A filter that uses `currentUser()` shows a visible warning (it resolves to amy's Jira account, not the person using amy) but can still be saved.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] A filter that fails its scope-summary preview (not found, invalid, unbounded, or a Jira error) is refused on preview and on save, with Jira's message shown
- [ ] The scope summary response flags a filter whose JQL uses `currentUser()`, and the picker shows a warning that doesn't block saving
- [ ] The fake Jira can script invalid, unbounded and `currentUser()` filters
- [ ] Black-box tests cover refusal and the flag
