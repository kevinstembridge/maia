# Slice 3: access management

**Status:** ready-for-agent

Source of truth: `.scratch/amy/spec.md` (sections 4, 5 and 8) and ADR-0011. This is slice 3 of section 11.1 of that spec. It builds on slices 1 and 2, which are merged.

## Problem Statement

Today only the system admin can use amy at all. A team lead who creates an Amy project cannot open it again unless they are a system admin, and cannot share it: there is no way for the people on their team to be given access, no way to change a project's details, and no way to delete a project. A system admin cannot be sure that one project's access does not leak into another, because a group's authorities currently apply everywhere, not only to the projects the group is linked to. Nothing stops a change from leaving a project with nobody able to manage it.

## Solution

Access to an Amy project comes from the user groups linked to it (ADR-0011). Any signed-in user can create a project, and from then on they and the people in their project's groups use it without being system admins: members of a group with view access can open the dashboard, members of a group with admin access can also open the project's settings. Project settings is a page where a project admin edits the project's details (name, Jira projects, JQL, board, Start and Done columns), manages who has access (groups linked to the project, their members and whether they can view or administer), and can delete the project. Every project endpoint asks one place whether the signed-in user may do the thing, so a person never sees a project they have no group for. The system admin keeps full control, including over groups that span several projects. A change that would leave a project with no administrator is refused wherever it is attempted.

## User Stories

