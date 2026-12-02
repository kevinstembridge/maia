# Slice 4: accounts

**Status:** ready-for-agent

Source of truth: `.scratch/amy/spec.md` (sections 4, 6 and 8) and `.scratch/amy/issues/09-invite-flow.md`. This is slice 4 of section 11.1 of that spec. It builds on slices 1 to 3, which are merged.

## Problem Statement

Today a system admin cannot bring a new person into amy. The only users are the seeded system admin and the ones tests create straight in the database, so "ask a system admin to add you to a group" (the Projects page says exactly that) has nobody to ask for an account. There is no way to create an account, no way for its owner to choose a password, no way to recover from a forgotten password, and no way to stop a person using amy when they leave the team. The system admin has no list of users at all. The last-admin rule from slice 3 also still counts every member, so a project can look administered while its only administrator has never signed in or has been shut out.

## Solution

A system admin invites a person by name and email address. The person gets an email with a link, opens it, chooses a password and is then able to sign in. Nobody signs up for themselves and nobody ever sees another person's password or a link they could use to set it. A person who forgets their password asks for a link from the login page. A system admin can send a new invite, revoke an invite that is no longer wanted, send a password reset link, and deactivate a user who should no longer use amy; a deactivated user cannot sign in and any session they already have stops working. Users are never deleted. A new Users screen lists every user with their state and carries these actions. From now on only active members count toward the last-admin rule, so the rule protects what it was meant to protect.

## User Stories

