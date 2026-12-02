# amy v1 spec

Status: draft, assembled from the wayfinder map in `.scratch/amy/` on 2026-12-02. The tickets in `.scratch/amy/issues/` are the decision history; this document stands on its own. Terms in **bold** are defined in `GLOSSARY.md` (section "Amy"). Hard-to-reverse decisions are recorded as ADRs 0009 to 0012 in `docs/adr/`.

## 1. Purpose and scope

amy is a Spring Boot and Angular application, built on the Maia framework in this repository, that pulls issues and their status history from one Jira Cloud site and shows them as two flow-metrics charts on a project dashboard:

- an **ageing chart**: how long each unfinished issue has been in its current board column;
- a **cycle time scatterplot**: how long each finished issue took from starting to finishing.

v1 is single-tenant (one Jira site, one API token), has no scheduled sync, and has exactly those two charts. Anything not listed here is out of scope (section 12).

## 2. Architecture and data flow

(See ADR-0009.)

- The backend is the only caller of Jira. The browser never talks to Jira, and the token never reaches it.
- When a user first opens an **Amy project** in a session, and when they press refresh, the backend pulls the project's issues and their status history from Jira and returns one chart-data DTO (section 7.1). The DTO carries derived facts only; raw status transitions never leave the server.
- The Angular SignalStore holds the DTO for the session, keyed per Amy project. Charts, filters and project switching read from the store and never call Jira. A page reload fetches again.
- A refresh is a full pull, never incremental.
- The backend caches nothing beyond a fetch already in flight: concurrent requests for the same Amy project share one Jira fetch, and the result is dropped when it finishes.
- On every fetch the server re-checks the user's access (section 5). A 403 makes the store drop that project's data and show a "no access" page.
- amy's own data (users, groups, Amy projects, invitations) lives in PostgreSQL. Jira data is never stored.

## 3. Jira integration

Facts below come from Atlassian's documentation (research in `.scratch/amy/research/jira-fetch-strategy.md`) and from reading the real `LA` site.

