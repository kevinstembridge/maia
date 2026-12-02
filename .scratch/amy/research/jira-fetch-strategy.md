# Jira Cloud fetch strategy: findings

Ticket: `.scratch/amy/issues/02-jira-fetch-strategy.md`. Findings only, no design.
Researched 2026-12-02 from Atlassian's published docs and official OpenAPI specs. No Jira API was called and no credentials were used.

## Sources

Rendered doc pages are too long for the fetch tool, so most operation-level facts were read from Atlassian's own OpenAPI specs, which are the files the doc pages are generated from.

- [S1] Jira Cloud platform REST v3 OpenAPI: https://dac-static.atlassian.com/cloud/jira/platform/swagger-v3.v3.json (rendered: https://developer.atlassian.com/cloud/jira/platform/rest/v3/api-group-issue-search/ and .../api-group-issues/)
- [S2] Jira Software Cloud (Agile) OpenAPI: https://dac-static.atlassian.com/cloud/jira/software/swagger.v3.json (rendered: https://developer.atlassian.com/cloud/jira/software/rest/api-group-board/)
- [S3] Rate limiting: https://developer.atlassian.com/cloud/jira/platform/rate-limiting/
- [S4] Search and reconcile: https://developer.atlassian.com/cloud/jira/platform/search-and-reconcile/
- [S5] Jira Software changelog (28 Aug 2026 entry): https://developer.atlassian.com/cloud/jira/software/changelog/
- [S6] Change notice, changelog limit (2017): https://developer.atlassian.com/cloud/jira/platform/change-notice-changelogs-are-now-limited-to-the-100-most-recent-items/
- [S7] RFC-61, enhanced search (Atlassian-authored, on the developer community site, so not docs.atlassian proper): https://community.developer.atlassian.com/t/rfc-61-evolving-search-capabilities-addressing-scalability-with-a-new-enhanced-search-api/83027
- [S8] RFC-127, Agile issue endpoints (same caveat): https://community.developer.atlassian.com/t/rfc-127-jira-software-cloud-api-changes-improving-scalability-for-software-space-issue-results/98871

## 1. Issue search: `GET|POST /rest/api/3/search/jql` [S1]

- The old `/rest/api/3/search` (offset paging) is marked deprecated, "currently being removed"; the spec records `announced 2024-10-31, effective 2025-05-01, type removed`, ref CHANGE-2046 [S1]. Use `/search/jql`.
- Pagination is token based. First page: `nextPageToken` is null/omitted. The token is "not included" in the response for the last page; `isLast` is also returned. The token "will expire in 7 days" [S1]. No `total` in the response (the response schema has `isLast`, `issues`, `names`, `nextPageToken`, `schema`, `warnings`). A separate `POST /rest/api/3/search/approximate-count` gives an estimate [S1].
- Pages must be fetched sequentially: RFC-61 states "you won't be able to get multiple pages at the same time with parallel threads" [S7].
- `maxResults`: default 50, "It returns max 5000 issues". The API "may return fewer items per page where a large number of fields or properties are requested"; the largest pages come from requesting `id`/`key` only [S1]. RFC-61 staff say the typical real range is 100 to 5000 depending on fields [S7].
- `fields`: default is `id` only (not all fields), so statuses and dates must be requested explicitly. `*all`, `*navigable`, and `-field` exclusions are supported [S1].
- JQL must be "bounded" (have a search restriction, e.g. `project = X`); `order by key desc` alone is rejected [S1]. `orderBy` max 7 fields [S1].
- `expand` is a comma-delimited string. `changelog` is allowed and returns "a list of recent updates to an issue, sorted by date, starting from the most recent" [S1].
- Consistency: search is eventually consistent. "The API doesn't provide read-after-write consistency by default"; delays "from a few seconds to minutes" are possible. `reconcileIssues` (max 50 ids, same list on every page) gives strong consistency only for the listed ids [S4, S1].
- Archived-project issues are excluded unless `includeArchivedProjects=true` [S1].
- Permission: results only include issues the token's user can Browse [S1].

## 2. Status-transition history

Two routes:

