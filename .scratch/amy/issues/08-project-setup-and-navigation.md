Type: grilling
Status: resolved
Blocked by:

# Amy project setup and navigation

## Question

Decide the screens and flow around Amy projects, which no earlier ticket covered. Cover:

- How a user creates an Amy project: which fields they fill in, how they pick Jira projects from the allowlist, how they find and choose a board (the Jira board list), how the start column and Done column are picked from that board's columns, and the optional JQL.
- How a user lists and picks one of the Amy projects they can access, and how they switch between the ageing chart and the cycle time chart (and where those controls and the refresh button sit).
- Where a project admin edits project settings and manages the groups linked to their project, versus the generated sysadmin screens.
- The menu structure for a user with only viewer access, a project admin, and a system admin (including the Props and toggles dashboards).
- What a user with no accessible Amy projects sees, and what happens to the creator right after creating a project.

## Answer

- **Create project:** one page, not a wizard, with sections that unlock in order: name; Jira projects (multi-select limited to the allowlist) plus an optional JQL; the board (a list of boards in the chosen Jira projects, fetched from Jira's Agile API); the start and Done columns (dropdowns from the board's columns, columns with no statuses left out, start defaulting to "In Progress" if there is one). A live summary beside the form shows how many issues are in scope and how many the board returns. On save the creator lands on the project's dashboard, whose first load is the first Jira fetch. Any signed-in user can create a project.
- **Projects list:** a "Projects" menu item opens the Amy projects the user can access (name and Jira project keys) with a "New project" button. A user with exactly one project goes straight to it after login.
- **Project page (superseded by the first slice ticket):** the project page is a dashboard with no tabs, stacking chart cards (two columns on a large viewport), each with its own filters and excluded counts. A header holds the project name and a project switcher, the "as of" time and the refresh button. Switching projects reuses the stored data. Project settings are a separate page, not a tab.
- **Project settings page, Details:** the creation form, pre-filled. A banner and a highlighted dropdown appear if a stored column no longer exists in Jira. Jira keys removed from the allowlist are listed with a "no longer allowed" flag. A Delete project button with a confirmation, refused if it would break the last-admin rule.
- **Project settings page, Access:** the groups linked to this project, each with its authorities (view or admin) and members. Groups linked only to this project are editable (add or remove members from existing users, change view or admin, create a new group, unlink). Groups shared with other projects are read-only with a "managed by a system admin" note. The last-admin rule blocks any change that would leave the project without an admin group with a member.
- **Menus:** everyone signed in sees Projects, plus a user menu with the current user, sign out and "My permissions" (see `docs/superpowers/specs/2026-06-04-user-icon-menu-design.md`). System admins also see an Admin section with Users, User groups, Group memberships, Project links, the Jira project allowlist, Props and Feature toggles, mostly generated screens. Project admins and viewers never see the Admin section.
- **Empty states:** a user with no accessible project sees a friendly page with a "New project" button and "or ask a system admin to add you to a group that has access". If the allowlist is empty, "New project" is disabled with an explanation, and a system admin sees a link to the allowlist screen. Invited users who haven't set a password can't sign in, so they never reach these screens.
