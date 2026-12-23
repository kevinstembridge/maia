# 02: Finder, upsert and delete ignore case

**What to build:** For a lowercased unique index, the generator produces a finder, upsert and delete that judge sameness as the database does, so a lookup never reports "no such row" for a value that would be rejected as a duplicate. See `../spec.md` and ADR-0017.

**Blocked by:** 01.

**Status:** ready-for-agent

- [ ] Generated lookup names end in `IgnoreCase`
- [ ] Finder and delete match regardless of case
- [ ] Upsert updates the existing row when the value differs only in case; stored casing changes only if the field is modifiable
- [ ] A null indexed field matches nothing
- [ ] Two indexes producing the same generated names is a spec error, with a spec-level test
- [ ] Behaviour tested against real Postgres in the showcase (no tests on generated text)
