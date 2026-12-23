# 10: Upsert on a concrete Entity with subclasses stores a passed subclass as the parent

**What to build:** An application developer who passes a subclass instance to the upsert of its concrete parent's DAO is told so immediately, instead of the row being stored as the parent with the subclass fields dropped. Upserting an instance of the parent itself keeps working. Follows ticket 06.

**Blocked by:** 06.

**Status:** resolved

- [x] The problem is first reproduced against real Postgres in the showcase
- [x] Upsert with a subclass instance fails with an argument error and writes nothing
- [x] Upsert with an instance of the parent itself still inserts and updates
- [x] Modifiable and unmodifiable hierarchies are both covered
- [x] The subclass's own DAO still upserts it
