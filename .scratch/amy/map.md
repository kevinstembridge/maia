Label: wayfinder:map

# amy

## Destination

A build-ready spec for amy v1 at `.scratch/amy/spec.md`, plus ADRs for the hard-to-reverse choices. amy is a Spring Boot and Angular app on the Maia framework that pulls issues and their status history from one Jira Cloud site and shows an ageing chart and a cycle time scatterplot. No amy code is written as part of this map.

**Reached 2026-12-02:** every ticket is resolved, and the destination is written down in `.scratch/amy/spec.md` plus ADRs 0009 to 0012 in `docs/adr/`.

## Notes

- Domain: Jira-based flow metrics (Kanban). See `GLOSSARY.md`, "Amy" section, for Amy project, Jira project, Jira project allowlist, User group, Project admin and System admin.
- Consult the `domain-modeling` skill on any ticket that settles a term, and add it to `GLOSSARY.md` straight away.
- Jira Cloud site is `mahanaroad.atlassian.net`. A working API token is held by the user outside the repo; never write the token into any file in this repo or into a ticket.
- Preference: ask the user one question at a time.
- Existing ADRs are in `docs/adr/`; write new ones in the same style, starting from 0009.

## Decisions so far

- [Destination and scope of amy v1](issues/00-destination-and-scope.md): spec-only destination; single-tenant Jira token; backend proxies Jira into a session SignalStore; ageing chart bound to a board, cycle time bound to the Amy project's status mapping; per-Amy-project roles plus a system admin and a Jira project allowlist; amy in `apps/amy`; `ag-charts-community`.

- [Jira Cloud fetch strategy](issues/02-jira-fetch-strategy.md): use search/jql with token paging; complete status history needs the bulk changelog endpoint because `expand=changelog` is capped; API-token traffic only hits per-second burst limits; payload size is undocumented and needs measuring; Kanban Backlog and unmapped-status behaviour is unconfirmed.

- [Ageing chart edge cases and the definition of age](issues/04-ageing-chart-edge-cases.md): no `statusCategory`; admin binds a board and picks start and Done columns; age is calendar days since first-ever entry into the current column; cycle time is first start to latest Done, excluding issues that skipped in progress; the current column decides an issue's chart; no hard-coded issue-type rules.

- [Backend persistence and data model](issues/03-backend-persistence-and-data-model.md): admin-created accounts with invite links and no self-signup; amy's own user entity; access through user groups linked to Amy projects with authorities scoped to those links (no project roles); Amy project stores keys, JQL, board id and start and Done columns by name; the allowlist is enforced at query time; history on all access entities and users are deactivated, never deleted.

- [How the Jira token is stored and supplied to the backend](issues/01-jira-credential-handling.md): base URL and email are Spring properties; the token comes only from the environment or a secrets mount; nothing in the database or UI; rotation means a restart; a rejected token gives one clear error, no retries, and a failing health endpoint.

- [Backend payload, caching and SignalStore design](issues/06-payload-and-signalstore.md): the backend derives per-issue timestamps and flags from the bulk changelog and never sends raw transitions; the browser computes days and does the filtering and plotting; the store is keyed per Amy project, fetched once per session; refresh is always a full pull; the backend only shares in-flight fetches; the old data stays on screen during and after a failed refresh.

- [Module layout and how amy uses the generator](issues/07-module-layout-and-generator-fit.md): eight modules in `apps/amy` with no jobs module and its own compose file; depends on the Maia web app, problem, HTTP, Props and toggles libraries; the Jira client is a package in the service module; sysadmin screens are generated while everything needing a per-project check or Jira is hand-written behind a project access service; the Jira client is tested against a stub server with recorded fixtures.

- [What the ageing chart and cycle time scatterplot look like](issues/05-chart-designs.md): both charts use variant A, a scatter (by board column for ageing, by completion date for cycle time); percentile lines on cycle time only; tooltips and click-through to Jira; date range and issue-type filters work in the browser from the store; excluded counts stay visible.

- [Amy project setup and navigation](issues/08-project-setup-and-navigation.md): one-page create form with sections that unlock in order and a live issue-count summary; a Projects list with direct entry for single-project users; a project dashboard of chart cards (two columns on a large viewport); a separate Project settings page from the main menu with Details and Access sections; the Admin menu is for system admins only; helpful empty states.

- [Invite and set-password flow](issues/09-invite-flow.md): 256-bit tokens stored hashed, 7 days and single use for invites, with resend and revoke; SendGrid through `EmailFacade` with a dev profile that logs the link and the stub for tests; 12 to 128 character passwords with no composition rules; a forgotten-password flow reusing the same token table with 1-hour reset tokens.

- [First buildable slice, build order and spec outline](issues/10-first-slice-and-build-order.md): walking skeleton first (ending in the ageing chart), then cycle time and filters, access management, accounts and operations; one standalone spec with four ADRs (0009 to 0012); hosting out of scope with a configuration reference; the project page is a dashboard of chart cards registered in a list; payload measured against a 5,000-issue fixture with a 30 second and 5 MB budget.

## Not yet specified

- **Backend persistence beyond the data model ticket:** the user said the backend will need persistence "for other things we'll determine later". Beyond the entities already named in the data model ticket, what else is stored (saved chart settings, user preferences, audit)?
- **More filters:** label and component filters (v1 has date range and issue type only).

## Out of scope

- OAuth 2.0 (3LO) and multi-site Jira support: v1 is single-tenant with an API token.
- Syncing Jira data into Postgres on a schedule: v1 pulls on demand into a session store.
- Charts other than the ageing chart and the cycle time scatterplot (throughput, cumulative flow, cycle time histogram).
- Building amy: this map ends in a spec.
- Hosting and deployment of amy: the spec carries a configuration reference and the runtime shape only, and a later effort chooses where it runs.
