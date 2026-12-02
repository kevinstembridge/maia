# 04: System admin administration and the last-admin rule on every path

**What to build:** A system admin can manage access from the Admin screens, and the last-admin rule holds there too, so those screens are not a way round it. The Admin screens for group memberships and project links gain a create page, so a system admin can add any user to any group and link any group to any project. This covers groups that no project owns, and shared groups. The system admin's generated delete and update operations for groups, memberships and links go through the same shared last-admin check that ticket 03 built, so deleting a membership, unlinking a group, deleting a group or taking `AMY_PROJECT_ADMIN` away from the last admin group of a project is refused with an explanation of what to do first. Generated code is never edited by hand, and how the generated operations are routed through the check is decided in this ticket (for example by replacing them with hand-written endpoints that the Admin screens call, or by a hook the generator supports). Only a system admin can give a group `AMY_SYSADMIN`.

**Blocked by:** 03: Project settings: manage who has access.

**Status:** ready-for-agent

- [ ] The Admin group memberships and project links screens each have a create page; a system admin can add a user to any group and link any group to any project
- [ ] Deleting a membership, deleting or unlinking a group's project link, deleting a group, or removing `AMY_PROJECT_ADMIN` from a group is refused if it would leave a project without an admin group that has a member, whichever path is used (the project settings page or the Admin screens), with an explanation
- [ ] The same operations are allowed when another admin group with a member exists
- [ ] Only a system admin can give a group `AMY_SYSADMIN`; a project admin cannot, through any path
- [ ] The generated administration endpoints are still refused to users who are not system admins
- [ ] A system admin can edit a group linked to several projects from the project settings page
- [ ] Black-box tests check the last-admin rule through each Admin-screen operation as a system admin and the refusal for everyone else; a Playwright test has a system admin add a membership and a link from the Admin screens and meet a last-admin refusal
- [ ] No generated file is edited by hand and the build's regeneration leaves a clean working tree
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
