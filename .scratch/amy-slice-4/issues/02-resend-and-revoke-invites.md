# 02: Resend and revoke invites

**What to build:** On the Users screen a system admin can resend an invite to an invited user and revoke one. Resend creates a new token and sends a new email; every earlier link stops working. Revoke invalidates the invite without deleting the user, who stays invited with no working link; resend works again afterwards. Both ask for confirmation where they destroy something (revoke) and are offered only for invited users; for active or deactivated users they are refused with a clear message. A failed send on resend reports an error the admin can retry.

**Blocked by:** 01: Invite a person and let them set a password.

**Status:** ready-for-agent

- [ ] Resend is offered only for invited users, makes a new token, sends the email and kills every earlier link
- [ ] Revoke invalidates all the user's invite tokens, keeps the user invited, and asks for confirmation
- [ ] After revoke the old link shows the single "no longer valid" message; a later resend works
- [ ] Resend and revoke are refused for active and deactivated users and for everyone who is not a system admin
- [ ] A failed send on resend shows an error and the admin can retry
- [ ] Black-box tests cover each case and each kind of user; a Playwright test covers resend (old link dead, new link works) and revoke
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