1. As a signed-in user, I want to create an Amy project without being a system admin, so that my team can start using amy without waiting for an administrator.
2. As the creator of a project, I want to be made an administrator of it automatically, so that I can set it up straight away.
3. As a project admin, I want my project to have a group named after it, so that I have somewhere to add my team.
4. As a project member, I want to see my projects on the Projects page, so that I can open them.
5. As a project member, I want to see only the projects my groups are linked to, so that other teams' work stays private.
6. As a user with exactly one project, I want to go straight to it, so that I do not have to pick it.
7. As a user with no projects, I want a friendly page that says so, so that I know it is not a fault.
8. As a user with no projects, I want that page to offer "New project" and tell me to ask a system admin to add me to a group, so that I know my options.
9. As a viewer of a project, I want to open its dashboard and see its charts, so that I can follow the team's flow.
10. As a viewer of a project, I want to refresh its data, so that I can see the latest.
11. As a viewer, I want not to see a "Project settings" item, so that I am not offered things I cannot do.
12. As a viewer, I want a request for the settings, the access lists or any change to be refused, so that I cannot reach them by typing an address.
13. As a user with no group linked to a project, I want the project to look as if it does not exist, so that its existence and contents are not revealed to me.
14. As a user, I want an unknown project and a project I cannot see to be treated identically, so that I cannot probe for project ids.
15. As a project admin, I want a "Project settings" item while I have my project open, so that I can manage it.
16. As a project admin, I want to open the project's settings page from that item, so that I can change its details and its access.
17. As a project admin, I want a link from the settings page back to the dashboard, so that I can return easily.
18. As a project admin, I want the settings page to show the project's details pre-filled in the same form I used to create it, so that editing feels familiar.
19. As a project admin, I want to change the project's name, so that it reflects the team's name for it.
20. As a project admin, I want to change which Jira projects and which JQL the project covers, so that its scope stays right.
21. As a project admin, I want to change the bound board and the Start and Done columns, so that the charts follow how the team's board is set up.
22. As a project admin, I want the live summary of how many issues are in scope to refresh when I change the scope, board or columns, so that I see the effect before saving.
23. As a project admin, I want a banner and a highlighted dropdown when a stored Start or Done column no longer exists on the board, so that I know what to re-pick.
24. As a project admin, I want Jira project keys removed from the allowlist to be listed as "no longer allowed", so that I understand why issues are missing.
25. As a project admin, I want to be refused when I save a board or columns that do not fit together (Done not after Start, a column that is not on the board), so that I cannot break the charts.
26. As a project admin, I want to see the groups linked to my project with their authorities and members, so that I know who can do what.
27. As a project admin, I want to create a new group linked to my project, so that I can give different people different access.
28. As a project admin, I want to choose whether a new group can view or administer, so that I give the right level.
29. As a project admin, I want administer to include view, so that I do not have to give both.
30. As a project admin, I want to add existing users to a group by searching their name or email, so that I can give them access.
31. As a project admin, I want to be unable to create user accounts, so that account creation stays with the system admin.
32. As a project admin, I want to remove a member from a group, so that someone who has left loses access.
33. As a project admin, I want to change a group between view and administer, so that I can promote or demote it.
34. As a project admin, I want to remove a group from my project, so that its members lose access.
35. As a project admin, I want removing a group that is linked only to my project to delete the group, so that no orphan groups pile up.
36. As a project admin, I want groups that are also linked to other projects to be shown read-only with "managed by a system admin", so that I do not change another team's access by accident.
37. As a project admin, I want to be unable to give any group the system admin authority, so that privilege cannot escalate.
38. As a project admin, I want to be refused if my change would leave the project with no administrator group that has a member, so that the project is never orphaned.
39. As a project admin, I want that refusal to say why in plain words, so that I can fix it (for example by adding another admin first).
40. As a project admin, I want to delete the project after a confirmation, so that a project nobody needs can be removed.
41. As a project admin, I want deleting a project to delete the groups linked only to it, so that nothing is left behind.
42. As a project admin, I want groups shared with other projects to survive deleting my project, so that other teams are not affected.
43. As a system admin, I want to open any project's dashboard, so that I can help any team.
44. As a system admin, I want to open any project's settings and edit its details and access, so that I can fix any project.
45. As a system admin, I want to edit groups that are linked to several projects, so that I can manage shared access.
46. As a system admin, I want to be the only one who can give a group the system admin authority, so that it stays under my control.
47. As a system admin, I want to add a user to any group from the Admin screens, so that I can manage groups that no project owns.
48. As a system admin, I want to link any group to any project from the Admin screens, so that I can set up shared groups.
49. As a system admin, I want the last-admin rule to apply to my changes in the Admin screens too, so that I cannot orphan a project by accident.
50. As a system admin, I want a refused change to explain what to do first, so that I am not stuck.
51. As a user, I want my authorities for a project to be the union of those of my groups linked to that project, so that being in several groups only ever adds access.
52. As a user, I want a group's project authorities to apply only to the projects it is linked to, so that access does not leak between projects.
53. As a user, I want my "My permissions" view to list my system authorities and, for each project I can reach, whether I can view or administer it, so that I can see why I can do what I can.
54. As a user whose account is deactivated, I want to be unable to sign in, so that my access ends.
55. As a user who is added to or removed from a group, I want the change to take effect on my next request, so that access is not stale until I sign out.
56. As a project admin, I want the Access section and the dashboard to reflect each other's changes after a reload, so that what I see is what is enforced.
57. As a security reviewer, I want every project endpoint to go through one access check, so that a forgotten check is easy to spot.
58. As a security reviewer, I want the generated administration endpoints to stay system-admin only, so that project admins cannot use them to reach other projects.
59. As a security reviewer, I want a test that lists every project endpoint against every kind of user, so that a new endpoint without a check fails the build.
60. As a developer, I want no hand edits to generated code, so that regeneration stays safe.

## Implementation Decisions

