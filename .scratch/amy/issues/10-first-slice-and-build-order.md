Type: grilling
Status: resolved
Blocked by: 08, 09

# First buildable slice, build order and spec outline

## Question

Decide what the first buildable slice of amy is and the order the rest is built in, so the spec can end with a plan someone can start on. Decide the outline of `.scratch/amy/spec.md` and the list of ADRs to write (starting from 0009, in the style of those in `docs/adr/`). Candidates for ADRs include: the Jira data flow (backend proxy, session store, no sync), board columns as the source of stages, group-linked authorities per Amy project, and the charting library. Also decide: where deployment and hosting fit (in scope for the spec or deferred), the seam that makes a third chart cheap to add, how to measure the real payload size before committing to full pulls, and which other persistence the backend will need later.

## Answer

- **Build order:** 
  1. *Walking skeleton:* the `apps/amy` modules and build wiring, the compose file, a seeded system admin who can sign in, the generated allowlist screen, creating an Amy project with a board and columns, the Jira client against the stub server, and the ageing chart. Its Playwright journey is the one from the module layout ticket. No invites, groups or cycle time yet, and the creator is the only member of their auto-created admin group. Only the seeded system admin exists until slice 3, so the project access checks can arrive then.
  2. *Cycle time and filters:* the cycle time chart with percentile lines, the per-chart filters and the excluded counts.
  3. *Access management:* user groups, project admin screens, the project access service checks on every endpoint, and the last-admin rule.
  4. *Accounts:* invite, set-password, forgot-password, resend and revoke, and deactivation.
  5. *Operations:* the Props and toggles dashboards, the Jira health indicator, and the payload measurement against a real large Jira project.
- **Spec:** `.scratch/amy/spec.md` is one standalone document, readable without the tickets, which stay as the decision history. Sections: purpose and scope; architecture and Jira data flow; Jira integration; domain model; access control; accounts; charts; screens; testing; build slices; out of scope and open items. It uses the glossary terms and does not redefine them.
- **ADRs (0009 to 0012, in the style of `docs/adr/`):** 0009 Jira data is pulled on demand through the backend into a session store with no sync tables; 0010 board columns define the workflow stages, with no `statusCategory`; 0011 access to an Amy project comes from authorities carried by user groups linked to it; 0012 `ag-charts-community` is the charting library. The single-tenant API token, the invite design and the module layout stay in the spec only.
- **Deployment:** out of scope for v1. The spec includes a configuration reference (Jira base URL and email as properties, the Jira API token and SendGrid API key as environment secrets, the from-address and public base URL, the Postgres connection, the seeded system admin's initial credentials supplied at deployment with no default, and the local-development and test profiles) and the runtime shape (one Spring Boot jar, PostgreSQL, the built Angular assets served by the app or a static host, and the health endpoint that reports Jira status).
- **Project dashboard (supersedes the tabs in the project setup ticket):** the project page is the dashboard, with no tabs. Chart cards stack in one column, and in two columns on a large viewport (the build picks the breakpoint from the existing Angular Material ones; the ageing card may span both columns if it needs the room). Ageing comes first. Each card has its own filters (ageing: issue types; cycle time: issue types and completion-date range) and its own excluded counts. The header holds the project name and switcher, the "as of" time and the refresh button, which apply to every card.
- **Project settings (supersedes the Settings tab):** a separate page at `/projects/{id}/settings`, reached from a main-menu item "Project settings" that appears only while a project is open and the user is a project admin of it. It has the Details and Access sections from the project setup ticket and a link back to the dashboard.
- **Third chart:** a new chart is one new card component and one entry in the list that builds the dashboard. The chart-data payload is versioned and only grows by adding fields. The spec states that a cumulative flow diagram would need a backend extension, since the payload carries only first-entry and latest-entry timestamps, not full transition history.
- **Payload measurement:** the walking skeleton includes a generated fixture of 5,000 issues with realistic histories served by the stub server, measuring payload size and backend time, recorded in the spec. A slice 5 task repeats it against a real large Jira project. Budget: first load under 30 seconds and under 5 MB compressed for 5,000 issues. If either is exceeded, the fallback is incremental refresh or paging, which becomes a new decision.
- **Other persistence:** nothing specific is reserved. The spec lists further persistence as an open item, to decide when a real need appears.
