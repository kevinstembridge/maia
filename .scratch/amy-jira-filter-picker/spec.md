Status: ready-for-agent

# Amy: choose a Jira filter when creating an Amy project

## Problem Statement

When someone creates an Amy project they have to type JQL by hand to say which issues belong to it. They can't see which saved Jira filters already exist, so they copy a query out of Jira, retype it and hope it matches what their team already uses. The query then drifts from the filter it came from: when the team changes the filter in Jira, the Amy project keeps the old copy. A typo is only noticed once the counts look wrong.

The board half of the story already works. The creator picks a Bound board from the Jira boards and the ageing chart plots issues the board returns. The missing piece is choosing the scope from the filters that already exist in Jira.

## Solution

Creating (or editing) an Amy project shows the **Jira filters** the connected Jira site offers, searchable by name, with each filter's owner and JQL visible. The project admin picks one as the project's scope, or picks none, in which case the Bound board is the scope as it is today. The free-text JQL box is removed.

The Amy project remembers which filter was chosen (not a copy of its JQL), so edits to the filter in Jira apply on the next refresh. The existing scope summary previews how many issues the filter scopes and how many of those the Bound board returns, before anything is saved. A filter that fails the preview can't be saved. A filter that uses `currentUser()` shows a warning, because it would resolve to amy's Jira account rather than to the person using amy. If a chosen filter is later deleted or unshared, the project says so and asks a project admin to re-pick, instead of guessing.

The board choice is unchanged: it is still required, and the ageing chart still plots the issues that are both in the project's scope and returned by the board (ADR 0010).

## User Stories

1. As a project creator, I want to see the Jira filters available to amy when I create an Amy project, so that I can reuse a query my team already maintains instead of retyping it.
2. As a project creator, I want to search the filter list by name, so that I can find one among many.
3. As a project creator, I want each filter to show its owner, so that I can tell apart filters with similar names.
4. As a project creator, I want to see the JQL of the filter I've selected, read-only, so that I know exactly which issues it will scope.
5. As a project creator, I want the filter to be optional, so that I can scope a project with just its board.
6. As a project creator, I want to see how many issues the chosen filter scopes and how many of them the Bound board returns, so that I can spot a wrong filter or board before saving.
7. As a project creator, I want the preview to refresh when I change the filter or the board, so that the counts always match what I've chosen.
8. As a project creator, I want to pick a Kanban board from the boards in Jira, so that the ageing chart has a backing set.
9. As a project creator, I want the ageing chart to plot only issues that are in my filter's scope and that the board returns, so that the chart reflects both what my team cares about and what the board shows.
10. As a project creator, I want to choose the Start and Done columns from the board's columns, so that workflow stages follow from the board as they do today.
11. As a project creator, I want a filter that fails to run to be refused with Jira's error message, so that I never save a project that can't load its issues.
12. As a project creator, I want a warning when the filter uses `currentUser()`, so that I understand it will scope to amy's Jira account's issues, not mine.
13. As a project creator, I want to still be allowed to save a filter that has the `currentUser()` warning, so that the warning informs me without blocking a deliberate choice.
14. As a project creator, I want an unbounded or invalid filter to be refused with a clear message, so that I can pick another.
15. As a project creator, I want the save button disabled until a name, a board and the Start and Done columns are chosen, so that I can't save a half-filled project.
16. As a project admin, I want to change the Jira filter on an existing Amy project from the settings page, so that I can follow my team when its query changes.
17. As a project admin, I want to clear the Jira filter on the settings page, so that the project goes back to being scoped by its board alone.
18. As a project admin, I want the settings page to use the same picker and preview as the create page, so that I only learn one interface.
19. As a project admin, I want edits to a Jira filter made in Jira to apply to my Amy project on the next refresh, so that the project follows the team's query without my intervention.
20. As a project member, I want a refresh to always use the filter's current JQL, so that the charts match what the filter shows in Jira now.
21. As a project member, I want a clear message when the project's filter has been deleted or unshared in Jira, so that I know why the charts don't load and who can fix it.
22. As a project member, I want that message to tell me to ask a project admin to re-pick the filter, so that I know my next step.
23. As a project admin, I want to re-pick a filter for a project whose filter has gone, so that I can restore its charts.
24. As a project admin, I want amy never to guess a replacement for a missing filter, so that a project never silently shows the wrong issues.
25. As a system admin, I want existing Amy projects with typed JQL to keep working after the change, so that no team loses its charts.
26. As a system admin, I want the stored JQL on existing projects to be dropped by a migration, so that those projects are scoped by their board alone, with no hidden second way to scope a project.
27. As a system admin, I want a failed Jira call while listing filters to show a clear "Jira could not be reached" message, so that I can tell an outage from an empty list.
28. As a project creator, I want an empty filter list to be shown as such, so that I can tell there are no filters to choose from rather than a loading failure.
29. As a project creator, I want amy to remove any `ORDER BY` from a filter's JQL, so that sorting in the filter never breaks the scope.
30. As a maintainer, I want the glossary to name the **Jira filter** and the **Board filter** separately, so that a board's own filter is never confused with the filter chosen for an Amy project.
31. As a maintainer, I want the fact that filters are listed by the service credential's visibility recorded in an ADR, so that the gap in per-user permissions is a known, deliberate decision.

