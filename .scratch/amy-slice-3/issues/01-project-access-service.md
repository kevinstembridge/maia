# 01: Project access service and project-scoped access

**What to build:** Access to an Amy project now comes from the user groups linked to it (ADR-0011), so a user who is not a system admin can use amy. One hand-written project access service answers what a signed-in user may do for a project: view, administer (which includes view), both or none. A user's authorities for a project are the union of the authorities of their groups linked to that project, and a system admin may administer every project. A group's `AMY_PROJECT_VIEW` and `AMY_PROJECT_ADMIN` apply only to the projects it is linked to, so the session no longer carries them from any user or group; only `AMY_SYSADMIN` reaches the session that way. Every hand-written project endpoint goes through the service. Any signed-in user can list their projects, create a project (becoming its admin through the group amy already creates) and use the creation form's helper calls. The chart data and refresh need view or admin. A project the user has no group for is treated exactly like one that does not exist, so its existence is never revealed. The generated administration endpoints stay system-admin only.

The Projects page works for non-admins: it lists only the projects the user can reach, each flagged with whether they may administer it, a user with exactly one project still goes straight to it, and a user with none sees a friendly page offering "New project" and telling them to ask a system admin to add them to a group. The route guards for project pages need only a signed-in user. "My permissions" lists the user's system authorities and, for each project they can reach, whether they can view or administer it. A membership change takes effect on the user's next request.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] A user's access to a project is the union of the authorities of their groups linked to that project; a group's project authorities never apply to a project it is not linked to
- [ ] `AMY_SYSADMIN` can view and administer every project; no other authority is granted for a project except through a linked group
- [ ] `AMY_PROJECT_VIEW` and `AMY_PROJECT_ADMIN` are not in the session's granted authorities, from the user or any group; `AMY_SYSADMIN` still is
- [ ] Any signed-in user can create a project, list their projects and call the creation form's helper endpoints; they become admin of what they create
- [ ] The chart data and refresh require view, admin or system admin; a user with no linked group, and an unknown id, get the identical "not found" answer
- [ ] A table-driven black-box test lists every hand-written project endpoint against these users and checks the expected answer for each: system admin, project admin, viewer, admin of a different project, a user with no group, an anonymous visitor, and a deactivated user (cannot sign in)
- [ ] A group membership change takes effect on the user's next request without signing out
- [ ] The generated administration endpoints are still refused to every user who is not a system admin
- [ ] The Projects page lists only reachable projects, flags which the user may administer, sends a user with one project straight to it and shows the friendly empty page to a user with none
- [ ] "My permissions" shows system authorities and per-project view or administer
- [ ] The existing tests that assumed admin-only project creation and chart data are updated to the new rules; the allowlist and generated-endpoint refusal tests stay
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
