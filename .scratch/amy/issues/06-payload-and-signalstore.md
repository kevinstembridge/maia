Type: grilling
Status: resolved
Blocked by: 02

# Backend payload, caching and SignalStore design

## Question

Given the fetch strategy findings, decide the shape of the single DTO the backend returns and how the Angular SignalStore uses it. Cover: what is computed server-side (such as stage derivation) versus client-side, how the store is keyed per Amy project, first-load versus refresh behaviour (full versus incremental), loading and error states, whether the backend keeps a short-lived in-memory cache so several users or tabs don't each hit Jira, and what a refresh does to charts already on screen.

## Answer

- **Server derives, browser plots:** the backend uses the bulk changelog endpoint (see the fetch strategy research) and sends only derived facts, never raw status transitions. Per issue in the Amy project's scope: key, summary, issue type, Jira URL, current board column (or none if its status maps to no column), whether the board filter returns it, the time it first entered its current column, the time it first entered the start column or later, and the time it most recently entered the Done column or later. The response also carries the board's column order, the chosen start and Done columns, the fetch time, and the counts of unmapped issues and of issues excluded from cycle time because they never spent time in progress.
- **Browser:** computes ages and cycle times in days from the timestamps (so ages stay current without a refetch) and does all filtering and plotting. Changing the start or Done column needs a refetch.
- **Store:** the SignalStore is keyed per Amy project and fetches once per session. Later visits to that project reuse the store. A page reload fetches again.
- **Refresh:** a refresh is always a full pull. Incremental refresh is rejected for v1 (the docs say nothing about deleted or moved issues, and Jira results are eventually consistent); it can be added later if full pulls prove too slow.
- **Backend caching:** none beyond the request in flight. Concurrent requests for the same Amy project share one Jira fetch, which is dropped when it finishes, so a refresh always shows current data.
- **What the user sees:** first load shows a loading state and an "as of" time from the fetch time. On a refresh the old data stays on screen with a progress indicator and updates in one step. A failed refresh keeps the old data with a banner (the Jira credential message from ticket `01` when that is the cause). A failed first load shows the error with a retry button. Every fetch re-checks access on the server, and a 403 makes the store drop that project's data and show a "no access" message.
- **Left open:** real payload size is undocumented and must be measured on a large project (see the map's fog). The endpoint shape and how the generator exposes it belong to the module layout ticket.
