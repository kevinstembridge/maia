Type: grilling
Status: resolved
Blocked by: 03

# Module layout and how amy uses the generator

## Question

Given the data model, decide what the generator produces for amy and what is hand-written. Decide which `apps/amy` modules are needed, where the Jira client lives (inside amy's service layer or a reusable `libs/` module), how the chart endpoints are exposed given the generator has no free-form custom endpoint definition, what the Angular app consumes from `libs/maia-ui-workspace`, and which Maia libraries amy depends on. Include how the build is wired (`settings.gradle.kts`, compose, init SQL) and whether amy needs a Playwright journey test in the first slice.

## Answer

- **Location and modules:** amy lives in `apps/amy` with eight showcase-style modules (spec, domain, dao, repo, service, web, app, ui), each included in `settings.gradle.kts`, using `AppKey("amy")`. No `jobs` module, since amy has no scheduled or background jobs. No Hazelcast or Elasticsearch. amy gets its own `compose.yaml` and init SQL, with a Postgres port that doesn't clash with the showcase's 5433.
- **Maia dependencies:** the web app library (login and current user, with session-cookie login), the problem library, the HTTP starter, and the Props and toggles starters with their dashboards. Also Flyway, PostgreSQL, security and actuator (the health endpoint reports Jira status, see ticket `01`). Props is never used for the Jira token. The seeded system admin user group holds `AMY_SYSADMIN` plus the Props and toggles authorities, and those dashboards show only to users holding them.
- **Jira client:** a `jira` package inside amy's service module, built on `HttpClientFacade` (search, bulk changelog, board configuration, board issues, retry and backoff). No `libs/maia-jira` until a second app needs it.
- **Generated:** entities with history, repos and services, and the CRUD endpoints, blotters and Angular pages for the sysadmin-only screens: users, user groups, group membership, group-to-project links and the Jira project allowlist, all gated by `AMY_SYSADMIN`.
- **Hand-written, backend:** a project access service that computes a user's authorities per Amy project, the Jira client, the chart-data service, the endpoints for Amy projects (create, edit, list the visible ones), project-admin group management and chart data (`GET /api/amy/projects/{id}/chart-data`, say), each going through the project access service, plus the invite and set-password flow. The generator's CRUD authorities are system-wide, so nothing that needs a per-project check can be generated.
- **Hand-written, Angular:** the Amy project pages, the chart pages, the SignalStore and the project-admin group screens, using the generated sysadmin pages unchanged. The Angular app needs the same committed `maia-libs` symlink arrangement that `maia-showcase-ui` uses, to avoid duplicate Angular copies (the NG0203 problem).
- **Testing:** the Jira client is tested against a local stub HTTP server serving recorded `LA` responses (scrubbed fixtures, including a capped changelog, a 429 with `Retry-After` and a 401). The stage logic gets plain unit tests covering the rules from the ageing chart ticket (reopened issues, skipped issues, unmapped statuses). The first slice has one Playwright journey against the same stub: a sysadmin signs in, an Amy project with a bound board exists, and both charts show points. A live-Jira smoke test is opt-in and never runs in the default build.
