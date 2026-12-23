# 01: A lowercased unique Database Index can be declared and exists in the database

**What to build:** An application developer declares `withFieldLowercased` in a unique `index` block, and the generated DDL creates the index on the lowercased value, with columns in declared order. The schema check recognises it. A showcase Entity proves Postgres rejects values that differ only in case. See `../spec.md` and ADR-0017.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] A showcase Entity declares a lowercased unique index; generated DDL has the expression and the declared column order
- [ ] Against real Postgres, a value differing only in case is rejected
- [ ] No finder, upsert, delete, validator check or exists endpoint is generated for this index yet (tickets 02 and 03 add them)
- [ ] Spec errors, with spec-level tests: not unique, no explicit name, unknown field, lowercased field not text
- [ ] Schema check: no differences when present; reports it missing and reports a uniqueness mismatch; matched by name, not expression text
- [ ] An index of this kind is not de-duplicated away against a plain index on the same columns
- [ ] Plain indexes produce unchanged generated code and SQL
- [ ] Subclass hierarchy: behaves like plain indexes (type discriminator), or is a spec error if that is not possible