**Calls the backend makes** (a `jira` package inside amy's service module, built on `HttpClientFacade`, no `libs/` module until a second app needs it):

| Purpose | Call |
|---|---|
| Issues in scope | `GET /rest/api/3/search/jql`: token paging (`nextPageToken`, sequential, token expires after 7 days), no `total`, default `fields` is `id` only, JQL must be bounded, results are eventually consistent |
| Complete status history | `POST /rest/api/3/changelog/bulkfetch` (up to 1000 issues per request, filterable to the `status` field). `expand=changelog` on search is capped and drops the oldest entries, so it is not used |
| Board columns | `GET /rest/agile/1.0/board/{id}/configuration`: ordered columns with their status ids |
| Issues the board returns | the board-issues endpoint. `/rest/agile/1.0/board/{id}/issue` is marked deprecated in favour of `/rest/software/1.0/board/{id}/issue` (token paging); the build uses the latter if it is available and confirms against the live site |
| Board list for project setup | `GET /rest/agile/1.0/board?projectKeyOrId=…` |

**Rate limits.** API-token traffic is exempt from the points-based quota and only hits per-second burst limits (default 100 per second for GET and POST). A throttled call returns 429 with `Retry-After`. The client retries with exponential backoff, jitter between 0.7 and 1.3, and a small retry cap, and honours `Retry-After`.

**Credential failure.** A 401 or 403 from Jira produces one clear error, "amy can't sign in to Jira", with no retries. Every user sees a short message that data can't be loaded and a system admin should be told. A system admin also sees the status code and the configured email, never the token. The failure is logged at error level and the health endpoint reports Jira as down.

**To confirm during slice 1** (not settled by a primary source): the exact current cap on `expand=changelog`; how the Kanban Backlog column and statuses mapped to no column behave on other boards (on `LA board` the Backlog column has no statuses and the status named "Backlog" maps to the Triage column); the removal date of the deprecated agile board-issues endpoint; whether the bulk changelog endpoint is still labelled experimental; the precision of `updated >=` if incremental refresh is ever revisited.

## 4. Domain model

Persistence follows the generator conventions (see section 9 for what is generated). History entities use a surrogate primary key (ADR-0003). All persisted entities below get history except the invitation.

| Entity | Fields and rules |
|---|---|
| **User** | email (unique, the login), name, password hash (the framework's `PasswordEncoder`), lifecycle state: invited, active or deactivated. Never deleted; the system admin deactivates, which blocks login and removes effective access but keeps history. amy has its own user entity; the showcase's party, org and org-role model is not reused |
| **User group** | name, a set of authorities |
| **User group membership** | links a user to a group |
| **Jira project allowlist entry** | a Jira project key the system admin has approved |
| **Amy project** | name; created by; created and updated timestamps; Jira project keys (from the allowlist); optional JQL; bound board id; Start column and Done column, stored by name |
| **Group-to-project link** | links a user group to an Amy project |
| **Invitation** | user; purpose (invite or reset); SHA-256 hash of a 256-bit random token; expiry; used-at. No history |

Deletion: users are never deleted. Amy projects, groups, memberships, links and allowlist entries can be hard-deleted (history keeps the record), except that a change which would leave an Amy project without an `AMY_PROJECT_ADMIN` group that has at least one member is refused.

## 5. Access control

(See ADR-0011.)

**Authorities.**

- `AMY_SYSADMIN`: system-wide. Held through the user or a group.
- `AMY_PROJECT_VIEW` and `AMY_PROJECT_ADMIN`: carried by user groups and only meaningful for the Amy projects a group is linked to.
- The Maia authorities for the Props and toggles dashboards. The seeded system admin group holds `AMY_SYSADMIN` plus those, and the dashboards show only to users holding them.

**Rules.**

- A user's authorities for an Amy project are the union of the authorities of their groups linked to that project. A group's authorities do not apply to projects it is not linked to. A user with no linked group cannot see the project.
- Creating an Amy project (any signed-in user may) auto-creates a group named after it (for example "<project> admins"), makes the creator its first member, gives it `AMY_PROJECT_ADMIN` and links it to the project.
- The system admin creates users, maintains the Jira project allowlist, and can edit any group, its members, its authorities and its project links. Only the system admin can give a group `AMY_SYSADMIN`.
- A project admin can create groups linked to their project, add existing users to them, and edit the members and authorities of groups linked only to their project (never `AMY_SYSADMIN`). They cannot create user accounts. A group linked to more than one project is system-admin-only.
- Every Amy project must keep at least one `AMY_PROJECT_ADMIN` group with at least one member.

**Enforcement.** Maia has no row-level checks, so one hand-written project access service computes a user's authorities per Amy project and every project endpoint goes through it. The generated CRUD for users, groups, memberships, links and the allowlist is gated by `AMY_SYSADMIN` alone.

**Scope bound.** An Amy project's scope is its allowlisted Jira project keys plus the optional JQL, and it bounds every chart. The ageing chart plots issues in the scope that the bound board's filter also returns. Issues outside the scope are dropped with no count. The allowlist is checked at query time: removing a Jira project takes its issues out of every chart on the next load, the key stays stored on the Amy project and is flagged "no longer allowed", re-adding it restores it, and a project whose keys are all disallowed shows "no accessible Jira projects". Nothing is deleted automatically.

## 6. Accounts

Login is Maia's session-cookie login (`POST /api/login`, `GET /api/current_user`). Maia has no registration, verification or password-reset flow, so everything in this section is new.

- No self-signup. The system admin creates each account by email, the user gets an invite link and sets their own password. The first system admin is seeded at deployment, with credentials supplied at deployment and no default.
- **Invite token:** 256-bit random, stored only as a SHA-256 hash, valid 7 days, single use. The user is invited until they set a password, then active. The system admin can resend (a new token, older ones stop working) or revoke (invalidate it without deleting the user). An expired, used or unknown link shows one message: "This link is no longer valid. Ask a system admin to send a new invite".
- **Email:** Maia's SendGrid module through `EmailFacade`, a small Thymeleaf template with the user's name, the link and the expiry date. A dev profile logs the link instead of sending and is never active when a real API key is configured. A failed send still creates the user, who stays invited; the system admin sees an error and can resend. The link is never shown in the UI.
- **Set-password page:** the token is validated before anything is shown. The page shows the user's email (read-only) and two password fields. Rules: 12 to 128 characters, no forced composition, not equal to the user's email or name, enforced on the server (the browser only mirrors them). A breached-password check is out of scope. On success the token is used up, the user is active, and they go to the login page with "password set, please sign in". amy does not sign them in automatically.
- **Forgotten password:** a "Forgot password?" link on the login page asks for an email address and always answers "If that address has an account, we've sent a link". Only active users receive an email. The token is the same table, hashing and single-use rules, purpose reset, expiry 1 hour; a new request invalidates any older one for that user; at most one reset email per user every 5 minutes. The link opens the same set-password page. The system admin has a "Send reset link" action on a user.

## 7. Charts

(Workflow stages: see ADR-0010.)

### 7.1 Workflow stages and the chart-data DTO

Each Amy project binds one Jira Kanban board and the project admin picks a **Start column** and a **Done column** from its columns. Stages follow column order: before the Start column is not started; from the Start column up to but not including the Done column is in progress; the Done column and after is done. `statusCategory` is not used. Statuses map to columns through the board configuration, so issues the board filter excludes still get a stage.

The backend uses the bulk changelog to derive, per issue in scope: key, summary, issue type, Jira URL, current board column (or none if its status maps to no column), whether the board filter returns it, the time it first entered its current column, the time it first entered the Start column or a later one, and the time it most recently entered the Done column or a later one. The response also carries the board's column order, the chosen Start and Done columns, the fetch time, and the counts of unmapped and excluded issues. The DTO is versioned and only grows by adding fields. The browser turns timestamps into days, so ages stay current without a refetch, and does all filtering and plotting. Changing the Start or Done column needs a refetch.

### 7.2 Ageing chart

- **Membership:** issues in scope that the board filter returns and that are before the Done column. Issues whose status maps to no board column are not plotted and are counted ("not on the board").
- **X axis:** the board's columns in order, excluding the Done column and any after it, and leaving out columns that have no statuses. Other columns appear even when empty. An issue sits in the column that holds its current status.
- **Y axis (age):** elapsed calendar days, to one decimal, from the issue's first-ever entry into its current column (any of the column's statuses). Time spent in other columns in between counts. A move between two statuses of the same column does not reset the age. A reopened issue (moved back before the Done column) appears here, aged from its first-ever entry into its current column.
- **Presentation (variant A of the prototype):** a scatter, one position per column, no percentile lines. The tooltip shows the issue key, its summary and the days in the current column. A click opens the issue in Jira in a new tab.

### 7.3 Cycle time scatterplot

- **Membership:** issues in scope whose current column is the Done column or after, and that spent time in a column from the Start column up to but not including the Done column. An issue that went straight to done is excluded and counted ("never in progress").
- **Cycle time:** elapsed calendar days, to one decimal, from the first entry into the Start column or a later one to the most recent entry into the Done column or a later one.
- **Axes:** x is the date the issue entered the Done column, in the viewer's browser timezone; y is the cycle time in days. Working days, holiday calendars and per-project timezones are out of scope.
- **Presentation (variant A):** a scatter with percentile lines P50, P70, P85 and P95, drawn only when there are five or more completed issues. The tooltip shows the issue key, summary, days and completion date; a click opens the issue in Jira.

### 7.4 Filters and counts

- Ageing card: an issue-type multi-select (default all). Cycle time card: the issue-type multi-select and a completion-date range (default the last 90 days). Filters work in the browser from the store, never call Jira, belong to their own card, and reset when the user switches Amy project.
- The "not on the board" and "never in progress" counts stay visible in their cards and ignore the filters.
- There are no hard-coded issue-type rules. Epics are excluded where the board filter excludes them (on `LA board` it does); an admin who wants epics out of the cycle time chart adds `issuetype != Epic` to the Amy project's JQL.

### 7.5 Adding a chart

A chart is an Angular card component plus one entry in the list that builds the dashboard. The chart-data DTO only grows by adding fields. A cumulative flow diagram would need full transition history, which the DTO deliberately does not carry, so it needs a backend extension. Throughput and a cycle time histogram would work from the existing fields.

## 8. Screens

**Menus.** Everyone signed in sees "Projects" and a user menu (the current user, sign out, "My permissions", as in `docs/superpowers/specs/2026-06-04-user-icon-menu-design.md`). A "Project settings" item appears only while a project is open and the user is a project admin of it, and opens `/projects/{id}/settings`. System admins also see an Admin section: Users, User groups, Group memberships, Project links, the Jira project allowlist, Props and Feature toggles. Project admins and viewers never see the Admin section.

**Projects list.** The Amy projects the user can access (name and Jira project keys) and a "New project" button. A user with exactly one project goes straight to it after login. A user with none sees a friendly page saying so, with "New project" and "or ask a system admin to add you to a group that has access". If the allowlist is empty, "New project" is disabled with an explanation, and a system admin sees a link to the allowlist screen.

**Create project (one page, not a wizard).** Sections unlock in order: name; Jira projects (a multi-select limited to the allowlist) with an optional JQL; the board (the boards in the chosen Jira projects, fetched from Jira); the Start and Done columns (dropdowns from the board's columns, columns with no statuses left out, Start defaulting to "In Progress" if the board has one). A live summary beside the form shows how many issues are in scope and how many of them the board returns. On save the creator lands on the project's dashboard.

**Project dashboard.** The project page itself, with no tabs. The header holds the project name, a project switcher, the "as of" time (the fetch time in the payload) and the refresh button, which apply to every card. Below it, chart cards (section 7) stack in one column, and in two columns on a large viewport (the build picks the breakpoint from the existing Angular Material ones; the ageing card may span both columns if it needs the room). Ageing comes first. Loading and failure states:

- First load: a loading state, then the charts. A failed first load shows the error and a retry button.
- Refresh: the old data stays on screen with a progress indicator and updates in one step. A failed refresh keeps the old data with a banner (the Jira credential message when that is the cause).
- Switching projects and revisiting reuse the store.

**Project settings (a separate page).** A link back to the dashboard and two sections:

- *Details:* the creation form, pre-filled. A banner and a highlighted dropdown appear if a stored column no longer exists in Jira, and Jira keys removed from the allowlist are listed as "no longer allowed". Changing the board or columns re-runs the live summary before saving. A Delete project button with a confirmation, refused if it would break the last-admin rule.
- *Access:* the groups linked to this project, each with its authorities (view or admin) and members. Groups linked only to this project are editable (add or remove members from existing users, change view or admin, create a new group, unlink). Groups shared with other projects are read-only with a "managed by a system admin" note.

**Accounts screens.** Login (with "Forgot password?"), the set-password page, and the generated Users screen with resend, revoke, "Send reset link" and deactivate actions.

## 9. Module layout and the generator

- amy lives in `apps/amy`, mirroring the `maia-showcase` split: `spec`, `domain`, `dao`, `repo`, `service`, `web`, `app` and `ui`, each included in `settings.gradle.kts`, `AppKey("amy")`. No `jobs` module (amy has no background jobs), no Elasticsearch, and no Hazelcast cluster: the one departure is a single embedded Hazelcast node with network joining off, because the Maia toggles repository is hard-wired to a `HazelcastInstance` cache and has no setting to avoid it. amy has its own `compose.yaml` and init SQL, with a PostgreSQL port that does not clash with the showcase's 5433.
- **Database and migrations (settled in slice 1, ticket 01).** amy's compose Postgres is `postgres:18` on host port 5434, database `amy_db`, schema `amy`, roles `amy_owner` (Flyway) and `amy_app` (runtime), created by `apps/amy/init/init-amy-db.sql`; the app listens on 3300. Each generated module hand-rolls a `maiaGeneration` task (the Gradle plugin is unproven). The dao generator writes `src/generated/sql/create_entity_tables.sql`, which is **not** run by Flyway; as in the showcase, a developer copies the new DDL into a hand-numbered migration under `dao/src/main/resources/db/migration` (`V001` creates the `amy` schema). `./gradlew :apps:amy:dao:schemaDiff` compares the spec against the local database to catch drift. The domain module needs `maia-hazelcast` on its classpath even though amy uses none, because the generator always emits an empty `HazelcastConfig`.
- Maia dependencies: the web app library (login, current user), the problem library, the HTTP starter, and the Props and toggles starters with their dashboards. Also Flyway, PostgreSQL, security and actuator. The Jira token is never put in Props (Props masks secret-looking names but does not encrypt them at rest). amy uses no secret whose name lacks a masked fragment (password, secret, key, token, credential) and no value that embeds a secret, such as a connection URL with a password in it; a black-box test guards the names.
- **Generated:** entities with history, repos and services, and the CRUD endpoints, blotters and Angular pages for the sysadmin-only screens (users, user groups, group memberships, group-to-project links, the allowlist), all gated by `AMY_SYSADMIN`. Generated code is never edited by hand.
- **Hand-written, backend:** the project access service, the Jira client, the chart-data service, the endpoints for Amy projects (create, edit, list the visible ones), project-admin group management and chart data (for example `GET /api/amy/projects/{id}/chart-data`), the invite, set-password and forgot-password flows. Generated CRUD authorities are system-wide, so nothing needing a per-project check can be generated.
- **Hand-written, Angular:** the Projects list, create and settings pages, the dashboard, the chart cards and the SignalStore. The Angular app needs the same committed `maia-libs` symlink arrangement as `maia-showcase-ui`, to avoid duplicate Angular copies (the NG0203 problem).
- **Charts:** `ag-charts-community` (ADR-0012). A prototype of both charts on real `LA` data is in `.scratch/amy/prototype/` (uncommitted, contains real issue titles, not for main).

## 10. Testing

- **Jira client:** tested against a fake Jira (the `apps/amy/fake-jira` module) over real HTTP. **Chosen approach (slice 1, ticket 04): a small hand-rolled server on the JDK's built-in HTTP server, not a test library**, so there is no new dependency in the platform BOM. It implements the endpoints amy calls over fixture data (token paging, the bulk changelog filtered by `fieldIds`, board configuration and board issues, the board list), requires the same Basic credentials as Jira, and can be scripted to answer 429 then success or 401/403. Like real Jira, its `expand=changelog` is capped at the newest 40 entries and its changelog does not record issue creation. The fixtures are generated by `apps/amy/fake-jira/tools/generate_fixtures.py`: a site shaped like the real `LA` board (its column and status ids, 13 epics dropped by the board filter) and a small board of hand-built edge cases (reopened issue, issue that skips in progress, column with several statuses, status mapped to no column, 60 later edits to a long changelog). **The LA issues are synthetic, not recorded from the live site**: replacing them with scrubbed recordings is an open item that needs one more live read. The 429 and 401 cases are scripted responses, not fixtures.
- **Stage logic:** tested through the chart-data endpoint (ticket 07) using the edge-case fixtures: reopened issues, issues that skip in progress, issues in columns with several statuses, and issues whose status maps to no column. There are no separate unit tests of the derivation.
- **Playwright:** the first slice has one journey against the same stub: the seeded system admin signs in, an Amy project with a bound board exists, and the ageing chart shows points. Later slices extend it.
- **Email:** the `emailStub` profile, extended with a helper that exposes the message body so a journey can follow an invite link.
- **Live Jira:** an opt-in smoke test (`LiveJiraSmokeTest`) that never runs in the default build (`./gradlew clean build -Dplaywright.headless=true`). Run it with `AMY_JIRA_BASE_URL`, `AMY_JIRA_EMAIL` and `AMY_JIRA_TOKEN` set and `./gradlew :apps:amy:service:test --tests '*LiveJiraSmokeTest' -Pamy.jira.live=true`.
- **Payload:** a generated site of 5,000 issues with realistic histories (`LargeSiteGenerator` in the fake-jira module: the `LA` board and status ids, several column changes per issue including the odd move backwards and skipped column, about 60% finished and 40% open, a mix of issue types with a few epics, summaries of a believable length, and some long changelogs; seeded, so the same seed always gives the same site) is served by the fake, and the chart-data endpoint is run against it. The measurement is a tagged test kept out of the default build; run it with `./gradlew :apps:amy:app:measureChartData`, which prints the numbers and writes `apps/amy/app/build/measurements/chart-data.json`. The results are in section 11.1.

## 11. Build slices and configuration

### 11.1 Build order

1. **Walking skeleton:** the `apps/amy` modules and build wiring, the compose file, a seeded system admin who can sign in, the generated allowlist screen, creating an Amy project with a board and columns, the Jira client against the stub, and the ageing chart. No invites, groups or cycle time yet. The creator is the only member of their auto-created admin group. Only the seeded system admin exists until slice 3, so the per-project access checks arrive then. Includes the 5,000-issue fixture measurement.
2. **Cycle time and filters:** the cycle time chart with percentile lines, the per-card filters and the excluded counts.
3. **Access management:** user groups, project admin screens, the project access service checks on every endpoint, and the last-admin rule.
4. **Accounts:** invite, set-password, forgot-password, resend and revoke, and deactivation.
5. **Operations:** the Props and toggles dashboards, the Jira health indicator, and the payload measurement against a real large Jira project.

**Payload budget:** for 5,000 issues, a first load under 30 seconds and a payload under 5 MB compressed. If either is exceeded, incremental refresh or paging is revisited as a new decision (ADR-0009).

**Measured (slice 1, ticket 09): the budget is met with a wide margin.** For a generated project of 5,000 issues (about 60% of them finished), measured through the real endpoint, the real Jira client and a fake Jira over loopback HTTP, on a 16-thread desktop (Intel i5-12600K):

| Measure | Result | Budget |
|---|---|---|
| Response size, raw JSON | 1,765,690 bytes (about 1.7 MB) | |
| Response size, gzip | 141,779 bytes (about 138 KB) | under 5 MB compressed |
| Backend time, first load (cold JVM), no Jira latency | 1.4 s | under 30 s |
| Backend time, repeat loads (steady state), no Jira latency | 0.87 to 0.88 s | |
| Backend time with 150 ms added to every Jira call | 8.1 s | under 30 s |
| Jira calls for one load | 46, all sequential | |

What these numbers do and do not say. The fake Jira is on loopback, so the first two time rows are amy's own work (paging, parsing, deriving each issue's stage, serializing). The 150 ms row adds an assumed latency to each of the 46 sequential calls: it is a projection, not a measurement of the real site, and it scales linearly (every 100 ms of real per-call latency adds about 4.6 s). The real Jira's page-size limits for the search and board endpoints are assumed to allow 500 issues a page, as configured, and the issues and histories are synthetic. The raw response is already under 5 MB, so the budget holds even without compression; the app does not yet switch response compression on (Spring's `server.compression.enabled`), which is a one-line change if the dashboard is ever served over a slow link. What is not measured: the time the browser takes to turn about 3,000 plotted points into a chart, and a real large Jira project (slice 5, section 11.1). The budget is not exceeded, so no question about incremental refresh or paging is raised; the decision in ADR-0009 stands.

