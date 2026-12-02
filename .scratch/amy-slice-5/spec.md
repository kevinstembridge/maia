# Slice 5: operations

**Status:** ready-for-agent

Source of truth: `.scratch/amy/spec.md` (sections 4, 9, 10, 11 and 12). This is slice 5 of section 11.1 of that spec. It builds on slices 1 to 4, which are merged.

## Problem Statement

amy now does what it was built for, but whoever runs it is working blind. A system admin cannot see or change the application's properties, or turn a feature on or off, without redeploying, although Maia already ships dashboards for exactly that. If amy cannot reach Jira, because the API token was revoked, the site moved or Jira is down, nothing says so until someone opens a chart and meets an error. And the design's promise that a big Jira project loads within budget (under 30 seconds and under 5 MB compressed for 5,000 issues) has only been shown against a generated site on the loopback; nobody knows how a real large project behaves.

## Solution

A system admin sees two new Admin menu items, "Properties" and "Feature toggles", which open Maia's own dashboards inside amy. The dashboards appear only for users who hold the Maia authorities for them, and the seeded system admin group holds those authorities, so a freshly deployed amy has them working for the person who installed it. Secrets are never put in properties and the properties dashboard keeps masking anything that looks like one. The application's health endpoint reports whether amy can reach Jira and sign in, with a clear reason when it cannot, so a monitor or an operator sees a Jira problem straight away. Finally, a payload measurement that can run against a real large Jira project is added and its result is recorded in the design, so the budget stops being an assumption.

## User Stories

1. As a system admin, I want a "Properties" item in the Admin menu, so that I can see how amy is configured without reading files on a server.
2. As a system admin, I want to see every property with its effective value and where it comes from, so that I can tell why amy behaves as it does.
3. As a system admin, I want to override a property from the dashboard, so that I can change a setting without a redeploy.
4. As a system admin, I want to see the history of a property's changes, so that I know who changed what and when.
5. As a system admin, I want to remove an override, so that the property goes back to its configured value.
6. As a system admin, I want values that look like secrets (names with password, secret, key, token or credential) to be masked everywhere on the dashboard, including history, so that nobody reading the screen learns them.
7. As an operator, I want the Jira API token, the SendGrid API key and the database passwords to be masked on the properties dashboard, so that opening it never leaks them.
8. As an operator, I want the Jira API token never to be stored as a property, so that it is never saved unencrypted in the database.
9. As a system admin, I want a "Feature toggles" item in the Admin menu, so that I can turn features on or off without a redeploy.
10. As a system admin, I want to see each toggle with its state, its activation strategies and its history, so that I understand what is on and why.
11. As a system admin, I want to change a toggle's activation, so that I can roll a feature out or switch it off in an emergency.
12. As a system admin, I want a friendly empty state when amy has no toggles yet, so that the page does not look broken.
13. As a developer, I want a place to register amy's own toggles when one is needed, so that adding the first toggle is one small change.
14. As a system admin, I want the Properties and Feature toggles items to show only if I hold the matching Maia authority, so that I am not offered what I cannot use.
15. As a system admin, I want the Maia authorities to be held by the seeded system admin group, so that a fresh deployment works without manual setup.
16. As an operator, I want the seeded system admin to be a member of that group on every start, even if the database was created before this slice, so that upgrading amy gives the installer the new dashboards.
17. As an operator, I want the group the seeder maintains to be separate from the project groups, so that it never counts toward a project's last-admin rule.
18. As a user who is not a system admin, I want the dashboards' address and endpoints refused, so that I cannot reach them by typing the address.
19. As a system admin who lacks one of the Maia authorities, I want the dashboard I may not use to be hidden and refused, and the one I may use to work, so that the two are gated separately.
20. As a project admin or viewer, I want no Properties or Feature toggles item, so that my menu stays simple.
21. As a system admin, I want a request to change a property or a toggle without the write authority refused even if I can read it, so that read-only access is real.
22. As an operator, I want amy's health endpoint to report whether amy can reach Jira, so that a monitor sees a Jira problem at once.
23. As an operator, I want the health endpoint to tell "Jira rejected our credentials" apart from "Jira is unreachable or erroring", so that I know whether to fix the token or wait.
24. As an operator, I want the Jira check to use a single cheap call and no retries, so that a health probe never stalls or hammers Jira.
25. As an operator, I want the Jira check cached for a short time, so that frequent probes do not turn into frequent Jira calls.
26. As an operator, I want the Jira check to give up after a few seconds, so that the health endpoint always answers promptly.
27. As an operator, I want an anonymous probe to see only the overall status and a signed-in system admin to see the Jira detail, so that nothing sensitive is shown to the world.
28. As an operator, I want the health endpoint never to show the Jira API token, the account's email address in the failure text or any response body, so that the check cannot leak secrets.
29. As an operator, I want container liveness and readiness probes not to fail just because Jira is down, so that a Jira outage does not restart or remove amy from service.
30. As a system admin, I want amy to keep showing its existing "can't sign in to Jira" message on the dashboard when credentials fail, so that nothing already working changes.
31. As an operator, I want to run a payload measurement against a real Jira project, so that I know the budget holds for my real data.
32. As an operator, I want that measurement to run only when I ask for it with my credentials, so that it never runs in the default build or touches Jira by accident.
33. As an operator, I want the measurement to report the number of issues, raw and compressed bytes, backend time and the number of Jira calls, so that I can compare it with the budget.
34. As an operator, I want the measurement to say plainly whether the 30-second and 5 MB budgets were met, so that I do not have to work it out.
35. As an operator, I want the measurement to record only numbers, never issue titles, project names or other Jira content, so that its result can be committed.
36. As a maintainer, I want the real measurement's result recorded in the design in place of the "slice 5 will measure this" note, so that the budget is shown by evidence.
37. As a maintainer, I want the same measurement to be able to run against the fake Jira in the build's own tests, so that the measurement code itself stays working.
38. As a maintainer, I want the design to name the Jira token's environment variable correctly (`AMY_JIRA_TOKEN`), so that the document and the code agree.
39. As a security reviewer, I want every `/api/ops` endpoint to need its Maia authority and a signed-in user, with no endpoint left open by the catch-all rules, so that adding the dashboards does not widen access.
40. As a maintainer, I want black-box tests for who may use each Props and Toggles endpoint, and Playwright tests for each dashboard, so that the access rules and the screens stay working.

