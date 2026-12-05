# 02: Create an Amy project scoped by a Jira filter

**What to build:** A project creator picks a Jira filter (optional) and a board, sees how many issues the filter scopes and how many of them the board returns, and saves. The project remembers the filter id, not a copy of its JQL, so every chart-data pull uses the filter's current JQL. With no filter the board is the scope. The free-text JQL box leaves the create page. The board rules (ADR 0010) are unchanged.

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] The Amy project stores an optional Jira filter id (spec change, generated layers regenerated, a migration adding the column; the old JQL field stays until ticket 06)
- [ ] The scope summary and create requests take a filter id instead of JQL; the filter's JQL is read from Jira with `ORDER BY` removed
- [ ] Project details return the filter id and its current name, owner and JQL; summaries return the filter id only
- [ ] Each chart-data pull reads the filter's current JQL, so an edit to the filter in Jira shows on the next refresh
- [ ] The create page has no JQL text box; the preview refreshes when the filter or the board changes
- [ ] Creating with no filter scopes by the board alone
- [ ] Black-box tests cover create with and without a filter, the preview counts, and chart data following an edited filter
- [ ] The create Playwright journey picks a filter instead of typing JQL
