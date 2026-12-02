# 02: Project settings: edit details and delete the project

**What to build:** A project admin (or a system admin) can open a "Project settings" page for a project and change how it is set up. A "Project settings" menu item appears only while a project is open and the user may administer it, and opens the settings page, which has a link back to the dashboard. The page's Details section is the creation form pre-filled with the stored values, with the same live summary of how many issues are in scope, a banner and highlighted dropdown when a stored Start or Done column no longer exists on the board, and the Jira keys that have left the allowlist listed as "no longer allowed". Saving runs the same validation as creation (allowlisted keys, the board exists, the columns exist, Done after Start); changing the scope, board or columns re-runs the live summary before saving. A Delete project button, after a confirmation, deletes the project, its links, and the groups linked only to it with their memberships; groups shared with other projects stay and only lose this link. A user who may not administer the project gets the same "no access" page as the dashboard. Other users' access to the dashboard is unaffected.

**Blocked by:** 01: Project access service and project-scoped access.

**Status:** ready-for-agent

- [ ] The "Project settings" menu item shows only while a project is open and the user may administer it; viewers never see it
- [ ] The settings page and its endpoints require admin or system admin; a viewer, a user with no group and an unknown id are refused through the access service
- [ ] The Details form is pre-filled with the stored name, Jira projects, JQL, board, Start and Done columns, and shows the live issue-count summary
- [ ] Changing the name, Jira projects, JQL, board or columns and saving updates the project, and the dashboard reflects it
- [ ] A stored column that is gone from the board shows the banner and highlighted dropdown; keys removed from the allowlist are listed as no longer allowed
- [ ] Invalid changes (a key off the allowlist, a missing board or column, Done not after Start) are refused with a clear message
- [ ] A duplicate project name is refused as it is on creation
- [ ] Delete project asks for confirmation, then removes the project, its links, the groups linked only to it and their memberships; groups shared with other projects remain
- [ ] Black-box tests cover who may read, update and delete; Playwright tests cover editing details and deleting a project as a project admin who is not a system admin
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
