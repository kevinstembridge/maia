# 02: The full update refuses a Stale version before validating

**What to build:** For an opted-in Versioned entity, the generated full update compares the version in the request with the stored version right after the stored row is found, and before Entity validation. A **Stale version** is refused with `OptimisticLockingException`, which ticket 01 maps to 409, and nothing is written. A stale client is therefore told its copy is out of date instead of being shown validation errors about values it never saw. See `.scratch/versioned-update-stale-check/spec.md`.

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] The order in the generated update is: structural validation, read of the stored row and the 404, version comparison, Entity validation, updater and write
- [ ] A stale update to `SomeVersioned` returns 409 and writes nothing
- [ ] A stale update that would also fail Entity validation returns 409, not 422
- [ ] A structurally invalid request still returns 422 even when its version is stale
- [ ] An update to a missing row still returns 404
- [ ] An update with the current version still succeeds and the stored version advances
- [ ] The exception carries the table, the primary key and the request's version as the stale version
- [ ] Entities that are not versioned, and Versioned entities that have not opted in, generate no comparison and no extra read
- [ ] The database lock stays in place as the final check for writes that race the read
- [ ] Generated code is regenerated, never hand-edited
- [ ] REST black-box tests (built on the showcase's existing black-box base) cover the above
