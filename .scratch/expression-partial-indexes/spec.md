# Expression and partial Database Indexes in the Spec

Status: ready-for-agent

## Problem Statement

As an application developer, I can declare a Database Index in the Spec only over plain fields. I cannot say "these values may not clash regardless of letter case", or "this rule applies only to rows meeting a condition".

Little Aircraft needs both: a Geographic Boundary's name must be unique within its parent and type, ignoring case, but only for cities and postal codes. That index is written by hand in a migration, the matching lookup is a hand-written DAO, and the generator and schema check know nothing about either.

## Solution

The Spec gains two typed declarations inside an `index` block: a lowercased field and a condition restricting a field to a set of values. A unique Database Index using either is fully generated: DDL, schema check expectation, finder, upsert, delete, Entity validator check, exists endpoint and UI async validator. Lookups behave exactly as the database judges clashes.

```kotlin
index {
    unique()
    indexName("geographic_boundary_typed_name_key")
    withFieldAscending("within")
    withFieldAscending("type")
    withFieldLowercased("name")
    whereFieldIn("type", "CITY", "POSTAL_CODE")
}
```

## User Stories

1. As an application developer, I want to declare that a field is compared lowercased in a unique Database Index, so that names differing only in case cannot both be stored.
2. As an application developer, I want to declare that a unique Database Index covers only rows where a field has one of a set of values, so that the rule applies only where the domain requires it.
3. As an application developer, I want to use both declarations on one index, so that I can express the Geographic Boundary name rule.
4. As an application developer, I want to use either declaration on its own, so that I can declare a purely case-insensitive or a purely partial index.
5. As an application developer, I want the columns of such an index to keep the order I declare them, so that the index serves the queries I designed it for.
6. As an application developer, I want plain indexes to behave as they do today, so that upgrading Maia changes no existing generated code or SQL.
7. As an application developer, I want the generated DDL to contain the lowercased expression and the condition, so that I no longer hand-write these indexes.
8. As an application developer, I want a finder for such an index, so that I can fetch the row that would clash without writing SQL.
9. As an application developer, I want lookups on a lowercased field to ignore case, so that a lookup never reports "no such row" for a value the database would reject as a duplicate.
10. As an application developer, I want the names of case-insensitive lookups to end in `IgnoreCase`, so that the behaviour is visible where they are called.
11. As an application developer, I want a finder called with a value outside the index condition to fail immediately, so that a programming mistake is not mistaken for a missing row or return one of several matches.
12. As an application developer, I want the generated upsert to conflict on the same expression and condition as the index, so that it updates the existing row instead of failing.
13. As an application developer, I want an upsert called with a value outside the condition to fail immediately, so that it cannot silently create duplicates.
14. As an application developer, I want the generated delete to ignore case on lowercased fields, so that it removes the row the finder would return.
15. As an application developer, I want a delete called with a value outside the condition to fail immediately, so that it cannot remove several rows by accident.
16. As a user, I want the Entity validator to report a Violation when my value clashes ignoring case, so that I see a friendly message rather than a database error.
17. As a user, I want no Violation for a row outside the condition, so that values the database accepts are not refused.
18. As a user, I want editing a row without changing its indexed values not to report a clash with itself, so that I can save.
19. As an API client, I want an exists endpoint, where declared, to ignore case and to report no clash outside the condition, so that it agrees with what a save would do.
20. As a user of a generated form, I want the async validator to agree with the server, so that the form neither blocks a valid value nor accepts a clashing one.
21. As an application developer, I want a null indexed field to clash with nothing, so that behaviour matches the database and today's validator.
22. As an application developer, I want the schema check to report a missing index of these kinds, so that I know the database is out of date.
23. As an application developer, I want the schema check to report no difference when the index is present, so that it gives no false alarms.
24. As an application developer, I want the schema check to report a uniqueness mismatch on these indexes, so that a non-unique index under the right name is caught.
25. As an application developer, I want a spec error if such an index is not unique, so that I do not rely on behaviour that is not generated.
26. As an application developer, I want a spec error if such an index has no explicit name, so that the name is stable and meaningful.
27. As an application developer, I want a spec error if I name a field that does not exist, so that typos fail before a migration runs.
28. As an application developer, I want a spec error if I lowercase a field that is not text, so that the mistake is caught early.
29. As an application developer, I want a spec error if a condition names a value the field's enum does not have, so that the condition cannot silently match nothing.
30. As an application developer, I want a spec error if two indexes would produce the same generated names, so that I do not get uncompilable code.
31. As a Little Aircraft developer, I want the Geographic Boundary name index declared in the Spec, so that the schema has one source of truth.
32. As a Little Aircraft developer, I want the hand-written case-insensitive finder replaced by the generated one, so that there is less code to maintain.
33. As a User saving a Postal Address, I want an existing city or postal code to be reused whatever case I type, so that nothing changes for me.

