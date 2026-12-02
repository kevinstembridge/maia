Type: grilling
Status: resolved
Blocked by:

# Backend persistence and data model

## Question

The backend persists nothing about Jira issues, but it does need to store amy's own data. Decide the entities and their relationships: Amy project (name, Jira scope, optional JQL), the bound board with its start column and Done column (there is no per-status mapping), project membership and Project role, the Jira project allowlist, and amy user accounts. Also decide how users get accounts (self-signup, admin-created, SSO), what the system admin can do beyond maintaining the allowlist (see all Amy projects? manage users?), and what happens to an Amy project whose Jira project is later removed from the allowlist. Honour the generator rule that history entities need a surrogate primary key.

## Answer

- **Accounts:** no self-signup. The system admin creates each account by email; the new user gets an invite link and sets their own password. The first system admin is seeded at deployment. Maia has no registration, verification or password-reset flow today, so the invite and set-password flow is new work. Login is a session cookie.
- **User entity:** amy has its own small user entity (email, name, password, lifecycle state). The showcase's party, org and org-role model is not reused. Users are never deleted; the system admin deactivates them.
- **User groups and authorities:** the user group concept is kept. A user group carries a set of authorities (for example `AMY_PROJECT_VIEW`, `AMY_PROJECT_ADMIN`) and is linked to zero or more Amy projects. There are no project roles. A user's authorities for a project are the union of the authorities of their groups linked to that project; a group's authorities do not apply to projects it isn't linked to. `AMY_SYSADMIN` applies everywhere and is held through the user or a group. A user with no linked group can't see the project at all.
- **Creating a project:** amy auto-creates a group named after the project (for example "<project> admins"), makes the creator its first member, gives it `AMY_PROJECT_ADMIN` and links it to the project.
- **Who manages what:** the system admin creates users, maintains the Jira project allowlist and can edit any group. Only the system admin can give a group `AMY_SYSADMIN`. A project admin can create groups linked to their project, add existing users to them, and edit members and authorities of groups linked only to their project. Groups linked to several projects are system-admin-only. A project must always keep at least one `AMY_PROJECT_ADMIN` group with at least one member.
- **Amy project entity:** name, created-by and timestamps, Jira project keys (from the allowlist), optional JQL, bound board id, start column and Done column. Columns are stored by name because Jira gives board columns no stable id. A renamed or removed column makes the charts show a "board changed, ask a project admin to re-pick the columns" message until it is fixed.
- **Scope limit:** the Amy project's scope (allowlisted keys plus JQL) bounds every chart. The ageing chart plots issues that are inside the scope and also returned by the board filter. Issues outside the scope are dropped without any count.
- **Allowlist changes:** the allowlist is checked at query time. A removed key stays stored but is flagged "no longer allowed", its issues vanish from charts on the next load or refresh, and re-adding the key restores it. If all of a project's keys are disallowed the charts show "no accessible Jira projects". Nothing is deleted automatically.
- **History and deletion:** Amy project, user group, group membership, group-to-project link, allowlist entries and user get history (surrogate primary keys). Users are deactivated, never deleted. Other entities can be hard-deleted, but deleting a group or link that would leave a project without an admin group with a member is refused.

Left open for later: invite token storage and expiry details, and the other persistence the user said will come later (see the map's fog).
