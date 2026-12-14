Status: ready-for-agent

# Refuse a Stale version before validating an update

Terms (Versioned entity, Stale version, Entity validator, Validation result) are defined in `GLOSSARY.md`. See ADR 0014 for why Entity validators exist.

## Problem Statement

When a client updates an opted-in Versioned entity, the generated CRUD service reads the stored row, validates the merged state, and only then builds an updater carrying the client's version. The optimistic lock is enforced last, by the database update matching no row.

That ordering gives a stale client the wrong answer. The Entity validator runs against the stored state, which the client never saw, so the client can receive a 422 about values it did not send, or have validation pass and then fail on the lock. Neither tells the client what actually happened: its copy is out of date. On top of that, `OptimisticLockingException` has no HTTP mapping that I could find, so a stale-version failure from any source most likely reaches the client as a generic server error.

## Solution

For an opted-in Versioned entity, every generated update compares the version the client sent with the stored version immediately after finding the row, and before validating. A **Stale version** is refused with an `OptimisticLockingException` and nothing is written. The exception is mapped to an HTTP 409 problem response, so the client is told its copy is out of date, whichever check caught it: the early comparison or the database's own lock.

Entities that have not opted in, and Entities that are not versioned, behave as they do today.

## User Stories

1. As an API client, I want an update that carries a Stale version to be refused with a conflict, so that I know to reload the record rather than retry.
2. As an API client, I want a stale update to fail with the same conflict whether the stale version is caught before validation or by the database, so that I only need to handle one outcome.
3. As an API client, I want the conflict reported before any validation errors, so that I am never shown errors about values I did not send.
4. As an API client, I want an update that carries the current version to succeed, so that normal edits are unaffected.
5. As an API client, I want a successful update to advance the stored version, so that the next edit must start from the new one.
6. As an API client, I want a stale update to leave the stored row untouched, so that a conflict never half-applies.
7. As an API client, I want a request that is structurally invalid to still get its 422 before any version comparison, so that malformed requests are reported the way they are for every other Entity.
8. As an API client, I want an update to a row that does not exist to still return 404, so that a missing row is not confused with a conflict.
9. As an API client, I want single-field updates, not only the full update, to refuse a Stale version, so that no edit path bypasses the check.
10. As an API client, I want inline updates to refuse a Stale version too, so that grid edits cannot overwrite newer data.
11. As a UI developer, I want the conflict to arrive as a structured problem response with a 409 status, so that the generated forms and grids can show a "this record changed, reload" message.
12. As a UI developer, I want the problem response to say which record and which version was stale, so that I can build a helpful message without parsing text.
13. As a library maintainer, I want the 409 mapping to live in the shared web layer, so that every service built on Maia returns the same response for the same failure.
14. As a library maintainer, I want the DAO's own optimistic locking failure mapped to 409 as well, so that the entities that have not opted in are covered by the same response.
15. As a library maintainer, I want the early comparison generated for every opted-in Versioned entity, so that a Spec author does nothing extra to get it.
16. As a library maintainer, I want entities that are not versioned to generate no version comparison, so that their generated services do not change.
17. As a library maintainer, I want versioned entities that have not opted in to avoid an extra read, so that the check adds no cost where it cannot be free.
18. As a Spec author, I want the Stale version term in the glossary, so that the team uses one name for it.
19. As a maintainer, I want a stale update to be reported the same way for Entities with composite primary keys, so that the check does not depend on the key shape.
20. As a maintainer, I want the exception to carry the table, the primary key and the stale version, so that logs show exactly which write was refused.

## Implementation Decisions

- **Scope.** The early check is generated only for Entities that are both versioned and opted in to an Entity validator. Those are the services that already read the stored row before updating, so the comparison costs nothing extra. Versioned Entities that have not opted in keep relying on the database lock and do not gain a read.
- **Comparison.** For each such update, the generated service compares the version in the request with the version on the stored row. When they differ it throws `OptimisticLockingException`, the same exception type the DAO throws, carrying the table name, the primary key and the request's version as the stale version. The table name comes from the Entity's generated meta class.
- **Order within an update.** Structural validation of the request first, then the read of the stored row and the 404 for a missing row, then the version comparison, then Entity validation, then the updater and the database write. The database lock stays in place as the final authority for writes that race between the read and the update.
- **Coverage.** The comparison is emitted wherever the generator builds an updater from the request's version for an opted-in Versioned entity: the full update, the single-field updates and the inline updates. Entities whose primary key is composite use the same comparison with the key built from the request.
- **HTTP mapping.** `OptimisticLockingException` is mapped to an HTTP 409 problem response in the shared web layer. The mapping also applies when the exception comes from the DAO, so versioned Entities that have not opted in return 409 as well. The problem body identifies the table or record and the stale version. A bulk failure (`BulkOptimisticLockingException`) is out of this change.
- **Domain language.** **Stale version** is added to `GLOSSARY.md`. No ADR: the change is easy to reverse and not surprising once optimistic locking is understood.
- **Generated code.** The change is made in the generator and the generated services are regenerated. Generated files are never edited by hand.

## Testing Decisions

- **One seam: the showcase's REST black-box tests**, built on the same base class as the existing validation black-box tests. A good test sends an HTTP request and asserts the status, the response body and the stored row afterwards. It does not inspect generated code or call the DAO.
- **Fixture.** The showcase's `SomeVersioned` Entity is already versioned and opted in, so no new fixture Entity is needed.
- **Cases.**
  - Update with the current version succeeds and the stored version advances.
  - Update with a stale version returns 409 and the stored row is unchanged.
  - An update that is both stale and would fail Entity validation returns 409, not 422.
  - An update that is structurally invalid returns 422 even when its version is stale.
  - An update to a missing row returns 404.
  - Each of the above for the full update and for at least one single-field update.
- **Not tested separately.** The 409 mapping and the generated comparison are covered through the seam above. The DAO-level lock tests that already exist (`HistorySuperDaoTest`, `CompositePrimaryKeyDaoTest`) are unchanged.
- **Prior art.** `ValidationBlackBoxTest` and the other showcase black-box tests for the request and response style; `SomeVersionedCrudPlaywrightTest` for existing behaviour that must keep passing.
- **Gate.** The full clean build passes, with test changes only where a test asserted the old behaviour for a stale version.

## Out of Scope

- Versioned Entities that have not opted in gain no early check and no extra read; only the 409 mapping reaches them.
- Mapping `BulkOptimisticLockingException` to an HTTP response.
- Any change to the UI to display the conflict. The generated Angular forms and grids are not changed here, so they will show whatever they show today for a 409.
- Changing how the version is stored, bumped or recorded in History entities.
- Retrying or merging a stale update.
- Entities that are not versioned.

## Further Notes

- Two unverified points came up while scoping and should be checked at the start of the work: whether any handler already maps `OptimisticLockingException` to a status (none was found in the web or problem libraries), and whether the generated Angular forms and grids treat a 409 sensibly. The second was left out of scope on purpose.
- The generated Angular forms were observed storing the error body of a failed update without checking the status (see the Entity validators spec). A 409 body may therefore appear in the form's error area, in a shape different from a 422 body.
