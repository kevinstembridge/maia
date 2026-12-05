# 06: Drop the legacy typed JQL

**What to build:** Existing Amy projects with hand-typed JQL lose it and are scoped by their board alone (decided: no legacy read-only mode). The JQL field is removed everywhere, so a Jira filter is the only way to scope a project beyond its board.

**Blocked by:** 03

**Status:** ready-for-agent

- [ ] A migration drops the stored JQL values and column
- [ ] The JQL field is removed from the spec and from the API requests and responses; generated layers regenerated
- [ ] Test code and fixtures that referenced typed JQL are updated
- [ ] A black-box test shows a project that had JQL is now scoped by its board alone
- [ ] The full build passes
