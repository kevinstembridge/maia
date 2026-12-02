# 02: Feature toggles dashboard for the system admin

**What to build:** A system admin sees a "Feature toggles" item in the Admin menu that opens Maia's toggles dashboard inside amy: each toggle with its state, activation strategies and history, and the ability to change a toggle's activation. When amy has no toggles yet the page shows a friendly empty state. The item appears only for a user holding the toggles read authority; changing a toggle needs the write authority; the endpoints refuse anyone without them. The properties and toggles authorities gate separately.

The Maia toggles starter and Angular library are added. The toggles repository needs a Hazelcast instance, which amy's design does not have: first try a configuration of the toggles library that avoids Hazelcast; if there is none, amy runs an embedded single-node Hazelcast with network joining turned off, configured as the showcase does, and the departure from "no Hazelcast" in the design (`.scratch/amy/spec.md`) is recorded. amy registers a toggle provider with no toggles yet, so adding the first toggle later is one small change. The toggle tables and schema come from a new migration written in the final shape (surrogate primary key, as the props migration did) and copied by hand from the library's generated DDL. The toggles dashboard is mounted on a route inside the signed-in area, and the toggle history route it links to is registered with an authority guard. The toggles library's "fetch for edit" endpoint carries no authority check of its own, so an explicit rule requires the matching Maia authority for it.

**Blocked by:** 01: Properties dashboard for the system admin (the Maia authorities, the seeded group and the operations URL rules).

**Status:** ready-for-agent

- [ ] The Admin menu shows "Feature toggles" only to a user holding the toggles read authority; the route and endpoints refuse everyone else, including anonymous
- [ ] A user with read but not write can view but cannot change a toggle; with write they can, and the history shows the change
- [ ] With no toggles registered the page shows a friendly empty state
- [ ] The toggles library works without breaking startup: either configured without Hazelcast, or with an embedded single-node Hazelcast with network joining off, and the choice is recorded in the design
- [ ] The migration creates the toggles schema and tables in the final shape and matches the library's generated DDL (the schema diff task is clean)
- [ ] The toggle history route is registered with an authority guard, and the "fetch for edit" endpoint requires the matching Maia authority
- [ ] Black-box tests: an endpoint-by-user table for every toggles endpoint (seeded admin, an admin with only the properties authorities, project admin, viewer, user with no group, anonymous); a Playwright test has the seeded admin open the dashboard, change a toggle (the test registers one of its own) and see the change, and a user without the authority sees no item and is refused at the address
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