1. As a system admin, I want a Users screen listing every user with their name, email address and state, so that I can see who can use amy.
2. As a system admin, I want to search and sort the Users screen, so that I can find a person quickly.
3. As a system admin, I want to see whether each user is invited, active or deactivated, so that I know who has not yet joined.
4. As a system admin, I want to invite a person by entering their name and email address, so that they can start using amy without anyone sharing a password.
5. As a system admin, I want a new user to start as invited, so that I can tell they have not set a password yet.
6. As a system admin, I want an invite for an email address that already has an account to be refused with a clear message, so that I do not create duplicates.
7. As a system admin, I want an invalid email address or an empty name refused with a clear message, so that invites do not go astray.
8. As a system admin, I want the invite to be created even when the email cannot be sent, so that a mail outage does not lose the account.
9. As a system admin, I want to be told when an invite email failed to send, so that I know to resend it.
10. As a system admin, I want to resend an invite, so that a person who lost or never got the email can still join.
11. As a system admin, I want a resent invite to stop every earlier link from working, so that an old email cannot be used.
12. As a system admin, I want to revoke an invite, so that a person I invited by mistake cannot join.
13. As a system admin, I want revoking an invite to keep the user (still invited, with no working link), so that history is kept and I can resend later.
14. As a system admin, I want never to be shown the invite link, so that I cannot set a password on someone else's behalf.
15. As a system admin, I want to send a password reset link to an active user, so that I can help a person who is locked out.
16. As a system admin, I want resend offered only for invited users and reset only for active users, so that I do not do something that makes no sense.
17. As a system admin, I want to deactivate a user, so that a person who has left the team can no longer use amy.
18. As a system admin, I want a deactivated user's existing sessions to stop working on their next request, so that deactivation takes effect straight away.
19. As a system admin, I want a deactivated user to be refused at the login page, so that they cannot sign in again.
20. As a system admin, I want a deactivated user to keep their name, memberships and history, so that records stay intact.
21. As a system admin, I want to be refused when I try to deactivate myself, so that I cannot lock myself out by accident.
22. As a system admin, I want to be refused when I try to deactivate the last active system admin, so that amy always has someone who can administer it.
23. As a system admin, I want deactivation refused when the user is the only active administrator of a project, with an explanation of what to do first, so that no project is left without an administrator.
24. As a system admin, I want to be asked to confirm before I deactivate or revoke, so that I do not do it by accident.
25. As a system admin, I want an invited user's memberships to be kept when they join, so that I can add them to groups before they accept.
26. As an invited person, I want an email that says who invited me to amy, with my name, a link and the date it stops working, so that I know what to do and by when.
27. As an invited person, I want the link to show a page where I choose a password, so that nobody else ever knows it.
28. As an invited person, I want the page to show my email address (read-only), so that I know which account I am setting up.
29. As an invited person, I want to type my password twice, so that a typing slip does not lock me out.
30. As an invited person, I want clear rules for the password (12 to 128 characters, not my email address or name), so that I know what will be accepted.
31. As an invited person, I want a refused password to say which rule it broke, so that I can fix it.
32. As an invited person, I want the server to enforce the rules, so that they cannot be bypassed by editing the page.
33. As an invited person, I want, after choosing a password, to be taken to the login page with the message "password set, please sign in", so that I know it worked and what to do next.
34. As an invited person, I want my account to become active only when I have set a password, so that nobody can sign in as me before then.
35. As a person with a link that has expired, been used, been replaced or never existed, I want one message, "This link is no longer valid. Ask a system admin to send a new invite", so that nothing about other accounts is revealed.
36. As a person with a link, I want the link checked before anything is shown, so that I do not fill in a form that cannot work.
37. As an invited person, I want a link that works only once, so that a forwarded or leaked email cannot be used after I have joined.
38. As a person who has forgotten their password, I want a "Forgot password?" link on the login page, so that I can get back in without an administrator.
39. As a person who has forgotten their password, I want to enter my email address and be told "If that address has an account, we've sent a link" whatever I entered, so that amy does not reveal who has an account.
40. As an active user, I want a reset email with a link that works for one hour and once, so that a stolen or old email is of little use.
41. As an active user, I want the reset link to open the same set-password page with the same rules, so that it behaves as I expect.
42. As an active user, I want a new reset request to stop any older reset link, so that only the latest email works.
43. As an active user, I want at most one reset email every five minutes, so that nobody can flood my inbox; the answer to the person asking stays the same.
44. As an invited user or a deactivated user who asks for a reset, I want no email sent and the same reply, so that account state is not revealed.
45. As an active user who has reset their password, I want the new password to work and the old one to stop working, so that the reset means something.
46. As an active user who has reset their password, I want my other signed-in sessions ended, so that someone who had my old password cannot stay signed in.
47. As an active user, I want the reset to leave my state, memberships and authorities unchanged, so that it changes only my password.
48. As a user, I want my password stored only as a hash made by the framework's password encoder, so that it cannot be read back.
49. As a user, I want a login with a wrong password, a deactivated account and an invited account each to keep the sign-in answers amy already gives, so that nothing new is revealed.
50. As an operator, I want the SendGrid API key to come from the environment, so that it is never in the repository.
51. As an operator, I want the from-address and the public base URL to be configuration, so that links in emails point at the right place.
52. As a developer, I want a development profile that logs the link instead of sending, so that I can work without a SendGrid account.
53. As an operator, I want that development profile never to be active when a real API key is configured, so that links are not written to logs in production.
54. As a developer, I want the emails to use a small template with the user's name, the link and the expiry date, so that they are easy to change.
55. As a project admin, I want the last-admin rule to count only active members, so that a project whose only administrator is invited or deactivated is not treated as administered.
56. As a system admin, I want the same active-member rule on the Admin screens and the project settings page, so that there is one rule everywhere.
57. As a project admin, I want a user I add to my project's group to be able to be one who has not yet accepted their invite, so that I can prepare access in advance; they count toward the rule only once active.
58. As a security reviewer, I want the token stored only as a SHA-256 hash of a 256-bit random value, so that a database leak does not leak working links.
59. As a security reviewer, I want the set-password and forgot-password endpoints to be the only account endpoints open to people who are not signed in, so that the open surface is small.
60. As a security reviewer, I want every other account action (invite, resend, revoke, reset, deactivate, the Users screen) to be system admin only, so that a project admin cannot manage accounts.
61. As a security reviewer, I want the token to be removed from the browser address bar as soon as the page has read it, so that it does not leak through history, screenshots or referrers.
62. As a security reviewer, I want answers to account requests not to differ in a way that reveals whether an address has an account, so that accounts cannot be enumerated.
63. As a project admin, I want the project settings user search to carry on showing only active and invited users in the way slice 3 decided, so that nothing I rely on changes.
64. As a maintainer, I want a black-box test for each account operation for each kind of user and each state, so that the rules cannot quietly regress.
65. As a maintainer, I want a Playwright journey where a system admin invites a person, the person follows the emailed link, sets a password and signs in, so that the whole flow is proved end to end.
66. As a maintainer, I want a Playwright journey for forgotten password, and one for deactivation, so that those flows are proved as well.

## Implementation Decisions

