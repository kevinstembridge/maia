# 04: Jira client and fake Jira with recorded fixtures

**What to build:** The backend can read everything the ageing chart needs from a Jira Cloud site, and the whole build can do so without a live Jira or a token. A `jira` package in the service module, built on the existing HTTP facade (extended for timeouts, access to response headers on non-2xx answers, and retry), calls issue search with token paging, the bulk changelog (status field only), a board's configuration, the issues a board returns, and the board list for given Jira projects. Throttled calls (429) are retried with exponential backoff and jitter between 0.7 and 1.3, a small cap, honouring `Retry-After`. A 401 or 403 produces one error type, "amy can't sign in to Jira", with no retry, logged at error level, never including the token. Base URL and email are Spring properties and the token is an environment secret. A fake Jira server speaks the same HTTP API and serves scrubbed recordings of the real `LA` site plus hand-built edge cases (reopened issue, issue that skips in progress, a column with several statuses, a status mapped to no column, a capped changelog, a 429 then success, a 401). The implementer chooses between a test-library server (new dependency in the platform BOM) and a small hand-rolled one, and records the choice in the amy spec.

**Blocked by:** 01 (amy modules and build wiring)

**Status:** ready-for-agent

- [ ] Against the fake Jira, the client returns all issues of a multi-page search, the complete status history for them, a board's ordered columns with their statuses, the issues the board returns, and the boards of a Jira project
- [ ] A 429 followed by success is retried transparently and honours `Retry-After`; repeated 429s stop after the cap with a clear error
- [ ] A 401 or 403 makes exactly one request, raises the single credential error, and logs it at error level
- [ ] The token never appears in logs, exception messages or responses (a test asserts this)
- [ ] Fixtures are scrubbed recordings from `LA` and contain no token or credential; the edge-case fixtures listed above exist
- [ ] The build and tests need no live Jira and no token, and a live-Jira smoke test exists only as an opt-in that the default build skips
- [ ] The chosen fake-Jira approach is recorded in the amy spec