1. **`expand=changelog` on search (or GET issue).** The "recent updates" list is capped. Sources disagree on the number, and none states the current cap on the `/search/jql` reference page itself:
   - Jira Software changelog, 28 Aug 2026: use the bulk changelog endpoint "to avoid the 40-item cap imposed by `expand=changelog`" [S5]. This is the most recent first-party statement, so treat 40 as current.
   - RFC-61 (2024) proposed 20 per issue [S7]; the 2017 notice said 100 [S6]. Both are older and superseded by [S5] as far as I can tell.
   - Consequence: an issue with more than the cap of changelog entries (any change to any field counts, not just status) would silently lose its oldest transitions, and the oldest are the ones that matter for "first entry into in-progress". The cap applies to all entries, not only status changes; I could not confirm whether it is counted per history record or per changed item.
2. **Changelog endpoints (complete history):**
   - `GET /rest/api/3/issue/{key}/changelog`: paginated with `startAt`/`maxResults` (default 100), oldest first, one issue per call [S1].
   - `POST /rest/api/3/changelog/bulkfetch`: body `issueIdsOrKeys` (up to 1000 issues), `fieldIds` (up to 10 field ids, so filtering to `status` is possible), `maxResults` (default 1000, max 10000), `nextPageToken`. Response `issueChangeLogs[]` each with `issueId` and `changeHistories[]`, plus `nextPageToken`. Sorted by changelog date then issue id, oldest first [S1]. The operation description says "Bulk fetch changelogs"; the older RFC calls it experimental. I could not confirm from the docs whether it is still labelled experimental in the spec (the descriptions I read do not say so).
   - Each changelog entry has `id`, `created`, `author`, and `items[]` with `field`, `fieldId`, `fromString`, `toString`, `from`, `to` (status changes: `field = status`, with status ids in `from`/`to`) [S1].
- Related: `POST /rest/api/3/issue/bulkfetch` now accepts up to 1000 issues per call, only if `expand` excludes `changelog` (and some other values) [S5].

## 3. Agile API: boards [S2]