## Implementation Decisions

- **Domain language.** *Jira filter* is a saved, named JQL query in the connected Jira site; *Board filter* is the filter that defines a board's issues and belongs to the Bound board. The Amy project definition changes from "optional JQL" to "optional Jira filter". `GLOSSARY.md` already reflects this.
- **Jira client.** Gains read access to saved filters: a searchable list (name search, paged, with owner and JQL) and a lookup of one filter by id returning its current JQL. Both use the existing single service credential and the existing error handling for credential and request failures.
- **Amy project service and API.**
  - A new read endpoint lists Jira filters, with a name search parameter. It is available wherever the boards endpoint is.
  - The scope summary request takes an optional Jira filter id in place of free-text JQL, still with an optional board id. It resolves the filter's JQL from Jira, strips `ORDER BY`, and returns the counts as today. When no filter is given, the board is the scope.
  - The scope summary response also tells the client whether the filter's JQL uses `currentUser()`, so the UI can warn.
  - Create and update requests take an optional Jira filter id instead of JQL. Saving validates the filter by running it; a filter that cannot be run (not found, invalid, unbounded, or a Jira error) is refused with Jira's message as a 400-level problem.
  - The Amy project details return the filter id and its current name, owner and JQL (each null when Jira cannot show it), so the settings page can show the selection. The project list and the create or update response carry only the filter id: the list needs no live Jira lookup per project.
- **Persistence.** The Amy project stores the Jira filter id as an optional field. The stored JQL field is removed. A migration drops existing JQL values, so existing projects fall back to the board as their scope. The spec lives in the amy spec module and generated layers are regenerated (never hand-edited).
- **Chart data pull.** When a project has a filter, each pull reads the filter's current JQL from Jira, then searches as before. If the filter is no longer found or visible to the service credential, the pull fails with a distinct "filter changed" condition, mapped to a conflict response in the same way as the existing board-changed condition. amy never falls back to the board or to a stored copy.
- **UI.** On the create and settings pages a searchable filter picker replaces the JQL text box. It shows each filter's owner and, for the selected one, its JQL read-only, plus the `currentUser()` warning when it applies. The scope-summary preview refreshes on a filter or board change. The project dashboard shows a "filter changed, ask a project admin to re-pick" message when the filter is gone, alongside the existing "board changed" message. The board picker, the Start and Done column rules and the ageing and cycle time charts are unchanged.
- **Board behaviour is unchanged** (ADR 0010): a board is required, columns define workflow stages, and the ageing chart plots issues in the project's scope that the board also returns.
- **Listing visibility.** The filter list reflects what the service credential can see, not what each Amy user can see in Jira. This is deliberate and deferred, and is recorded in ADR 0013.
- **Fake Jira.** Gains filters: listing with name search, lookup by id, owner, and a way for tests to script a filter that is deleted, unshared, invalid, unbounded or uses `currentUser()`. It serves the existing sites' boards as before.

## Testing Decisions

- **What makes a good test here:** it drives the public HTTP API (or the real browser for the UI) against the fake Jira and asserts on observable behaviour: responses, saved project state, and what the charts return. It doesn't assert on how the service or client is structured internally.
- **Main seam:** the existing HTTP black-box tests with the fake Jira. They cover:
  - the filter list, its name search and its owner field;
  - the scope summary with a filter (counts, board intersection, `currentUser()` flag);
  - create and update with a filter id, and with none;
  - refusal of a filter that fails to run;
  - chart data following a filter's edited JQL on the next pull;
  - the "filter changed" conflict when a filter is deleted or unshared;
  - existing projects scoped by their board alone after the migration.
- **Browser seam:** the existing Playwright create and settings tests are updated to pick a filter in place of typing JQL, with one journey each. No separate unit tests for the UI logic.
- **Not adding:** low-level client tests for the new filter calls; the black-box seam exercises them through the fake.
- **Prior art:** the existing project creation, project settings, chart data and Jira health black-box tests, and the existing create and settings Playwright tests, all of which use the fake Jira and scripted responses.

## Out of Scope

- Per-user Jira permissions: listing only the filters the signed-in user may view in Jira. Deferred; see ADR 0013.
- Creating, editing or deleting Jira filters from amy.
- Typing or editing free-text JQL on an Amy project.
- Changes to the Bound board choice, the Start and Done columns, workflow stages, or the ageing and cycle time charts.
- Incremental refresh or caching of filter results (ADR 0009 still applies).
- Automatically matching existing typed JQL to a Jira filter.

## Further Notes

- ADR 0013 records that filters are listed with the service credential's visibility, and the consequences for access and for `currentUser()`.
- ADRs 0009 (on-demand pulls) and 0010 (board columns define workflow stages) still hold. The filter id is resolved on every pull, consistent with 0009.
- If the Jira credential used by amy loses access to a filter, projects using it show the "filter changed" message until a project admin re-picks one.
