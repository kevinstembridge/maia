# Slice 1: the walking skeleton, ending in the ageing chart

**Status:** ready-for-agent

Source of truth: `.scratch/amy/spec.md` and ADRs 0009 to 0012. This is slice 1 of section 11.1 of that spec.

## Problem Statement

A team lead using Jira cannot easily see how long unfinished work has sat in its current board column, or how long finished work took. They want flow metrics they can trust, on demand, without exporting data. amy v1 is designed (see the amy spec and ADRs 0009-0012) but nothing is built. This slice builds the thinnest end-to-end path through every layer so the design is proven against a real Jira shape before more is added on top.

## Solution

A signed-in system admin can approve Jira projects, create an Amy project bound to a Jira board, and see an ageing chart for it. The backend pulls issues and status history from Jira on first load and on refresh, derives per-issue facts from the board's columns, and the browser plots them. The whole path runs in CI against a fake Jira, so no live token is needed.

## User Stories

1. As an operator, I want amy configured only through properties and environment secrets (Jira base URL, email, token, database), so that I can deploy without code changes.
2. As an operator, I want the Jira token never to appear in the database, UI, logs or API responses, so that a leak elsewhere does not expose it.
3. As an operator, I want the first system admin created at startup from credentials I supply, so that there is no default password.
4. As an operator, I want amy to refuse to create that admin if no credentials are supplied, so that a misconfigured deployment cannot start with a known account.
5. As an operator, I want amy to run against its own PostgreSQL (own port in local compose), so that it does not clash with the showcase.
6. As an unauthenticated visitor, I want to be sent to the login page, so that no page shows data before sign-in.
7. As a system admin, I want to sign in with my email and password, so that I can use amy.
8. As a system admin, I want a clear message for bad credentials, so that I know what to fix.
9. As a system admin, I want to see who I am signed in as and sign out, so that I can control my session.
10. As a system admin, I want a user menu with "My permissions", so that I can see what I am allowed to do.
11. As a system admin, I want an Admin menu section, so that I can reach the screens only I may use.
12. As a user without the system admin authority, I want the Admin section hidden and its endpoints refused, so that I cannot reach screens I may not use.
13. As a system admin, I want to add a Jira project key to the allowlist, so that Amy projects may cover it.
14. As a system admin, I want to see and edit the allowlist as a grid, so that I can review what is approved.
15. As a system admin, I want to remove an allowlist entry, so that its issues stop appearing on the next load.
16. As a system admin, I want changes to the allowlist recorded in history, so that I can see who changed what.
17. As a signed-in user, I want a Projects page listing the Amy projects I can access, so that I can pick one.
18. As a signed-in user with exactly one project, I want to land on it after login, so that I skip the list.
19. As a signed-in user with no projects, I want a friendly page saying so, with a New project button, so that I know what to do next.
20. As a signed-in user, I want New project disabled with an explanation when the allowlist is empty, so that the form is never a dead end.
21. As a system admin, I want a link to the allowlist from that explanation, so that I can fix it.
22. As a signed-in user, I want to create an Amy project on one page whose sections unlock in order (name; Jira projects and optional JQL; board; Start and Done columns), so that I cannot enter inconsistent choices.
23. As a creator, I want to pick Jira projects only from the allowlist, so that I cannot expose a project nobody approved.
24. As a creator, I want a list of the boards in my chosen Jira projects, so that I do not type board ids.
25. As a creator, I want the Start and Done columns offered from my board's columns, with columns that have no statuses left out and Start defaulting to "In Progress" when present, so that I choose from real columns.
26. As a creator, I want a live count of issues in scope and issues the board returns, so that a wrong JQL or board is obvious before saving.
27. As a creator, I want to land on the new project's dashboard after saving, so that I see the result at once.
28. As a creator, I want an admin group named after the project created automatically with me as its member, so that I am its project admin.
29. As a signed-in user, I want a project dashboard with the project name, a project switcher, an "as of" time and a refresh button, so that I know how fresh the data is.
30. As a viewer, I want the ageing chart as a scatter with one position per board column (Done column and later columns excluded, status-less columns left out, other columns shown even when empty), so that I can see where work waits.
31. As a viewer, I want each point's height to be days since the issue first entered its current column, so that old work stands out.
32. As a viewer, I want a tooltip with the issue key, summary and days in the column, so that I can identify a point.
33. As a viewer, I want a click on a point to open the issue in Jira in a new tab, so that I can act on it.
34. As a viewer, I want an issue-type multi-select (default all) on the ageing card, so that I can focus on one kind of work.
35. As a viewer, I want to see how many issues are not on the board because their status maps to no column, so that nothing is silently dropped.
36. As a viewer, I want issues outside the Amy project's scope never shown, so that I only see approved data.
37. As a viewer, I want a loading state on first load and a retry button on failure, so that I am never looking at a blank chart.
38. As a viewer, I want a refresh to keep the old data on screen with a progress indicator and swap in one step, so that the chart never flickers or empties.
39. As a viewer, I want a failed refresh to keep the old data with a banner, so that I can keep working.
40. As a viewer, I want reopening a project in the same session to reuse the loaded data, so that Jira is only called on first load and refresh.
41. As a viewer, I want a clear message if the project's board columns changed in Jira, so that I know the chart is not wrong.
42. As an operator, I want a rejected Jira credential to produce one clear "amy can't sign in to Jira" error, logged at error level and never retried, so that I can fix it fast.
43. As a system admin, I want that error to show the status code and configured email (never the token), so that I can diagnose it.
44. As an operator, I want throttled Jira calls (429) retried with backoff that honours Retry-After, so that busy periods do not break loads.
45. As a viewer, I want several simultaneous refreshes of one project to share one Jira fetch, so that double clicks do not multiply Jira calls.
46. As a viewer, I want removing a Jira project from the allowlist to take its issues out of every chart on the next load, so that revoked data disappears.
47. As a developer, I want the build and all tests to run with no live Jira and no token, so that CI is stable.
48. As a developer, I want a journey test that signs in, creates an Amy project and sees ageing points against the fake Jira, so that the whole path stays proven.
49. As a developer, I want a generated 5,000-issue fixture whose payload size and backend time are measured and recorded, so that the 30 second / 5 MB budget is checked early.

