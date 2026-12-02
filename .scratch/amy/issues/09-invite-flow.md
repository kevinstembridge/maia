Type: grilling
Status: resolved
Blocked by:

# Invite and set-password flow

## Question

The system admin creates each account and the new user sets their own password from an invite link. Maia has no registration, verification or password-reset flow, so decide the whole flow: how the invite token is stored and how long it lasts, whether the token is single-use, how the invite email is sent (check what the existing mail module offers and what runs locally and in tests), what the set-password page does and which password rules apply, what an expired or used link shows, how the system admin resends or revokes an invite, and whether a forgotten password uses the same mechanism. Cover the user lifecycle states (invited, active, deactivated) from the data model ticket.

## Answer

Facts found: Maia's mail module is SendGrid only (`EmailFacade.send(...)` renders a Thymeleaf template; no SMTP or logging fallback; no templates exist and the showcase never sends mail). The `emailStub` profile captures emails in memory with an asserter, but does not expose the body text. Passwords use Spring's delegating `PasswordEncoder` with no rules. There is no token or expiry code to reuse.

- **Invite token:** a random token of at least 256 bits, stored only as a SHA-256 hash in an invitation table linked to the user. It expires after 7 days and works once. The user is "invited" until they set a password, then "active" (and "deactivated" once deactivated, as in the data model ticket). The system admin can resend (a new token, older ones stop working) or revoke (invalidates the token without deleting the user). An expired, used or unknown link shows one generic message, "This link is no longer valid. Ask a system admin to send a new invite".
- **Sending:** amy uses Maia's SendGrid module and `EmailFacade`. The API key comes from the environment like the Jira token; the from-address and the public base URL used to build the link are Spring properties. A small Thymeleaf template carries the user's name, the link and the expiry date. A dev profile logs the link instead of sending and is never active when a real API key is configured. Tests use the `emailStub` profile, extended with a helper that exposes the message body so the Playwright journey can follow the link.
- **Send failure:** the invite and user are still created and the user stays "invited". The system admin sees an error and can press resend. The link is never shown in the UI, so an admin can't set a password on someone else's behalf.
- **Set-password page:** opening the link validates the token before showing anything, then shows the user's email (read-only) and two password fields. Rules: 12 to 128 characters, no forced composition, and not equal to the user's email or name. A breached-password check is out of scope for v1. The server enforces the rules and the browser only mirrors them. Passwords are stored with the framework's `PasswordEncoder`. On success the token is used up, the user becomes active, and they go to the login page with a "password set, please sign in" message. amy does not sign them in automatically.
- **Forgotten password:** the login page has a "Forgot password?" link asking for an email address. The reply is always "If that address has an account, we've sent a link". Only active users receive an email (invited users need an invite resend, deactivated users get nothing). The token uses the same table, hashing and single-use rules with a "reset" purpose and a 1-hour expiry, and a new request invalidates any older one for that user. At most one reset email per user every 5 minutes. The link opens the same set-password page with the same rules and ends at login. The system admin has a "Send reset link" action on a user, using the same mechanism.
