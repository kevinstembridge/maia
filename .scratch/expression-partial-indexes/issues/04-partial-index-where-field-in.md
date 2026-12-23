# 04: Partial indexes with whereFieldIn

**What to build:** An application developer restricts a unique Database Index to rows where an enum field has one of a set of values, alone or combined with a lowercased field. It works from Spec to database, schema check and all generated code. See `../spec.md` and ADR-0017.

**Blocked by:** 03.

**Status:** ready-for-agent

- [ ] DDL has the `WHERE` clause; schema check is clean and matches by name and uniqueness only
- [ ] Spec errors, with spec-level tests: not unique, no explicit name, field not an enum, value not a constant of the enum, more than one condition
- [ ] Finder, upsert and delete fail with an argument error for a value outside the condition
- [ ] Upsert conflict target includes the condition and updates the existing row inside it
- [ ] Entity validator and exists endpoint report no clash outside the condition
- [ ] UI async validator agrees with the exists endpoint
- [ ] The condition does not appear in generated names
- [ ] Showcase covers rows inside and outside the condition against real Postgres
