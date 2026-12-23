# 02: Finder, upsert and delete ignore case

**What to build:** For a lowercased unique index, the generator produces a finder, upsert and delete that judge sameness as the database does, so a lookup never reports "no such row" for a value that would be rejected as a duplicate. See `../spec.md` and ADR-0017.

**Blocked by:** 01.

**Status:** resolved

- [x] Generated lookup names end in `IgnoreCase`
- [x] Finder and delete match regardless of case
- [x] Upsert updates the existing row when the value differs only in case; stored casing changes only if the field is modifiable
- [x] A null indexed field matches nothing
- [x] Two indexes producing the same generated names is a spec error, with a spec-level test
- [x] Behaviour tested against real Postgres in the showcase (no tests on generated text)
