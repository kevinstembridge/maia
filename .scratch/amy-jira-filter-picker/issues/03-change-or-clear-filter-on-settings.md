# 03: Change or clear the Jira filter on project settings

**What to build:** A project admin changes or clears the Jira filter of an existing Amy project from the settings page, with the same picker and preview as the create page. Clearing returns the scope to the board alone.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] The update request takes an optional filter id; the settings page no longer edits JQL
- [ ] The settings page uses the same picker and scope-summary preview as create
- [ ] Clearing the filter scopes the project by its board alone
- [ ] Existing board and Start/Done column rules on the settings page are unchanged
- [ ] Black-box tests cover changing and clearing the filter
- [ ] The settings Playwright journey picks and clears a filter
