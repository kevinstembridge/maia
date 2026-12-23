# 12: Upsert records an update as CREATE in version history

**What to build:** Version history shows `UPDATE` whenever an upsert changes an existing row. Today the generated DAO decides by comparing the returned id with the passed one, so upserting an entity that carries the stored id (fetch, change, upsert) is recorded as `CREATE`.

First thought to affect natural-key Entities, but the Spec rejects version history without a surrogate primary key (ADR-0003), so that case cannot occur.

**Blocked by:** None (can start immediately).

**Status:** resolved

- [x] Reproduced against real Postgres in the showcase
- [x] An upsert that inserts records `CREATE`
- [x] An upsert that updates records `UPDATE`, whether the passed entity has the stored id or a new one

## Comments

Reproduced on Postgres: history read `CREATE, CREATE, UPDATE` for an insert and two updates. The DAO now asks Postgres whether the row was inserted (`xmax = 0`). History rows already written with the wrong change type are not corrected.