## Implementation Decisions

- ADR-0017 records the main decisions and should be respected.
- **Spec DSL**: the index builder gains `withFieldLowercased(field)` and `whereFieldIn(field, values...)`. Both are typed; no raw SQL. `lower` is the only expression and `whereFieldIn` the only kind of condition, one per index.
- An index using either must be unique and have an explicit name. A lowercased field must be text. A condition field must be an enum, and the values must be constants of it. A condition field must also be one of the index's fields, so that every lookup is told its value.
- Such an index keeps the declared field order. Plain indexes keep today's ordering (by the Entity's field order, not the block's).
- **DDL**: the generator renders `lower(column)` for lowercased fields and a `WHERE` clause for the condition.
- **Schema check**: these indexes are matched by name and uniqueness only; the expression and condition text are not compared. Today indexes are matched by column set, and introspection loses expression columns, so both the expected and actual sides need to carry what is needed to match by name. Plain indexes keep column-set matching. Expected indexes are currently de-duplicated by column list, which must not collapse a new-kind index into a plain one.
- **Finder, upsert, delete**: lowercased fields compare lowercased on both sides. A value outside the condition is an argument error. The upsert conflict target includes the expression and the condition. The upsert still updates only modifiable fields, so stored casing changes only if the field is modifiable.
- **Entity validator and exists endpoint**: apply the same case rule. A row outside the condition never clashes. A null indexed field never clashes.
- **Naming**: generated names gain `IgnoreCase` for lowercased lookups. The condition does not appear in names. A collision between two indexes is a spec error.
- **UI**: the async validator follows the exists endpoint.
- **Little Aircraft** (separate repository, consumes Maia as an included build): declare the index on Geographic Boundary under its current name, replace the hand-written find-by-name with the generated finder, keep the hand-written advisory lock, and replace the hand-written SQL and its comment in the migration with generated SQL. No new migration is needed.

## Testing Decisions

Good tests exercise behaviour against a real database or API. Do not add renderer tests that assert generated SQL or Kotlin text.

- **Main seam, Maia showcase**: give a showcase Entity an index using both declarations, with a validator and an exists endpoint. Against real Postgres, test the finder, upsert, delete, the fail-fast calls, the Entity validator, the exists endpoint and the database's rejection of clashes. Cover case differences, rows outside the condition and null fields. Prior art: the showcase validation black-box tests and DAO tests.
- **Schema check**: the existing showcase schema check integration test covers the new index with no differences. Missing index and uniqueness mismatch fit the existing comparator tests.
- **Spec building**: spec-level tests only for the spec errors.
- **Little Aircraft**: the existing reference data black-box test (which asserts the index name) and address tests show behaviour is unchanged.

## Out of Scope

- Other expressions, and other conditions (`IS NULL`, ranges, `AND`/`OR`).
- Non-unique expression or partial indexes, including their effect on single-effective-record exclusion constraints.
- Raw SQL in the Spec.
- GIN, `INCLUDE`, `NULLS NOT DISTINCT` and other index features.
- Comparing expression or condition text in the schema check.

## Further Notes

- "Database Index" is now a term in Maia's glossary; "Index" alone means an Elasticsearch index.
- A condition changed under the same index name is not detected by the schema check.
- Not discussed: these indexes on a subclass hierarchy, where Maia appends the type discriminator to index columns. Keep that behaviour consistent with plain indexes, or raise a spec error if it cannot be.
