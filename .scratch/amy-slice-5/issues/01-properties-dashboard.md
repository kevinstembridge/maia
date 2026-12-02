# 01: Properties dashboard for the system admin

**What to build:** A system admin sees a "Properties" item in the Admin menu that opens Maia's properties dashboard inside amy: every configured property with its effective value and source, an override that can be set and removed, and each property's history. Names that look like secrets (password, secret, key, token, credential) stay masked everywhere on it, including the history, so the Jira API token, the SendGrid key and the database passwords never show. The menu item appears only for a user holding the Maia properties read authority, and the endpoints behind it refuse anyone without it (the write authority is needed to change or remove an override).

This ticket adds the four Maia authorities for properties and toggles (`MAIA_PROPS_READ`, `MAIA_PROPS_WRITE`, `MAIA_TOGGLES_READ`, `MAIA_TOGGLES_WRITE`) to amy's authorities, so the generated types know them. The seeder now maintains a "system administrators" group on every start: it exists, holds `AMY_SYSADMIN` and the four Maia authorities (adding any that are missing, never removing anything another admin added), and has the seeded admin, found by the configured email address, as a member; the user keeps their own `AMY_SYSADMIN`. An amy deployed before this slice is brought up to date on its next start. The group is linked to no project, so it never counts toward the last-admin rule. The URL rules for the operations API prefix need only a signed-in user and rely on the endpoints' own authority checks, so a user holding only a Maia authority is not blocked by the system-admin catch-all; any endpoint under that prefix without an authority check of its own is protected by an explicit rule requiring the matching Maia authority. The Angular side maps the Maia properties library and its generated types in amy's UI configuration, as the showcase does, and mounts the dashboard on a route inside the signed-in area using amy's page layout.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] The four Maia authorities are in amy's authorities and the generated authority type
- [ ] The seeder ensures on every start the system administrators group, its authorities and the seeded admin's membership, is idempotent, and never removes anything added later; a database created before this slice is upgraded by the next start
- [ ] The seeded group is linked to no project and does not count toward any project's last-admin rule
- [ ] The Admin menu shows "Properties" only to a user holding the properties read authority; the route and the endpoints refuse everyone else, including a user who is not signed in
- [ ] A user with read but not write can view but cannot override or remove a property (refused); with write they can, and the history shows the change
- [ ] The Jira API token, the SendGrid API key and the database passwords are masked in the effective value, the environment value and the history
- [ ] Every endpoint under the operations prefix needs a signed-in user and its Maia authority; no endpoint is left to the system-admin catch-all alone or open
- [ ] Black-box tests: an endpoint-by-user table (seeded admin, an admin with only some Maia authorities, project admin, viewer, user with no group, anonymous), masking, and the seeder upgrading an existing admin; a Playwright test has the seeded admin open the dashboard from the menu and change and remove an override, and a user without the authority sees no item and is refused at the address
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