**Real result (slice 5, ticket 04): not yet measured.** `LiveChartDataMeasurementTest` runs the same chart-data path against a real Jira project, configured by the environment, and is skipped unless the live switch and the Jira environment are set; the default build never runs it. A person with a large project runs

    AMY_JIRA_BASE_URL=https://<site>.atlassian.net AMY_JIRA_EMAIL=<email> AMY_JIRA_TOKEN=<token> AMY_JIRA_PROJECT=<key> ./gradlew :apps:amy:app:measureLiveChartData -Pamy.jira.live=true

(`AMY_JIRA_PROJECT` is the project key, default `LA`; `AMY_JIRA_BOARD_ID` optionally names the board, default the project's first board; Jira is only read). It creates the allowlist entry and an Amy project in the test database and writes numbers only (issue count, raw and gzip bytes, cold and warm backend time, whether the 30 s and 5 MB budgets were met; the Jira call count is not visible against a real site and is recorded as null) to `apps/amy/app/build/measurements/chart-data-live.json`, never titles, project names, the token or the email address. Add those numbers to the table above as a "real project" column or row, with the issue count and the date. The same measurement code runs against a small generated site in the normal build (`ChartDataMeasurementSmokeTest`) so it stays working.

### 11.2 Configuration reference

Names are suggestions; the build may adjust them.

| Setting | Where | Notes |
|---|---|---|
| Jira base URL | Spring property (for example `amy.jira.base-url`) | `https://mahanaroad.atlassian.net` today |
| Jira account email | Spring property | the account the token belongs to |
| Jira API token | environment secret (for example `AMY_JIRA_TOKEN`) | never in the database, UI, logs or repo. The token the project was prototyped with expires 2/12/27; rotation is replace the secret and restart. amy does not track expiry |
| SendGrid API key | environment secret | |
| From-address, public base URL | Spring properties | the base URL builds invite and reset links |
| PostgreSQL connection | Spring properties | |
| Seeded system admin credentials | supplied at deployment | no default |
| Local-development profile | Spring profile | logs invite links instead of sending |
| Test profile | Spring profile (`emailStub`) | captures emails in memory |

### 11.3 Runtime shape

One Spring Boot jar, a PostgreSQL database, the built Angular assets served by the app or a static host, and the actuator health endpoint, which reports Jira status. Hosting is out of scope (section 12).

## 12. Out of scope and open items

**Out of scope for v1**

- OAuth 2.0 (3LO) and multi-site Jira support.
- Syncing Jira data into PostgreSQL on a schedule.
- Charts other than the ageing chart and the cycle time scatterplot (throughput, cumulative flow, cycle time histogram).
- Working days, holiday calendars and per-project timezones.
- A breached-password check.
- Hosting and deployment: a later effort chooses where amy runs.

**Open items (decide when a real need appears)**

- Any further backend persistence beyond section 4. Nothing specific is reserved.
- Label and component filters (v1 has the issue-type multi-select and the completion-date range).
- The Jira facts listed under "To confirm during slice 1" in section 3.
- Real payload size on a large project: run `measureLiveChartData` (see "Real result" in section 11.1) and add the numbers there. Not yet run against a real site.

**Assumptions the tickets did not state explicitly; confirm in slice 1 or 3**

- `AMY_PROJECT_ADMIN` includes the ability to view the project's charts, so the auto-created admin group needs no separate `AMY_PROJECT_VIEW`.
- `AMY_SYSADMIN` allows opening any Amy project's dashboard, not only managing users, groups and the allowlist.

## Appendix: decision history

| Ticket | Topic |
|---|---|
| `issues/00-destination-and-scope.md` | destination and scope-defining decisions |
| `issues/01-jira-credential-handling.md` | how the Jira token is stored and what happens when it is rejected |
| `issues/02-jira-fetch-strategy.md` | Jira Cloud fetch strategy research |
| `issues/03-backend-persistence-and-data-model.md` | accounts, user model, groups, Amy project entity |
| `issues/04-ageing-chart-edge-cases.md` | age, cycle time, stages, edge cases |
| `issues/05-chart-designs.md` | chart prototype verdict and filters |
| `issues/06-payload-and-signalstore.md` | payload, store and refresh behaviour |
| `issues/07-module-layout-and-generator-fit.md` | modules, generated versus hand-written, testing |
| `issues/08-project-setup-and-navigation.md` | project setup, navigation, menus |
| `issues/09-invite-flow.md` | invite, set-password and forgot-password |
| `issues/10-first-slice-and-build-order.md` | build order, spec and ADR outline, dashboard |
