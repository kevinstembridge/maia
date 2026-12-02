# 06: Create an Amy project

**What to build:** A signed-in user creates an Amy project on one page whose sections unlock in order: a name; Jira projects (a multi-select limited to the allowlist) with an optional JQL; the bound board (the boards in the chosen Jira projects, fetched from Jira); and the Start and Done columns (dropdowns from the board's columns, leaving out columns that have no statuses, Start defaulting to "In Progress" when the board has one). A live summary beside the form shows how many issues are in scope and how many of them the board returns. Saving creates the Amy project, an admin group named after it carrying `AMY_PROJECT_ADMIN`, the creator as its first member, and the link between them, then takes the creator to the project's dashboard route. If the allowlist is empty, New project is disabled with an explanation and, for a system admin, a link to the allowlist screen. The Projects list shows the user's projects, and a user with exactly one project goes straight to it; a user with none sees a friendly page with a New project button.

**Blocked by:** 04 (Jira client and fake Jira with recorded fixtures), 05 (System admin manages the Jira project allowlist)

**Status:** ready-for-agent

- [ ] Only allowlisted Jira projects can be chosen, and a request naming any other key is refused by the server
- [ ] The board list, the column list (status-less columns omitted) and the scope summary come from Jira, through the fake Jira in tests
- [ ] Saving stores the name, Jira project keys, optional JQL, board id, and Start and Done columns by name, and creates the admin group, membership and link
- [ ] The Projects list shows the user's projects; one project means direct entry; none shows the friendly page; an empty allowlist disables New project with the explanation
- [ ] A failure from Jira while building the form shows a clear message and does not save anything
- [ ] Black-box tests cover the endpoints; a Playwright journey creates an Amy project against the fake Jira