## Implementation Decisions

- **New app.** An `amy` application with eight modules mirroring the showcase split (spec, domain, dao, repo, service, web, app, ui), `AppKey("amy")`, its own application spec registered by class name, its own local compose file and Postgres port (5434, database `amy_db`), no jobs module, no Hazelcast, no Elasticsearch. Each generated module hand-rolls the same generation task the showcase uses (the Gradle plugin is unproven). The app's resource processing depends on the Angular build, as in the showcase.
- **Entities in this slice** (all with history and surrogate keys per ADR-0003, generated): User, User group, User group membership, Jira project allowlist entry, Amy project, Group-to-project link. Invitation is not in this slice.
- **User.** Own entity: email (login, unique), name, password hash via the framework's delegating password encoder, lifecycle state (invited, active, deactivated), authorities. The showcase party/org model is not reused.
- **Seeding.** The first system admin is created by a startup component when no user exists, reading email and password from configuration; it refuses to create one if the password is absent. Not a SQL migration with a baked-in password.
- **Authorities.** Declare `AMY_SYSADMIN`, `AMY_PROJECT_VIEW`, `AMY_PROJECT_ADMIN` in the amy spec. Until slice 3 only the seeded system admin exists, so project endpoints are gated by `AMY_SYSADMIN` and the project access service arrives in slice 3.
- **Security.** The app supplies the authentication manager, password encoder, access-denied handler and permitted-request rules, and a UserDetails service over amy's User that unions user and group authorities (the showcase pattern). Login is the Maia web app library's session-cookie login.
- **Allowlist screens.** Generated blotter, create and edit pages, gated by `AMY_SYSADMIN`, reached from an Admin menu section.
- **Fake Jira.** A small hand-rolled server on the JDK's built-in HTTP server (module `apps/amy/fake-jira`), so no new dependency enters the platform BOM. It serves fixture sites (an LA-shaped site and a small board of hand-built edge cases) and a seeded generator for a 5,000-issue site, requires the same Basic credentials as Jira, and can be scripted to answer 429 then success or 401/403. Its `expand=changelog` is capped like Jira's.
- **Jira client.** A `jira` package in the service module built on the existing HTTP facade, extended for timeouts, response headers on non-2xx, and retry. Calls: issue search with token paging, bulk changelog (status field only), board configuration, board issues, board list. 429 retried with exponential backoff, jitter 0.7-1.3, small cap, honouring Retry-After; 401/403 -> one error type, no retry, logged at error level, token never logged. Base URL, email are properties; token is an environment secret.
- **Chart-data service** (per ADR-0009, ADR-0010, amy spec §7.1-7.2). Per issue in the Amy project's scope: key, summary, type, URL, current column (or none), board-filter flag, first entry into current column, first entry into Start column or later, latest entry into Done column or later. Response also carries column order, Start and Done columns, fetch time, unmapped count. Versioned, grows only by adding fields. Concurrent requests for one project share one in-flight fetch; nothing cached after. Allowlist checked at query time.
- **Endpoints (hand-written):** boards for chosen Jira projects; a board's columns; scope summary (issue counts); create Amy project (also creates the admin group, membership and link); list my projects; chart data.
- **Angular.** The ui module with the committed `maia-libs` symlink arrangement (NG0203 lesson), login via the generated auth store/guard, menu with Projects and the Admin section, create-project page, projects list, dashboard with a SignalStore keyed per Amy project (modelled on the toggles dashboard store), ageing card in `ag-charts-community` (ADR-0012), issue-type filter, excluded counts, loading/error/refresh states.
- **Out-of-sight details to pin in ticket 01:** how generated table-creation SQL reaches Flyway migrations (copy step); amy DB/role names and port.