## Implementation Decisions

- **Maia authorities.** `MAIA_PROPS_READ`, `MAIA_PROPS_WRITE`, `MAIA_TOGGLES_READ` and `MAIA_TOGGLES_WRITE` are added to amy's list of authorities (the spec, so generated code and the Angular authority type know them). The Maia endpoints keep their own per-endpoint authority checks; amy adds nothing to them.
- **Seeded system admin group.** Today the seeded system admin holds `AMY_SYSADMIN` on the user itself. A system admin group is introduced that holds `AMY_SYSADMIN` and the four Maia authorities, and the seeder ensures on every start, not only when no user exists, that the group exists with exactly those authorities (adding any that are missing) and that the seeded admin, found by the configured email address, is a member. The user keeps their own `AMY_SYSADMIN`. This brings an already-deployed amy up to date without a manual step. The group is linked to no project, so it never counts toward any project's last-admin rule. The seeder never removes members or authorities another system admin added later.
- **Endpoint access.** Maia's property and toggle endpoints live under the API prefix for operations. The existing rule that gives every other API path to system admins only would force each caller to hold `AMY_SYSADMIN` as well as the Maia authority; the operations prefix instead needs only a signed-in user at the URL rule and relies on the endpoints' own authority checks, so a user holding only a Maia authority is not blocked by an unrelated rule. Every endpoint under that prefix must carry an authority check of its own; any that does not (the toggles "fetch for edit" call is one the library leaves to the catch-all) is protected by an explicit rule that requires the matching Maia authority.
- **Properties dashboard.** The Maia properties starter is already in amy and its tables already exist. This slice adds the Angular side. amy supplies no extra code to the dashboard. Secrets are never stored in properties; the dashboard's name-based masking applies to the Jira token, the SendGrid key and the database passwords by their names. Names that carry no secret-looking fragment, and values that embed a secret (a database URL containing a password), would show in the clear: the design records that no such value is used. The dashboard lists every configured property (including environment variables), so a system admin can see amy's non-secret settings.
- **Toggles.** The Maia toggles starter is added with its Angular library. The toggles repository needs a Hazelcast instance, which amy's design does not have. First try a configuration of the toggles library that avoids Hazelcast; if there is none, amy runs an embedded single-node Hazelcast with network joining turned off, configured as the showcase configures it for props and toggles, and the departure from "no Hazelcast" in the amy design is recorded in the design document. amy registers a toggle provider with no toggles yet, so the dashboard starts with its empty state.
- **Toggles tables.** The toggle tables and their schema are created by a new migration, written in the final shape (surrogate primary key, as props did), copied by hand from the library's generated DDL.
- **Angular.** The two dashboards are mounted on routes inside the signed-in area, each inside amy's page layout, reached from the Admin menu items that appear only for holders of the matching read authority. The toggle history route the dashboard links to is registered with an authority guard. The TypeScript path mappings for the two Maia libraries and their generated types are added to amy's UI configuration, as the showcase has them.
- **Jira health indicator.** A health indicator makes one cheap authenticated call to Jira that identifies the signed-in account, using the existing client's credentials. It reports UP when Jira answers successfully, and DOWN with a reason otherwise: "credentials rejected" for a 401 or 403 (the existing credential error), "unreachable or erroring" for anything else (timeouts, connection failures, 5xx, 429). It does not retry. It times out after a few seconds. Its result is cached for about a minute. The reason never includes the token, the email address or any Jira response body. Details are visible only to a signed-in system admin; an anonymous probe sees the status only. The indicator is part of the overall health but not of the liveness and readiness groups, so a Jira outage never restarts or removes amy from service. The health endpoint stays open to anyone, as it is today.
- **Fake Jira.** The fake Jira gains the account-identity call, checking the same Basic credentials as the other calls, and can be scripted to answer 401, to answer 500 and to hang, so the health states can be tested over real HTTP.
- **Live payload measurement.** A new opt-in measurement runs the same chart-data path as the existing generated-site measurement, against a real Jira site and project configured through the environment (`AMY_JIRA_BASE_URL`, `AMY_JIRA_EMAIL`, `AMY_JIRA_TOKEN`, and the project key and optionally a board). It is excluded from the default build and runs only when explicitly asked for with the same switch the live smoke test uses. It records only numbers (issue count, raw and compressed bytes, cold and warm backend time, the number of Jira calls, whether each budget was met) to a file under the build output. It never records issue content. The implementer cannot run it against a real Jira; they verify the measurement code by running it against the fake Jira in the build's own tests (so the code path stays working), and a person runs it for real with their own credentials and records the numbers in the design.
- **Design document.** The payload section of the amy design gets a line recording the real measurement once a person has run it, and the open-items entry for it is closed. The design's mention of the Jira token's environment variable name is corrected to `AMY_JIRA_TOKEN`.
- **Existing behaviour.** The dashboard's "amy can't sign in to Jira" handling, the project, access and account features and their tests are unchanged.