- **Project access service.** One hand-written service answers "what may this user do for this project": it takes the user and the project and returns view, admin (which includes view), both or none. A user's authorities for a project are the union of the authorities of their groups linked to that project. `AMY_SYSADMIN` grants admin on every project. A deactivated user can never reach it, because they cannot sign in.
- **Session authorities.** The authorities the user carries for the whole session stop including the project-scoped ones: `AMY_PROJECT_VIEW` and `AMY_PROJECT_ADMIN` are never granted session-wide, from the user or from any group. Only `AMY_SYSADMIN` (and the Maia authorities slice 5 will use) reach the session, through the user or any of their groups. This corrects today's behaviour, where every group's authorities apply everywhere, and brings the code in line with ADR-0011.
- **Request security.** The catch-all that today demands `AMY_SYSADMIN` for everything under the API stays for the generated administration endpoints. The hand-written project endpoints are listed above it as "signed in" and decide for themselves through the access service. Anonymous callers are refused as before.
- **Who may do what.**
  - Any signed-in user: list their projects, create a project, and the helper calls the creation form uses (allowlisted Jira projects, boards, board columns, scope summary).
  - View (or admin, or system admin): the chart data and refresh.
  - Admin (or system admin): the project's settings, editing its details, every access operation, and deleting it.
  - System admin only: the generated administration endpoints, giving a group `AMY_SYSADMIN`, and changing a group linked to more than one project.
- **Hiding.** A project the user has no group for is treated exactly like one that does not exist (same answer), so existence is never revealed. A user who can view but not administer gets a refusal for admin operations.
- **Projects list.** Returns only the user's accessible projects (all of them for a system admin) and now says for each whether the user may administer it, so the menu knows whether to show "Project settings". A user with none gets the friendly empty page (offering "New project", and the line about asking a system admin for a group). A user with exactly one still goes straight to it.
- **Project settings page.** A new page for one project, reached from a "Project settings" item that appears only while a project is open and the user may administer it. It has a link back to the dashboard and two sections.
  - **Details:** the creation form pre-filled, with the same live scope summary, the "column no longer on the board" banner and highlighted dropdown, the "no longer allowed" list of Jira keys, and a Delete project button with confirmation.
  - **Access:** the groups linked to the project, each with its authority (view or admin) and members. Groups linked only to this project are editable by a project admin: add an existing user (search by name or email, showing only name and email), remove a member, switch view or admin, create a new group linked to this project, remove the group. Groups linked to other projects are read-only with the note "managed by a system admin"; a system admin can edit them.
