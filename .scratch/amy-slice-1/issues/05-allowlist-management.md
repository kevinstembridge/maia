# 05: System admin manages the Jira project allowlist

**What to build:** A system admin approves which Jira projects amy may expose. From an Admin menu section they open a grid of the allowlist, add a Jira project key, edit and remove entries, and every change is recorded in history. This ticket also generates the other entities the next tickets need: User group, User group membership, Amy project and Group-to-project link (all with history and surrogate keys), with sysadmin screens for groups, memberships and links, all gated by `AMY_SYSADMIN` and shown only to users holding it. The authorities come from the user's own and their groups' authorities, as in the showcase.

**Blocked by:** 02 (User entity, login and seeded system admin), 03 (amy Angular shell with login)

**Status:** ready-for-agent

- [ ] The Admin menu section is visible to a user with `AMY_SYSADMIN` and hidden from one without it; its endpoints refuse users without the authority
- [ ] A system admin can add, edit and remove an allowlist entry in the generated screens, and history records each change
- [ ] A duplicate Jira project key is rejected with a clear message
- [ ] The group, membership and link entities exist with history and have generated sysadmin screens
- [ ] Black-box tests cover the authority checks; a Playwright journey signs in, adds an allowlist entry and sees it in the grid
