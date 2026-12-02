# 03: Project settings: manage who has access

**What to build:** The project settings page gets an Access section where a project admin manages who can use the project. It lists the groups linked to the project, each with its authority (view or administer; administer includes view) and its members. For a group linked only to this project the project admin can add an existing user (found by searching name or email, which shows only name and email), remove a member, switch the group between view and administer, create a new group linked to this project and remove a group. Removing a group linked only to this project deletes it with its memberships and link. A group linked to other projects is shown read-only with "managed by a system admin"; a system admin can edit it. A project admin can never give a group `AMY_SYSADMIN` and cannot create user accounts. Group names are unique; a clash is refused with a clear message.

This ticket builds the last-admin rule as a single shared check: a change is refused if it would leave the project without at least one group with `AMY_PROJECT_ADMIN` that has at least one member. It applies to every operation in this section (removing the last member of the last admin group, removing the last admin group, demoting it) and explains in plain words what to do first, such as adding another administrator. Every member counts toward the rule whatever their account state; slice 4 revisits that.

**Blocked by:** 02: Project settings: edit details and delete the project.

**Status:** ready-for-agent

- [ ] The Access section lists the groups linked to the project with their authority and members; viewers and users with no group cannot reach it or its endpoints
- [ ] A project admin can create a group linked to the project as view or administer, add an existing user found by name or email search, remove a member, switch view or administer, and remove an exclusive group (which deletes the group, its memberships and its link)
- [ ] The user search returns only name and email and only to users who may administer a project
- [ ] A group linked to more than one project is read-only for a project admin with the note "managed by a system admin", and refused if edited by one; a system admin can edit it
- [ ] A project admin cannot grant `AMY_SYSADMIN` and cannot create users; both are refused
- [ ] A duplicate group name is refused with a clear message
- [ ] The last-admin rule is one shared check; each operation that would leave the project without an admin group that has a member is refused with an explanation, and allowed when another admin group with a member exists
- [ ] Changes show on the dashboard access (a removed member loses access on their next request)
- [ ] Black-box tests cover each operation for each kind of user and each last-admin case; Playwright tests cover a project admin who is not a system admin adding a viewer, the viewer then seeing the dashboard but no "Project settings" item, and the last-admin refusal message
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
