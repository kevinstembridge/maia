Type: research
Status: resolved
Blocked by:

# Jira Cloud fetch strategy

## Question

What is the right way for the backend to pull everything the charts need from Jira Cloud in one first-load or refresh? Establish from Atlassian's official docs:

- Issue search (`/rest/api/3/search/jql`): pagination model, page size limits, how to get status-transition history (`expand=changelog` on search vs per-issue changelog endpoints), and the size/performance consequences.
- Agile API: board configuration (columns and their statuses), and issues returned by a board (the board filter), including how the Kanban "Backlog" column and statuses not mapped to any column behave.
- Rate limits and throttling behaviour for API-token calls, and the right retry/backoff approach.
- Whether a refresh can be incremental (for example `updated >=` since last fetch) or must always be a full pull.
- Realistic payload size for a few thousand issues with changelogs.

Findings only; no design.

## Answer

Full findings with sources: `.scratch/amy/research/jira-fetch-strategy.md`.

- Use `/rest/api/3/search/jql`: token paging (`nextPageToken`, sequential only, 7-day expiry), no `total`, max 5000 per page but fewer with many fields, default `fields` is `id` only, JQL must be bounded, eventually consistent.
- `expand=changelog` on search is capped (40 items per the Aug 2026 Atlassian changelog; older sources say 20/100) and drops the oldest entries; complete history needs `POST /changelog/bulkfetch` (up to 1000 issues, filterable to `status` via `fieldIds`) or the per-issue changelog endpoint.
- Board columns come from `GET /agile/1.0/board/{id}/configuration` (status ids per column; the last column with statuses is "Done"); board membership rule is "status mapped to a board column". `/agile/1.0/board/{id}/issue` is deprecated in favour of `/software/1.0/board/{id}/issue` (token paging).
- API-token traffic is exempt from the points-based quota; only per-second burst limits (default 100/s GET/POST) apply. 429 + `Retry-After`; official backoff is exponential with 0.7-1.3 jitter, small retry cap.
- Incremental `updated >=` is expressible in JQL but docs say nothing on deleted/moved issues, and eventual consistency means an overlap window would be needed.
- Payload size is not documented anywhere; my estimate is single-digit MB for issues, tens of MB with full changelogs for ~5000 issues. Needs measurement.
- Unconfirmed: exact current changelog cap, Kanban Backlog/unmapped-status behaviour, agile endpoint removal date (see the research file).
