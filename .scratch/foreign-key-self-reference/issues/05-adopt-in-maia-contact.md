# 05: Adopt Self-reference in maia-contact

**What to build:** Geographic Boundary "within" is declared with `foreignKeySelfReference("within")` in place of the plain uuid field. See `../spec.md`.

**Blocked by:** 01.

**Status:** ready-for-agent

- [ ] The property is renamed `withinId` to `within` across services, DAO and tests (breaking change for applications using maia-contact)
- [ ] Column and constraint names are unchanged; no new migration
- [ ] The Spec comment saying a self-reference can't be declared is updated
- [ ] maia-contact black-box tests and the full clean build pass