- **User states.** The existing user states stay: invited (no password yet), active (can sign in), deactivated (cannot sign in, never deleted). Sign-in already refuses invited and deactivated users; that behaviour stays. A user with no password hash is never able to sign in.
- **Invitations.** A new entity holds the tokens: the user, a purpose (invite or reset), the SHA-256 hash of a 256-bit random token, an expiry, and a used-at time. No history is kept. The token itself is never stored and never logged outside the development profile. A token is valid when it is unused, unexpired and the latest of its purpose for that user. Invite tokens last 7 days; reset tokens last 1 hour.
- **Account service.** One hand-written service owns every account operation: invite, resend, revoke, request a reset, send a reset (admin), validate a token, set a password, and deactivate. The endpoints are thin. Every operation that changes state runs in one transaction. Generated code is never edited by hand.
- **Endpoints.** Three endpoints are open to anyone: validate a token, set a password with a token, and ask for a reset link. They are the only account endpoints not behind the system admin authority. All other account endpoints are system admin only and sit with the existing hand-written system-admin checks, so a project admin or any other signed-in user is refused. The open endpoints need the same cross-site protection the login endpoint has. The current rule that treats everything under the amy API prefix as "signed in" gets an explicit exception for the open endpoints; the generated administration endpoints stay system admin only.
- **Users screen.** A Users screen lists every user: name, email address, state, and for an invited user whether an invite is outstanding and when it expires. It is a generated, searchable, sortable blotter without generated create, edit or delete; creation and the row actions go through hand-written endpoints (as slice 3 did for the join entities), because the generated create page would offer a password and the actions need rules. The screen sits in the Admin menu next to the existing Admin screens and is shown only to system admins.
- **Invite.** The system admin enters a name and an email address. The email address is trimmed and lowercased for storage and for the uniqueness check; an address that is already an account is refused (409 with a clear message). The user is created as invited with no authorities and no memberships, and the invitation and email follow. A failed send is reported to the system admin as an error that says the user was created and the invite can be resent; it does not roll the user back.
- **Resend and revoke.** Resend is for invited users: it makes a new token, invalidates all earlier ones and sends the email. Revoke invalidates the invite tokens and leaves the user invited with nothing to open; resend works again afterwards. Neither is offered, and both are refused, for active or deactivated users.
- **Set-password page.** A new open page at a fixed address reads the token from the link, immediately removes it from the address bar and keeps it in memory, validates it with the server before showing anything, and shows the user's email address (read-only) and two password fields. The server enforces the rules: 12 to 128 characters, not equal to the user's email address or name (compared without regard to case), no forced composition and no breached-password check. The browser only mirrors the rules. On success the password is stored with the framework's `PasswordEncoder`, the token is marked used, an invited user becomes active, every other token of that user is invalidated, and the person goes to the login page with "password set, please sign in". amy does not sign them in. The page and the endpoint answer an expired, used, replaced or unknown token identically.
- **Forgot password.** The login page gets a "Forgot password?" link to a page that asks for an email address and always answers "If that address has an account, we've sent a link". Only an active user is sent an email. A new request invalidates the older reset tokens; at most one reset email is sent per user every five minutes, and a request inside that window gets the same answer and sends nothing. The work should not give away through timing or status whether the address has an account. The system admin's "Send reset link" action goes through the same path for an active user, ignores the five-minute window and is refused for invited and deactivated users.
- **After a reset.** The new password takes effect straight away, the old one stops working, and the user's other sessions end.
- **Deactivation.** Deactivating is a system admin action on an active or invited user. It sets the state to deactivated, invalidates every outstanding token, and ends the user's sessions: a request made with an existing session of a deactivated user is refused as if the user were signed out. Deactivation is refused for the acting system admin themselves, and for the last active user holding `AMY_SYSADMIN` (directly or through a group), with an explanation. It is also refused when the user is the only active member of the only administering group of a project, through the shared last-admin check, with the same explanation slice 3 gives. Reactivating a deactivated user is not part of this slice.
- **Last-admin rule, active members only.** The shared check from slice 3 counts only active members toward "at least one member" for the project's administering groups. It applies the same way on the project settings page and through the Admin-screen advice, and it now also evaluates a user's deactivation as a change that can leave a project without an active administrator. Invited users can be added to groups ahead of time and count only once active. Slice 3's decision that a project already without an active administrator does not block unrelated changes stays.
- **Email.** amy uses Maia's SendGrid mail module through its email facade. The SendGrid API key is an environment secret like the Jira token; the from-address and the public base URL used to build links are Spring properties. Each email uses one small template with the user's name, the link and the expiry date (invite and reset have their own wording). A development profile logs the link instead of sending and refuses to start (or stays inactive) when a real API key is configured. The link is never returned by any endpoint and never shown in the UI.
- **Test seam for email.** The existing email stub profile captures emails in memory but does not expose the message body. It is extended so a test can read the latest email's recipient, subject and body and extract the link; this is the only change to the shared mail library and is made so both amy's black-box and Playwright tests can follow a link.
- **Sessions.** Ending a user's sessions needs one mechanism that works for both deactivation and a completed password reset. The implementer chooses it (a session registry, or a per-request state and credential-version check), provided that a deactivated user's next request is refused and that the cost is a small, bounded lookup. The mechanism must not make system-admin status stale in a way slice 3 did not already accept.
- **Seeded system admin.** The seeded system admin stays active with credentials from deployment configuration, as today. It is a user like any other for the Users screen, except that it cannot be deactivated by itself or when it is the last active system admin.
- **Admin menu and routes.** The Users screen, the invite page and the account actions are reached from the existing Admin menu and need `AMY_SYSADMIN`. The set-password page and the forgot-password page are outside the signed-in area, like the login page.
- **Glossary and ADRs.** The user states and "invitation" are added to the glossary section for amy if not already there. No new ADR is needed: the token design and the email approach are already settled in section 6 of the amy spec.

