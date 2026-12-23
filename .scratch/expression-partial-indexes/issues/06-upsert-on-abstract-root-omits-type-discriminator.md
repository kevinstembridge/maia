# 06: Upsert on an abstract root Entity with subclasses omits the type discriminator

**What to build:** An application developer can call a generated upsert on the DAO of an abstract root Entity that has subclasses without it failing, or the upsert is not generated there at all. From reading the generator only (never run): the conflict target includes `type_discriminator`, but the insert adds that column only when the Entity has a discriminator value of its own. Older than the expression/partial index work; ticket-fix `b3a7021d6` covered subclasses only.

**Blocked by:** None (can start immediately).

**Status:** resolved

- [x] The failure is first reproduced against real Postgres in the showcase (close as `wontfix` with the evidence if it cannot be)
- [x] Upsert from the root DAO stores the row under the passed entity's subclass and updates it on a clash, or is not generated
- [x] Covers both modifiable and unmodifiable hierarchies, for primary key and unique Database Index upserts
- [x] Subclass upserts still pass

## Comments

Reproduced on Postgres: the modifiable root upsert failed on a null `type_discriminator`, the unmodifiable one on a `USING` column missing from its input rows. Resolved by not generating upserts on an abstract root with subclasses, since the root DAO could write only the root's columns. Primary key upserts are covered by the same rule but have no test of their own.

Not covered: the DAO of a concrete Entity with subclasses still has an upsert that writes a passed subclass as the parent, without its fields. From reading the generator only.
