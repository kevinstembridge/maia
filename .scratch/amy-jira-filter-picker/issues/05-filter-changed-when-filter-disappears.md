# 05: "Filter changed" when a project's filter disappears

**What to build:** When a project's Jira filter has been deleted or unshared in Jira, the project says so and asks a project admin to re-pick, instead of guessing. A project admin can re-pick from the settings page and the charts return. amy never falls back to the board or a stored copy.

**Blocked by:** 03

**Status:** ready-for-agent

- [ ] A chart-data pull for a project whose filter is gone fails with a distinct conflict, mapped like the existing board-changed condition
- [ ] The project dashboard shows "filter changed, ask a project admin to re-pick" next to the existing board-changed message
- [ ] A project admin re-picks a filter on the settings page and the charts load again
- [ ] The fake Jira can script a deleted or unshared filter
- [ ] A black-box test covers the conflict and the recovery; a Playwright journey covers the message and the re-pick
