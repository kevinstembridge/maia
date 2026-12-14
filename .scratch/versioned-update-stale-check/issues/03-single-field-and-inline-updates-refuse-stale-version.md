# 03: Single-field and inline updates refuse a Stale version too

**What to build:** The same early comparison in every other generated update that builds an updater from the request's version for an opted-in Versioned entity: the single-field updates and the inline updates, including Entities with composite primary keys. No edit path bypasses the check. The migration note in the framework documentation mentions the 409 and the early check. See `.scratch/versioned-update-stale-check/spec.md`.

**Blocked by:** 02

**Status:** done

- [x] A stale single-field update to `SomeVersioned` returns 409 and writes nothing; a current one succeeds
- [x] A stale inline update returns 409 and writes nothing
- [x] An opted-in Versioned entity with a composite primary key refuses a stale update the same way
- [x] The comparison sits after the 404 and before Entity validation in each of these updates, as in the full update
- [x] Entities that are not versioned, and Versioned entities that have not opted in, are unchanged
- [x] The migration note in the framework documentation describes the 409 for a Stale version and the early check
- [x] REST black-box tests (built on the showcase's existing black-box base) cover at least one single-field update and one inline update
- [x] The full clean build passes, with test changes only where a test asserted the old behaviour for a stale version

## Findings

- Verified in `CrudServiceRenderer`: the stale comparison (`render the stale version check`) is emitted inside `render validation of the updated entity`, which the full update and every inline/single-field update call after the 404 read and before Entity validation, for versioned entities with an Entity validator only. The composite key uses `existing.primaryKey`. No generator change was needed; this ticket adds the missing tests and the docs note.
- New tests: inline cases added to `StaleVersionBlackBoxTest` (current succeeds, stale 409 body, missing 404, structural 422); new `StaleVersionCompositeKeyBlackBoxTest` on `CompositePrimaryKey` (versioned, opted in, composite key, full and inline).
- `CompositePrimaryKey` is cacheable, so the composite test uses a fresh key per test instead of truncating (truncation leaves stale cache entries and caused spurious 409s).