- **Editing details.** Update runs the same validation as creation (allowlisted keys, board exists, columns exist, Done after Start). Details already stored are shown as stored; changing the board or columns re-runs the live summary before saving.
- **Group authorities.** A project admin can only choose view or admin for a group linked to their project and can never set `AMY_SYSADMIN`; admin implies view, so a group needs only one. Group names are unique; a clash is refused with a clear message.
- **Removing a group.** From a project's Access section, removing a group linked only to that project deletes the group, its memberships and its link. A group linked elsewhere is not removable by a project admin.
- **Deleting a project.** Allowed for a project admin or system admin after confirmation. It removes the project, its links, and the groups linked only to it with their memberships; groups shared with other projects stay and only lose this link. Because the project itself is going, the last-admin rule does not block it (this resolves an ambiguity in the amy spec's wording).
- **Last-admin rule.** A change is refused if it would leave a project without at least one group with `AMY_PROJECT_ADMIN` that has at least one member. It applies to: removing a member from the last admin group, removing or deleting the last admin group, taking admin away from it, unlinking it, and deleting a member's membership through any path. The check lives in one place and is used both by the project settings operations and by the system admin's generated delete and update operations for groups, memberships and links, so it holds on every path. The system admin's generated screens must not be a way round it. How the generated operations are routed through the check is for the ticket to decide; generated code is never edited by hand. The refusal tells the user what to do first, such as adding another administrator.
- **Members who are deactivated.** For now every member counts toward "at least one member", whatever their state. Revisit in slice 4 when deactivation arrives.
- **System admin administration.** The Admin screens for group memberships and project links gain a create page, so a system admin can add any user to any group and link any group to any project. Together with the existing User groups screens this covers groups no project owns. The user list and user creation arrive in slice 4.
- **"My permissions".** The existing dialog shows the user's system authorities and, for each project they can reach, whether they can view or administer it.
- **Front-end guards.** Project routes now need only a signed-in user, not an amy authority; the Admin routes stay system-admin only. The settings route shows the same "no access" page as the dashboard when the user may not administer the project.
- **Data.** No new tables. Links and memberships exist already; uniqueness of group names is checked in the service and by the existing duplicate handling.
- **Not changed.** The chart data, charts and Jira client; the allowlist screens; login.

## Testing Decisions

- **What a good test is.** It drives external behaviour only, by calling endpoints as a given kind of user or by signing in and using the screens. It never asserts on internal classes, and it checks both what is allowed and what is refused.
- **Seams (confirmed with the user, no new seam).** (1) Black-box HTTP tests with MockMvcTester for the authority rules; (2) Playwright journeys on the full app; (3) the fake Jira. The project access service is tested through the endpoints, not directly.
- **Users in tests.** A small set of personas created through the repositories, as the existing Playwright tests already do: system admin, project admin of project one, viewer of project one, admin of project two, a user with no group, and a deactivated user.
- **The enforcement table.** One table-driven black-box test lists every hand-written project endpoint against every persona and the expected answer, so adding an endpoint without a check shows up. Includes: no group sees the project as not found, viewer refused on admin operations, anonymous refused, deactivated user unable to sign in.
- **Black-box tests (rules).**
  - Authorities for a project are the union across linked groups and do not leak: a user in an admin group linked to project one is a viewer of nothing in project two.
  - Session authorities do not include the project-scoped ones.
  - Any signed-in user can create a project and becomes its admin; the creator's group is created and linked.
  - A project admin can edit details, create and remove groups, add and remove members, switch authority; cannot set `AMY_SYSADMIN`, cannot touch a group linked to another project, cannot create users.
  - The last-admin rule: refused on each path (remove last member, remove or delete last admin group, demote it, unlink it), through the settings operations and through the system admin's generated delete and update operations; allowed when another admin group with a member exists.
  - Deleting a project removes exclusive groups and keeps shared ones.
  - Duplicate group names are refused.
  - A membership change takes effect on the user's next request.
- **Playwright tests.**
  - Journey: a project admin who is not a system admin signs in, creates a project, opens its settings, adds a viewer to a group, edits a detail; the viewer signs in and sees the dashboard but no "Project settings" item; a user with no group sees the friendly empty page.
  - The last-admin refusal and its explanation are shown on the Access section.
  - Delete project with confirmation.
  - A system admin can edit a shared group and add a membership and a link from the Admin screens.
  - The existing slice 1 and slice 2 journeys still pass.
- **Existing tests.** The tests that assume admin-only project endpoints ("a user without the system admin authority is refused" for project creation and chart data) change to match the new rules. The allowlist and generated-endpoint refusal tests stay.
- **Prior art.** The slice 1 and 2 black-box and Playwright tests, the seeded-user helper used by the dashboard Playwright test for the "no access" case, and the generated-endpoint refusal tests in the allowlist tests.

## Out of Scope

- Invites, set-password, forgot-password, resend and revoke, deactivation and the Users screen (slice 4). Until then users are created through the repositories in tests and by the seed.
- The Props and toggles dashboards and the seeded system admin group holding their authorities (slice 5).
- Per-user Jira credentials; any change to how amy talks to Jira.
- Audit trails and notifications about access changes.
- Transferring ownership as a separate action (adding another admin and removing yourself covers it).
- Counting only active members toward the last-admin rule (slice 4).

## Further Notes

- Planned tickets (each a vertical slice, to be cut with `/to-tickets`): (1) the project access service, project-scoped authorities and the enforcement table, with the Projects page for non-admins; (2) project settings page with Details edit and delete; (3) the Access section for project admins; (4) the last-admin rule across settings and the generated administration operations, plus the create pages for memberships and links.
- Assumptions to confirm: deleting a project deletes the groups linked only to it; removing an exclusive group deletes it; the last-admin rule is not applied when the project itself is deleted; a user's membership changes take effect on their next request (authorities are read per request, not cached in the session).
- The amy spec's wording "Delete project ... refused if it would break the last-admin rule" is read as applying to group and membership changes, not to deleting the project.
