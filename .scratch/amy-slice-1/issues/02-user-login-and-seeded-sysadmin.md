# 02: User entity, login and seeded system admin

**What to build:** A system admin can sign in to amy. amy has its own User entity (email as the login, name, password hash through the framework's delegating password encoder, lifecycle state of invited, active or deactivated, authorities) with history, generated from amy's spec; the showcase's party, org and org-role model is not reused. The app supplies its own security configuration and a user-details service over User that unions the user's authorities with those of their groups. The amy spec declares `AMY_SYSADMIN`, `AMY_PROJECT_VIEW` and `AMY_PROJECT_ADMIN`. A startup component creates the first system admin from configured credentials only when no user exists, and refuses to if no password is supplied, so there is never a default password. Login is Maia's session-cookie login.

**Blocked by:** 01 (amy modules and build wiring)

**Status:** ready-for-agent

- [ ] Signing in with the seeded admin's email and password succeeds and returns the current user with `AMY_SYSADMIN`
- [ ] Wrong credentials are rejected with the same response the showcase gives
- [ ] An unauthenticated request to a protected endpoint is refused
- [ ] With no admin credentials configured and no users present, the app does not create an admin, and says why in its startup log
- [ ] With credentials configured, restarting the app does not create a second admin or reset the password
- [ ] User changes are recorded in history
- [ ] The password hash never appears in any response or log
- [ ] Black-box tests cover sign-in, bad credentials, the current-user call and the seeding rules
