# 01: A stale version returns 409

**What to build:** When an update to a Versioned entity is refused because its version is a **Stale version**, the client gets an HTTP 409 problem response instead of a generic server error. `OptimisticLockingException` is mapped in the shared web layer, and the body identifies the record and the stale version. This is verifiable today through the database lock alone, so it also covers Versioned entities that have not opted in to an Entity validator. See `.scratch/versioned-update-stale-check/spec.md` and `GLOSSARY.md`.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] First confirm whether any handler already maps `OptimisticLockingException` to a status; record what was found in the ticket
- [x] Updating a `SomeVersioned` with a stale version over REST returns 409 with a problem body naming the record and the stale version
- [x] The stored row is unchanged after the 409
- [x] Updating with the current version still succeeds and the stored version advances
- [x] A Versioned entity that has not opted in returns 409 for a stale update too
- [x] The mapping lives in the shared web layer, so every service built on Maia gets it
- [x] `BulkOptimisticLockingException` is left as it is
- [x] REST black-box tests (built on the showcase's existing black-box base) cover the above
- [x] Existing tests pass, with changes only where one asserted the old status for a stale version

## Findings

- No handler mapped `OptimisticLockingException` before this ticket (only validation, bad-request and blotter-too-large handlers existed).
- The database lock did NOT throw for versioned entities without version history: the generated DAO `setFields` returned 0 silently, so a stale PUT to `SomeVersioned` returned 200 and wrote nothing. The generator (`JdbcDaoRenderer`) now throws `OptimisticLockingException` on a zero update count for every versioned entity.
- No showcase entity is versioned, CRUD-updatable and not opted in, so "not opted in returns 409" is covered by the shared handler and the DAO change, not by a dedicated REST test.
- The full `clean build` cannot run `:libs:maia-ui-workspace:buildAngularJob` on this machine (Playwright host libraries missing); the build was run excluding that task and passed.
