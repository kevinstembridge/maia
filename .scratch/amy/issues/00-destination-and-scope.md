Type: grilling
Status: resolved
Blocked by:

# Destination and scope of amy v1

## Question

What is amy, what does this map find its way to, and what are the scope-defining decisions that everything else hangs off?

## Answer

- **Destination:** a build-ready spec for amy v1 at `.scratch/amy/spec.md` plus ADRs for the hard-to-reverse choices. No amy code is written as part of this map.
- **Jira auth:** single-tenant. One Jira Cloud site (`mahanaroad.atlassian.net`), one configured email + API token. OAuth 2.0 (3LO) and multi-site are out of scope.
- **Data flow:** the amy backend holds the token and is the only thing that calls Jira. It calls Jira on the user's first load and on explicit refresh, and returns one compact DTO (issues + status-transition history). The Angular SignalStore holds that data for the session and the charts read from it. No sync tables and no scheduled job in v1. The backend still needs persistence for other things (see the map's fog).
- **v1 charts:** an ageing chart and a cycle time scatterplot, only. Others (throughput, cumulative flow, cycle time histogram) are out of scope but the chart layer should make a third cheap to add.
- **Workflow stages, cycle time and the ageing chart:** superseded by the answer to [Ageing chart edge cases and the definition of age](04-ageing-chart-edge-cases.md). In short: no `statusCategory`; the admin binds a Kanban board and picks a start column and a Done column; stages come from column order.
- **Amy project:** a named workspace covering one or more allowlisted Jira projects, optionally narrowed by JQL, with a bound board (used to map statuses to columns and to supply the ageing chart's columns and membership) and its members. The creator becomes its project admin. The board does not limit the Amy project's issue scope, so cycle time still sees issues the board filter leaves out.
- **Access:** Maia session-cookie authentication, with amy's own user entity. Access to an Amy project comes from user groups linked to it and the authorities those groups carry (no project roles); a system-wide `AMY_SYSADMIN` authority also exists. The system admin maintains an allowlist of Jira projects; Amy project creators can only choose from it. The shared token means amy filters server-side so users only receive issues from Amy projects they can access. Detail is in [Backend persistence and data model](03-backend-persistence-and-data-model.md).
- **Layout:** amy lives in `apps/amy`, mirroring the `maia-showcase` module split (spec, domain, dao, repo, service, web, app, ui), `AppKey("amy")`, no Elasticsearch or Hazelcast. The `jobs` module only if a later decision needs it.
- **Chart library:** `ag-charts-community` (same vendor as the ag-grid already used). Record as an ADR.

## Facts found while charting

- `apps/amy` exists, is empty, and is not in `settings.gradle.kts`. No app template exists.
- The job library runs jobs on demand only; there is no scheduler.
- `HttpClientFacade` (Apache HttpClient5) is the only existing HTTP client. Props masks secret-looking names but does not encrypt at rest.
- No Angular charting library is a dependency today.
- The token works against the Jira REST v3 API and the Agile API. The site has one board, `LA board` (Kanban, id 1) with columns Backlog (no statuses) / Triage / Feature Backlog / Tech Backlog / In Progress / Ready for Release / Cleanup / Done.
