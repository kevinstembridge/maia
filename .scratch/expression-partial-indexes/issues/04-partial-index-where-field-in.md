# 04: Partial indexes with whereFieldIn

**What to build:** An application developer restricts a unique Database Index to rows where an enum field has one of a set of values, alone or combined with a lowercased field. It works from Spec to database, schema check and all generated code. See `../spec.md` and ADR-0017.

**Blocked by:** 03.

**Status:** resolved

- [x] DDL has the `WHERE` clause; schema check is clean and matches by name and uniqueness only
- [x] Spec errors, with spec-level tests: not unique, no explicit name, field not an enum, value not a constant of the enum, more than one condition
- [x] Finder, upsert and delete fail with an argument error for a value outside the condition
- [x] Upsert conflict target includes the condition and updates the existing row inside it
- [x] Entity validator and exists endpoint report no clash outside the condition
- [x] UI async validator agrees with the exists endpoint
- [x] The condition does not appear in generated names
- [x] Showcase covers rows inside and outside the condition against real Postgres

## Comments

- Added rule: the condition field must be one of the index's fields, else a spec error (see ADR-0017). Without it a lookup could not be told whether the row is inside the condition.
- The generated multi-field async validator is used by no signal form (as for any multi-field index), so UI agreement is shown by a single-field partial index; the client adds no condition logic of its own.
