# 03: Deactivate a user, and count only active members

**What to build:** A system admin can deactivate a user from the Users screen, after a confirmation. The user becomes deactivated (never deleted, keeping name, memberships and history), all their outstanding tokens are invalidated, login is refused, and any session they already have stops working on their next request, whatever mechanism the implementer chooses provided the lookup is small and bounded and system admin status is no staler than slice 3 already accepted. Deactivating yourself, and deactivating the last active user holding `AMY_SYSADMIN` (directly or through a group), are refused with an explanation. Deactivation is also refused when the user is the only active member of the only administering group of any project, through the shared last-admin check, with the same explanation slice 3 gives.

The shared last-admin check now counts only active members toward "at least one member", everywhere it applies: the project settings page, the Admin-screen advice and deactivation. Invited users can be added to groups in advance and count only once active. A project that is already without an active administrator does not block unrelated changes, as before. The user search on the project settings page keeps its slice 3 behaviour.

**Blocked by:** 01: Invite a person and let them set a password.

**Status:** ready-for-agent

- [ ] Deactivate (with confirmation) sets the state, invalidates tokens, keeps name, memberships and history, and is refused for everyone but a system admin
- [ ] A deactivated user is refused at login with the existing sign-in answers, and an existing session is refused on its next request
- [ ] Deactivating yourself or the last active system admin is refused with an explanation
- [ ] Deactivating the only active administrator of a project is refused with the last-admin explanation, and allowed when another active administrator exists
- [ ] The last-admin check counts only active members on the project settings page, the Admin screens and deactivation; an invited member counts once active
- [ ] Existing last-admin tests are updated to the active-only rule
- [ ] Black-box tests cover each case and each kind of user; a Playwright test has a system admin deactivate a user whose open browser session then loses access and who cannot sign in again, and meet a last-admin refusal
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
