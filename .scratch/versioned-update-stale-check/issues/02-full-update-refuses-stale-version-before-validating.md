# 02: The full update refuses a Stale version before validating

**What to build:** For an opted-in Versioned entity, the generated full update compares the version in the request with the stored version right after the stored row is found, and before Entity validation. A **Stale version** is refused with `OptimisticLockingException`, which ticket 01 maps to 409, and nothing is written. A stale client is therefore told its copy is out of date instead of being shown validation errors about values it never saw. See `.scratch/versioned-update-stale-check/spec.md`.

**Blocked by:** 01

**Status:** done

- [x] The order in the generated update is: structural validation, read of the stored row and the 404, version comparison, Entity validation, updater and write
- [x] A stale update to `SomeVersioned` returns 409 and writes nothing
- [x] A stale update that would also fail Entity validation returns 409, not 422
- [x] A structurally invalid request still returns 422 even when its version is stale
- [x] An update to a missing row still returns 404
- [x] An update with the current version still succeeds and the stored version advances
- [x] The exception carries the table, the primary key and the request's version as the stale version
- [x] Entities that are not versioned, and Versioned entities that have not opted in, generate no comparison and no extra read
- [x] The database lock stays in place as the final check for writes that race the read
- [x] Generated code is regenerated, never hand-edited
- [x] REST black-box tests (built on the showcase's existing black-box base) cover the above

## Findings

- Generator: `CrudServiceRenderer` emits the comparison right after the stored-row read and before Entity validation, in the full update and the single-field/inline updates, only for versioned entities with an Entity validator. The exception carries `XEntityMeta.TABLE_NAME`, the key (map of field to value, or the composite PK object) and the request's version.
- `maia-toggles-service` gained a `maia-jdbc` dependency because its regenerated service now references `OptimisticLockingException`.
- An empty `someString` is rejected by the web layer as 422 before the service runs, so the stale-and-invalid tests use a taken `someInt` (an Entity-validator violation).
- Build run with `./gradlew build -x :libs:maia-ui-workspace:buildAngularJob --continue --offline`. Remaining failures are Playwright UI tests (showcase: BlotterPagination, DialogForm; amy: Dashboard), not exercised by this change.
