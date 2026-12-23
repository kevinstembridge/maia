# 11: Primary key upsert fails in a subclass hierarchy with a natural primary key

**What to build:** An application developer can upsert by primary key through a subclass DAO when the hierarchy has a natural (non-surrogate) primary key. From reading the generator: the upsert conflicts on the key plus `type_discriminator`, which no constraint covers, because the primary key is the key alone.

**Blocked by:** 10.

**Status:** resolved

- [x] The problem is first reproduced against real Postgres in the showcase
- [x] A subclass upsert by primary key inserts, then on a clash updates (modifiable) or keeps (unmodifiable) its own row
- [x] A key already held by another subclass is reported as a duplicate key, and that row is not changed
- [x] Unique Database Index upserts are unaffected

## Comments

Reproduced on Postgres (`no unique or exclusion constraint matching the ON CONFLICT specification`). Two more bugs blocked it and are fixed here: the generated Entity updater of a natural-key Entity that is not versioned referred to a nonexistent `id` (did not compile), and the unmodifiable upsert returned a nonexistent `id` column for any natural key, in a hierarchy or not (`EmailAddress` in the showcase).