- `GET /rest/agile/1.0/board/{boardId}/configuration` returns `id`, `name`, `filter` (reference to the board's saved filter), `location`, `subQuery` ("Kanban only", a JQL subquery), `columnConfig` (columns in board order; each has `name`, `statuses[]` with status `id` and `self`, `min`, `max`; plus `constraintType`), `ranking`. Statuses are given as ids only, not names or categories.
- Documented rule: "the last column with statuses mapped to it is treated as the 'Done' column, which means that issues in that column will be marked as already completed." This matters for the ageing chart's "excluding the last column": the last column *with statuses*, not necessarily the last column in the list.
- `GET /rest/agile/1.0/board/{boardId}/issue`: "An issue belongs to the board if its status is mapped to the board's column." Pagination `startAt`/`maxResults`, optional `jql` filter, `fields` (default all navigable and Agile fields). Results are "limited by the property 'jira.search.views.default.max' in your Jira instance" and truncated beyond it. `expand` is "currently not used" (so no changelog here).
- This endpoint is marked `deprecated: true` in the spec. Its replacement `GET /rest/software/1.0/board/{boardId}/issue` is not deprecated and uses `nextPageToken`, `maxResults` (max 5000), `reconcileIssues`, `jql`, `fields`, and an `expand` parameter ("a comma-separated list", values not listed) [S2]. RFC-127 describes the same change: `startAt` and `total` removed, `isLast` added, eventually consistent, and a proposed changelog cap of 20 per issue if changelog expand is supported [S8]. The final removal date was only given as a 6-month deprecation window from about end of March 2026 (tentative in RFC), so removal could be around Sept-Oct 2026 or later; I could not confirm an actual removal date.
- **Kanban "Backlog" column and unmapped statuses.** The docs state only the sentence above: an issue is on the board if its status is mapped to a board column. By that rule, a Backlog column with no statuses holds no issues, and statuses not mapped to any column are not returned by the board-issue endpoint. I did not find primary documentation that describes Kanban Backlog behaviour specifically (the `/backlog` endpoint describes "incomplete issues that are not assigned to any future or active sprint", which is Scrum wording). Treat the Kanban Backlog and unmapped-status behaviour as inferred from one sentence, not confirmed. The board `filter` is a saved filter whose JQL is not returned by the configuration call (only a reference); resolving it needs `GET /rest/api/3/filter/{id}` (not read for this ticket).

## 4. Rate limits and retry [S3]

- API-token (basic auth) traffic: "API token-based traffic is not affected by this change", meaning exempt from the new points-based hourly quota (65,000 points/hour global pool) and tiered quotas, which apply to Forge/Connect/OAuth 3LO apps from 2 March 2026. Token traffic is still subject to the per-second burst limits.
- Burst: per tenant and per endpoint, token buckets, default 100 req/s for GET/POST and 50 req/s for PUT/DELETE, with custom limits on some endpoints. Per-issue write limits (20 writes per 2 s, 100 per 30 s) are irrelevant to read-only use.
- Throttled calls return HTTP 429 with `Retry-After` (seconds), `X-RateLimit-Limit/Remaining`, `X-RateLimit-Reset` (429 only, ISO 8601), `X-RateLimit-NearLimit`, and `RateLimit-Reason` (`jira-burst-based`, `jira-quota-global-based`, `jira-quota-tenant-based`, `jira-per-issue-on-write`).
- Official retry guidance: retry only idempotent requests that carry `Retry-After`; treat it as the minimum delay; exponential backoff from a base (example 2 s, doubling); multiply by random jitter 0.7 to 1.3; cap attempts (example 4). For burst limits, slow only that endpoint.
- Not confirmed: the page does not state a concrete requests-per-second figure for `/search/jql` or the changelog endpoints beyond the defaults above, and it does not say how the old "cost-based/concurrency" limits (used before the points model) apply to token traffic. The `RateLimit-Reason` list includes no concurrency or complexity-based value.

## 5. Incremental refresh

- Nothing in the docs prohibits it, and nothing in the docs prescribes it. Search supports JQL, so a query such as `project in (...) AND updated >= <timestamp>` is expressible; `updated` is a standard JQL field. Not confirmed from the pages read: JQL date-time precision is minutes (from Atlassian's JQL docs on confluence.atlassian.com, not fetched), so a safety overlap would be needed.
- Because search is eventually consistent (seconds to minutes) [S4], an "updated since last fetch" boundary can miss very recent edits unless the window overlaps or `reconcileIssues` is used for known ids.
- The docs give no way to detect deleted issues or issues that moved out of scope (for example a project move) via `updated >=`; an incremental pull would not see them. This is an inference from how a JQL filter works, not a documented statement.
- Bulk changelog fetch accepts explicit issue ids, so history for only the changed issues can be refetched. Issue changelogs are append-only in normal use, and `created` is returned per entry, but there is no documented "changelog since" filter, only `fieldIds` and issue ids [S1].
- The 40-item `expand=changelog` cap means any incremental scheme that depends on the search-embedded changelog has the same truncation problem as a full pull.

## 6. Payload size for a few thousand issues

No Atlassian source gives realistic payload sizes. The only primary facts: page size shrinks automatically for heavy requests [S1], and `*all` includes everything (comments, description in ADF, worklogs, attachments), so field selection controls size. Any number below is my arithmetic, not a documented figure.

- Rough estimate (unverified): a status-and-dates-only search row (id, key, issuetype, status with category, created, updated, resolution date, a few small fields) is around 1 to 2 KB of JSON, so 5,000 issues is roughly 5 to 10 MB uncompressed. Changelog entries are around 400 to 600 bytes each (author object dominates); at an average of 10 to 20 entries per issue that adds roughly 20 to 60 MB for 5,000 issues if all fields' history is fetched, much less if filtered to `status` via `fieldIds`. Treat these as order-of-magnitude assumptions to be measured, not sourced. The ticket noted the real site has a single board; real size would need a measured sample, which was out of scope (no API calls).
- Call count (from documented limits): search at `maxResults` in the low hundreds with a modest `fields` list means a few dozen sequential pages for several thousand issues; the bulk changelog endpoint at up to 1000 issues per request needs a handful of calls versus one per issue for the per-issue endpoint.

## Could not confirm from a primary source

1. The exact current changelog cap on search `expand=changelog` (40 per [S5], 20 and 100 per older sources), and whether it counts histories or items.
2. Kanban Backlog column and unmapped-status behaviour beyond the one-sentence membership rule.
3. Whether the bulk changelog endpoint is still labelled experimental.
4. The actual removal date of `/rest/agile/1.0/board/{boardId}/issue` and the exact `expand` values supported by `/rest/software/1.0/board/{boardId}/issue`.
5. JQL date-time precision for `updated >=`, and any documented way to detect deleted issues.
6. Any Atlassian-stated payload size or per-endpoint burst limit for search and changelog calls.
7. [S7] and [S8] are RFCs on the Atlassian developer community site (Atlassian-authored but proposals, not final docs).