## Testing Decisions

- **What a good test is.** Tests go through the system's edges: HTTP requests and the browser. They assert answers, state and emails seen from outside, not which classes were called.
- **Black-box seam.** Account behaviour is tested through the existing black-box seam (the project's MockMvcTester base class with its sign-in and request helpers), run with the email stub profile so each test can read the email that was sent and follow its link. The tests share the Testcontainers database as the others do, so each uses unique names and email addresses.
- **What the black-box tests cover.** Invite (success, duplicate address, invalid input, send failure, who may do it); resend and revoke (token replacement, old links dead, wrong state refused); token validation (valid, expired, used, replaced, unknown, all answering alike apart from valid); set-password (each rule refused with the right message, success, state change, token used up, other tokens dead, no automatic sign-in); forgot-password (identical replies for active, invited, deactivated and unknown addresses; email sent only to active users; the five-minute window; a newer request replacing an older link; sessions ended after a reset); sign-in answers for each state before and after; deactivation (existing session refused on the next request, login refused, cannot deactivate yourself or the last active system admin, refused when it would leave a project without an active administrator and allowed when another active administrator exists); the last-admin rule counting active members only on the settings page and the Admin screens; and a table of every account endpoint against the system admin, a project admin, a viewer, a user with no group, an anonymous visitor and (for the three open endpoints) anyone. Expiry is tested by controlling the clock the service reads, using whatever time source the codebase already uses.
- **Playwright seam.** Three journeys on the existing Playwright base class: a system admin invites a person, the person follows the emailed link, sets a password, is sent to the login page with the confirmation and signs in; a person uses "Forgot password?", follows the link, sets a new password and signs in with it; a system admin deactivates a user, whose open browser session then loses access and who cannot sign in again. They also cover the refusal messages that a person would meet (an expired or used link, a password that breaks a rule, deactivating the last active administrator).
- **Prior art.** The slice 3 black-box tests for project access and the Admin-screen last-admin tests, the sign-in and system-admin-seeding tests, and the slice 3 Playwright journeys that sign in as different people.
- **Existing tests.** Tests that create users directly in the database keep doing so where the account flow is not what they test. The full build `./gradlew clean build -Dplaywright.headless=true` must pass.

## Out of Scope

- Reactivating a deactivated user, deleting a user, changing an email address or a name, and a user changing their own password while signed in (a "change password" page).
- Self-signup, single sign-on, multi-factor sign-in, "remember me", and a breached-password check.
- A user-facing account or profile page.
- Bulk invite from a file.
- Notification emails other than invite and password reset (for example, "you were added to a project").
- The Props and toggles dashboards, the Jira health indicator and the large-project payload measurement (slice 5).
- Showing the invite link to anyone, and any way to set another person's password.
- Rate limiting of the login endpoint itself.

## Further Notes

- Deactivating the last active system admin and deactivating yourself are refused in this slice. They are not in the original design; they are added here because deactivation otherwise makes it easy to lock everyone out of administration. If you do not want them, they are separate and easy to drop.
- The set-password page keeps the token only in memory. A reload of the page after the token has been taken out of the address bar loses it, and the person must open the link again; that is accepted.
- The existing seeded system admin and the tests' own users are unaffected by the new states because they are created active.
- Sessions today carry the system-admin authority from sign-in, so removing the authority from a user or group takes effect at their next sign-in. This slice does not change that; deactivation and reset end sessions explicitly.
