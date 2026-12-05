# 01: Browse and search Jira filters on the create page

**What to build:** On the Amy project create page, a project creator can open a searchable picker of the Jira filters the connected Jira site offers. Each filter shows its name and owner, and the selected filter's JQL is shown read-only. The selection isn't saved yet. The fake Jira serves filters (list with name search, owner, JQL) so this works end to end in tests. See `.scratch/amy-jira-filter-picker/spec.md` and ADR 0013 (filters are listed with the service credential's visibility).

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] The fake Jira serves Jira filters with name search, owner and JQL, and tests can script them
- [ ] The Jira client can list filters (paged, name search) and look one up by id, using the existing credential and error handling
- [ ] A list endpoint returns filters with a name search parameter, available wherever the boards endpoint is
- [ ] The create page shows a searchable filter picker with owner, and the selected filter's JQL read-only
- [ ] An empty list is shown as empty, and a failed Jira call shows the existing "Jira could not be reached" style message
- [ ] A black-box test covers listing and searching through the HTTP API against the fake Jira
