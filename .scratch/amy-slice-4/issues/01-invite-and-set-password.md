# 01: Invite a person and let them set a password

**What to build:** A system admin can bring a new person into amy. A new Users screen in the Admin menu lists every user with name, email address and state (invited, active or deactivated), and for an invited user whether an invite is outstanding and when it expires; it is searchable and sortable. An "Invite user" page takes a name and an email address (trimmed and lowercased; a duplicate address, an invalid address or an empty name is refused with a clear message), creates the user as invited with no authorities or memberships, and emails an invite. The email comes from Maia's SendGrid module through its email facade, using one small template with the user's name, the link and the expiry date. The API key is an environment secret; the from-address and the public base URL are Spring properties; a development profile logs the link instead of sending and is never active when a real API key is configured. A failed send still creates the user and tells the system admin the user was created and the invite can be resent. The invite token is 256 random bits, stored only as a SHA-256 hash in a new invitation entity, valid 7 days and single use; the link is never shown anywhere in the UI or returned by any endpoint.

The person opens the link and lands on an open set-password page. The token is checked with the server before anything is shown, then removed from the address bar and kept in memory. The page shows the email address (read-only) and two password fields. The server enforces 12 to 128 characters and not equal to the email address or the name (case-insensitively); the browser only mirrors the rules. On success the password is stored with the framework's password encoder, the token is used up, the user becomes active, and the person goes to the login page with "password set, please sign in" (amy does not sign them in). An expired, used or unknown link shows one message: "This link is no longer valid. Ask a system admin to send a new invite". The email stub profile is extended so tests can read the latest email's recipient, subject and body and extract the link.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] The Users screen lists every user with name, email, state and invite expiry for invited users, with search and sort, for system admins only
- [ ] A system admin can invite a person; a duplicate address, invalid address or empty name is refused with a clear message; the new user is invited with no authorities or memberships
- [ ] The invite email carries the user's name, the link and the expiry date; the SendGrid key, from-address and public base URL are configuration; the development profile logs the link and is never active with a real key
- [ ] A failed send still creates the user and reports that the invite can be resent
- [ ] The token is stored only as a SHA-256 hash, expires after 7 days, works once, and is never shown or returned
- [ ] The set-password page validates the token before showing anything, takes it out of the address bar, shows the email read-only and enforces the password rules on the server with a message naming the broken rule
- [ ] Success makes the user active, uses up the token and sends the person to the login page with "password set, please sign in"; they are not signed in
- [ ] Expired, used and unknown links give the identical single message
- [ ] The invite and Users endpoints are system admin only; only the token check and set-password endpoints are open to anyone, with the cross-site protection login has
- [ ] Black-box tests cover invite (success, duplicate, invalid, send failure, who may do it), the token and password cases above, and an endpoint-by-user table; a Playwright journey has a system admin invite a person, who follows the emailed link, sets a password and signs in
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
