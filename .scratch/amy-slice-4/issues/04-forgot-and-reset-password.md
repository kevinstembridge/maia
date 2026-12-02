# 04: Forgotten password and reset links

**What to build:** The login page gets a "Forgot password?" link to a page that asks for an email address and always answers "If that address has an account, we've sent a link", whatever was entered and without giving away through timing or status whether the address has an account. Only an active user is sent an email; invited, deactivated and unknown addresses get the same reply and no email. The reset token uses the same table, hashing and single-use rules as invites with purpose reset and a one-hour expiry; a new request invalidates older reset tokens; at most one reset email is sent per user every five minutes (a request inside the window gets the same reply and sends nothing). The link opens the same set-password page with the same rules and ends at the login page. After a reset the new password works, the old one stops, the user's state, memberships and authorities are unchanged, and their other sessions end. A system admin has a "Send reset link" action on the Users screen for active users, which ignores the five-minute window and is refused for invited and deactivated users.

**Blocked by:** 03: Deactivate a user, and count only active members (the mechanism that ends a user's sessions).

**Status:** ready-for-agent

- [ ] The login page links to a forgot-password page that always shows the same reply, for active, invited, deactivated and unknown addresses
- [ ] Only active users receive an email; the link works once for an hour and replaces any older reset link
- [ ] At most one reset email per user every five minutes, with the same reply inside the window
- [ ] The reset link opens the set-password page with the same rules; success sends the person to login with the confirmation
- [ ] After a reset the old password no longer works, the new one does, state, memberships and authorities are unchanged, and other sessions end
- [ ] The system admin "Send reset link" works for active users only, ignores the window, and is refused for everyone but a system admin
- [ ] The forgot-password endpoint is open to anyone with the cross-site protection login has and does not reveal whether an address has an account
- [ ] Black-box tests cover each case (token expiry controlled through the clock the service reads) and an endpoint-by-user table across all account endpoints; a Playwright journey covers forgot password end to end
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
