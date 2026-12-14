# 03: Single-field and inline updates refuse a Stale version too

**What to build:** The same early comparison in every other generated update that builds an updater from the request's version for an opted-in Versioned entity: the single-field updates and the inline updates, including Entities with composite primary keys. No edit path bypasses the check. The migration note in the framework documentation mentions the 409 and the early check. See `.scratch/versioned-update-stale-check/spec.md`.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] A stale single-field update to `SomeVersioned` returns 409 and writes nothing; a current one succeeds
- [ ] A stale inline update returns 409 and writes nothing
- [ ] An opted-in Versioned entity with a composite primary key refuses a stale update the same way
- [ ] The comparison sits after the 404 and before Entity validation in each of these updates, as in the full update
- [ ] Entities that are not versioned, and Versioned entities that have not opted in, are unchanged
- [ ] The migration note in the framework documentation describes the 409 for a Stale version and the early check
- [ ] REST black-box tests (built on the showcase's existing black-box base) cover at least one single-field update and one inline update
- [ ] The full clean build passes, with test changes only where a test asserted the old behaviour for a stale version
