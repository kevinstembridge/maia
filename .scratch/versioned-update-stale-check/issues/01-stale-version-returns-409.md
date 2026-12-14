# 01: A stale version returns 409

**What to build:** When an update to a Versioned entity is refused because its version is a **Stale version**, the client gets an HTTP 409 problem response instead of a generic server error. `OptimisticLockingException` is mapped in the shared web layer, and the body identifies the record and the stale version. This is verifiable today through the database lock alone, so it also covers Versioned entities that have not opted in to an Entity validator. See `.scratch/versioned-update-stale-check/spec.md` and `GLOSSARY.md`.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] First confirm whether any handler already maps `OptimisticLockingException` to a status; record what was found in the ticket
- [ ] Updating a `SomeVersioned` with a stale version over REST returns 409 with a problem body naming the record and the stale version
- [ ] The stored row is unchanged after the 409
- [ ] Updating with the current version still succeeds and the stored version advances
- [ ] A Versioned entity that has not opted in returns 409 for a stale update too
- [ ] The mapping lives in the shared web layer, so every service built on Maia gets it
- [ ] `BulkOptimisticLockingException` is left as it is
- [ ] REST black-box tests (built on the showcase's existing black-box base) cover the above
- [ ] Existing tests pass, with changes only where one asserted the old status for a stale version
