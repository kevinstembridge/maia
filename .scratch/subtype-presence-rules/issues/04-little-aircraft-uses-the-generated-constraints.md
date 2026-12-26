# 04: Little Aircraft uses the generated constraints

**What to build:** Little Aircraft's database enforces every Subtype presence rule with generated constraints. Badly formed Geographic Boundaries are still refused, now without handwritten SQL, and Parties, User Groups, Contact Mechanisms, CAA Registrations and Payment Subscriptions get the same protection wherever they need a rule.

The work is in the `mahana` repository, which consumes Maia as an included build. See `../spec.md` ("Little Aircraft").

**Blocked by:** 01 (The database refuses rows that break a Subtype presence rule)

**Status:** ready-for-agent

- [ ] The existing migration that creates the tables is edited in place. No new migration is added; databases that have already run it must be recreated, which the user has accepted
- [ ] The two handwritten Geographic Boundary constraints are gone, replaced by the generated ones
- [ ] Every other hierarchy and history table has its generated constraints, matching the regenerated SQL
- [ ] The Geographic Boundary black-box test keeps its badly formed rows and expects the new constraint names
- [ ] Any seed row or test data that breaks a constraint is corrected, and no constraint is loosened
- [ ] Mahana's ADR 0006 no longer says that a handwritten constraint enforces the links
- [ ] The finished item about constraint checks in a class hierarchy is removed from the to-do file
- [ ] The Mahana build passes: `./gradlew clean build -Dplaywright.headless=true`