## Testing Decisions

- **What a good test is.** Tests go through the system's edges: HTTP requests, the health endpoint and the browser. They assert answers and what the screens show, not which classes were called.
- **Black-box seam.** The existing black-box base class: a table of every Props and Toggles endpoint against the seeded system admin (holding the Maia authorities through the seeded group), a system admin holding only some of them, a project admin, a viewer, a signed-in user with no group and an anonymous visitor; masking of the Jira token, SendGrid key and database password on the properties endpoint, in the effective value, the environment value and the history; the seeder bringing a pre-existing admin (created without the group) up to date and being idempotent; and the health endpoint against the fake Jira in each state (answering, 401, 500, hanging, unreachable) for an anonymous caller and for a system admin, including that no secret appears in the body and that liveness and readiness stay UP when Jira is down.
- **Playwright seam.** The existing Playwright base class: the seeded system admin opens each dashboard from the Admin menu, changes a property and a toggle (the test registers a toggle of its own if the empty state is all amy has) and sees the change; a signed-in user without the authority sees no menu items and meets the refusal when typing the address.
- **Measurement.** The measurement's code runs in the build's own tests against the fake Jira so it stays working; the real run is a manual step. A good measurement test asserts the recorded numbers are present and consistent with the data served, not their values.
- **Prior art.** The slice 3 and 4 black-box and Playwright tests for who may use which endpoint, the sign-in and seeding tests, the existing generated-site `ChartDataMeasurementTest` and the live Jira smoke test.
- **Existing tests.** The full build `./gradlew clean build -Dplaywright.headless=true` must pass; the new measurement and live tests stay out of it.

## Out of Scope

- Any toggle amy actually uses; the first real toggle is added when a feature needs one.
- Putting any secret in properties, encrypting properties at rest, or changing how Maia masks them.
- A health screen in the UI, alerting, metrics or tracing.
- Deployment, hosting, container images and the choice of monitor (the amy design leaves hosting out).
- Incremental refresh or paging of Jira data; only if the real measurement exceeds the budget does that become a new decision.
- Running the live measurement itself in the build or in an automated agent session.
- Reactivating users, the remaining account gaps from slice 4 and the access gaps from slice 3.

## Further Notes

- The real measurement needs the Jira API token. The token that sits in the owner's scratch file should move to the environment before a person runs it; nothing in this slice reads that file.
- If the real measurement exceeds a budget, the amy design says incremental refresh or paging becomes a new decision (ADR-0009); this slice only records the result.
- Embedding Hazelcast only for toggles is a heavier dependency than the rest of amy needs. If the toggles library can be configured without it, prefer that; the choice is the implementer's, to be recorded in the design.
- Properties lists every configured property, so any secret named without one of the masked fragments would show. amy's own secret properties are named so the masking catches them, and a test guards that.