## Testing Decisions

- A good test drives external behaviour only: sign in through the UI or POST the login; call endpoints; read what the dashboard shows. No assertions on internal classes, call counts, or private derivation helpers.
- Seams: (1) Playwright journey; (2) MockMvcTester black-box API tests; (3) a fake Jira HTTP server. Stage derivation is tested through the chart-data endpoint using fixtures that include reopened issues, issues that skip in progress, a column with several statuses, an unmapped status, and a capped changelog. Retry and error behaviour is tested through the same endpoint using fixtures that return 429 then 200, and 401.
- The LA-shaped fixtures are synthetic, not recordings of the live site (replacing them with scrubbed recordings is an open item that needs one more live read), plus hand-built edge cases; a seeded generator produces the 5,000-issue set.
- Prior art: black-box base class with Testcontainers Postgres; Playwright base class, login page object and user fixtures in the showcase app; the SendGrid API stub as the nearest stub-style precedent. No outbound-HTTP stub exists yet, so this slice creates it.
- A live-Jira smoke test is opt-in and never runs in the default build.

## Out of Scope

Cycle time chart and its filters; percentile lines; user groups management UI and the project settings page; per-project access service and project-admin endpoints; invites, set-password, forgot-password, deactivation; Props and toggles dashboards; Jira health indicator; real-Jira payload measurement; hosting; label and component filters; incremental refresh; OAuth and multi-site.

## Further Notes

Source of truth: the amy spec and ADRs 0009-0012 (merged to main), with the decision history in the wayfinder tickets. The Jira token never enters the repo or the spec. Playwright on Ubuntu newer than 24 needs the platform override already handled in the showcase build. **Tickets and outcome.** Broken into nine tickets under `.scratch/amy-slice-1/issues/`: 01 modules and build wiring; 02 User, login and seeded admin; 03 Angular shell with login; 04 Jira client and fake Jira; 05 Jira project allowlist and sysadmin screens; 06 create an Amy project; 07 chart data; 08 dashboard with the ageing chart; 09 payload and time measurement. All nine are implemented and merged to main. The payload budget is met with a wide margin (1.77 MB raw, 142 KB gzip, 1.4 s cold for 5,000 issues; 8.1 s with 150 ms added per Jira call); the numbers and their caveats are in section 11.1 of the amy spec.

**Deviations from the plan.** Stage derivation is tested through the chart-data endpoint, not as unit tests, so the amy spec's testing section was edited to say so. The project endpoints are admin-only (`AMY_SYSADMIN`) until the per-project access service arrives in slice 3, so the create-project and dashboard flows work only for system admins in this slice.
