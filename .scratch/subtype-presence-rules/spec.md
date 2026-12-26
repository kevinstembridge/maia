# Generated check constraints for Subtype presence rules

Status: ready-for-agent

## Problem Statement

As an application developer, I declare a field of a subtype as required, but the database does not enforce it. The subtypes of an Entity hierarchy share a table, so the generated DDL has to make the column nullable. The database then accepts a row that lacks a required value, a row with a value that its subtype does not have, and a row whose type discriminator is no known type.

I can write `CHECK` constraints by hand, as Little Aircraft does for Geographic Boundaries, but that repeats what the Spec already says. The other hierarchies go without, and the schema check knows nothing about the constraints, so nobody notices when they fall behind the Spec.

## Solution

The generated DDL enforces every **Subtype presence rule** (see `GLOSSARY.md`) with `CHECK` constraints on the type discriminator, for every Entity hierarchy and its history table. Nothing has to be declared. The schema check reports a constraint that is missing or no longer matches the Spec, and its fix SQL puts it right. Little Aircraft's handwritten constraints are replaced by generated ones.

## User Stories

1. As an application developer, I want the database to refuse a row that lacks a required field of its subtype, so that bad data cannot be stored by any route.
2. As an application developer, I want the database to refuse a row with a value for a field that its subtype does not have, so that mistakes are not stored where nothing reads them.
3. As an application developer, I want a subtype's nullable field to stay optional for that subtype, so that valid rows are accepted.
4. As an application developer, I want a column that siblings share to be judged by each subtype's own declaration, so that it can be required in one, optional in another and absent from a third.
5. As an application developer, I want a subtype to be held to the fields it inherits from an intermediate subtype, so that hierarchies of any depth are covered.
6. As an application developer, I want the database to refuse a type discriminator that is not a concrete type of the hierarchy, so that a misspelt type fails on insert and not when the row is read.
7. As an application developer, I want an abstract Entity's type discriminator to be refused, so that no row claims a type that cannot be instantiated.
8. As an application developer, I want the constraints without setting a flag, so that no hierarchy is left out by accident.
9. As an application developer, I want one constraint per column, named after the table and column, so that a failure tells me which value is wrong.
10. As an application developer, I want no constraint on a column that needs no rule, so that the DDL stays readable.
11. As an application developer, I want no change to the DDL of an Entity without subtypes, so that upgrading Maia changes only hierarchies.
12. As an application developer, I want the same constraints on the history table, so that recorded versions are as complete as the originals.
13. As an application developer, I want a history row to need the version that goes with each required foreign key, so that Postgres does not silently skip the composite foreign key.
14. As an application developer, I want a long constraint name to be shortened for me, so that generation does not fail over a name I never chose.
15. As an application developer, I want a shortened name to be the same on every run and different for every column, so that generated code is stable and names do not clash.
16. As an application developer, I want generated constraints in a stable order with their types in a stable order, so that regenerating causes no needless differences.
17. As an application developer, I want the schema check to report a missing constraint as an error, so that I know the database is out of date.
18. As an application developer, I want the schema check to report a constraint whose definition differs from the Spec as an error, so that I find out about a forgotten migration for a new subtype before its first insert fails.
19. As an application developer, I want the schema check to report no difference when the constraints are up to date, however Postgres rewrites them, so that there are no false alarms.
20. As an application developer, I want the schema check to report a `CHECK` constraint that is not in the Spec as a warning, so that I notice leftovers without the check failing on one I wrote on purpose.
21. As an application developer, I want the schema check to leave the database as it found it, so that running it is safe.
22. As an application developer, I want a clear message when the schema check may not create temporary tables, so that I know which permission to grant.
23. As an application developer, I want the fix SQL to add a missing constraint, so that I do not write it by hand.
24. As an application developer, I want the fix SQL to replace an outdated constraint in one statement, so that a failure leaves the old one in place.
25. As an application developer, I want a comment above each such statement saying that offending rows must be fixed first, so that I understand a failure.
26. As an application developer, I want the drop of an unexpected constraint to be commented out, so that the fix SQL never removes one I meant to keep.
27. As a reader of the schema check's JSON output, I want it to include these differences too, so that both formats say the same.
28. As a Little Aircraft developer, I want the handwritten Geographic Boundary constraints replaced by generated ones, so that the Spec is the only source of the rules.
29. As a Little Aircraft developer, I want Parties, User Groups, Contact Mechanisms and Payment Subscriptions to get the same protection, so that every hierarchy is covered.
30. As a Little Aircraft developer, I want badly formed Geographic Boundaries to be refused as they are today, so that the change loses no protection.

## Implementation Decisions

ADR 0018 records the main decisions and should be respected.

**Which rule a column gets**

- Consider each column that the DDL makes nullable, and each concrete type of the hierarchy. For that type the column is *required* (it has the field, declared or inherited, and the field is not nullable), *optional* (it has the field, nullable) or *absent* (it does not have the field).
- Fields are matched by column name, because siblings may each declare a field for the same column.
- The constraint demands a value for the types where the column is required, and refuses one for the types where it is absent. Where it is optional, it says nothing.
- A column that is optional for every concrete type gets no constraint. That includes every nullable field declared on the root Entity.
- A column that is required for every concrete type still gets one, and stays nullable. Column nullability does not change in this work.
- Columns that are already `NOT NULL`, derived fields and the effective range column get no constraint.
- Abstract Entities are never listed, even when they declare a type discriminator, as Little Aircraft's Party does.
- The type discriminator gets its own constraint listing the concrete types.

**DDL**

- The constraints are part of the expected schema that the generator extracts from the Spec, so the DDL renderer, schema check and fix SQL share one definition.
- They are rendered inside the `CREATE TABLE` statement, after the primary key.
- The name is `<table>_<column>_chk`, without the schema. A name over 63 characters is cut and ends in a short hash of the full name, keeping within the limit. Other generated names still fail generation when they are too long.
- Types within a constraint are sorted.
- Values are quoted as SQL literals.
- Applies to history tables on the same terms, including the version columns that Maia adds beside foreign keys.

**Schema check**

- Constraints are matched by name, as Postgres folds it, and then by definition.
- Definitions are compared as Postgres stores them. The check creates a temporary table with the expected columns and constraints, reads the definitions back and rolls back. It does not parse or normalise the text itself.
- Missing and different constraints are errors. Extra `CHECK` constraints are warnings. This covers every table in the Spec, not only hierarchies. `NOT NULL` is not a `CHECK` constraint and must not be reported as one.
- If a column that a constraint needs is missing from the database, both are reported.
- Failure to create the temporary table is reported as such, not as a failure to connect.
- The console and JSON reports both include the new differences.

**Fix SQL**

- Missing: a live statement that adds the constraint. Different: one live statement that drops and adds it. Each has a comment saying that rows breaking the rule must be fixed first.
- These statements come after those that add columns, because a constraint may refer to a new column.
- Extra: a commented-out drop under a warning.

**Maia showcase**

- Add one new migration with the constraints for all of the showcase's hierarchies and their history tables. Do not edit earlier migrations.

**Little Aircraft** (separate repository, consumes Maia as an included build)

- Edit the existing migration that creates the tables in place, replacing the two handwritten constraints and adding the generated ones to every hierarchy and history table. Databases that have already run it must be recreated; the user has confirmed that this is acceptable.
- Change seed rows or test data that break a constraint, never the constraint.
- Update ADR 0006, which says that a handwritten constraint enforces the links, and remove the finished item from the to-do file.

## Testing Decisions

Good tests here show which rows Postgres refuses and what the schema check says. They do not test how the introspector, comparator or fix SQL generator work inside, so those get no new tests of their own. These seams were agreed with the user.

- **Main seam: a Spec in, a real Postgres out.** In the schema check module, declare a small Spec in the test and run its generated DDL in the Postgres container. Then:
  - Insert good and bad rows, and assert which are refused and by which constraint. Cover a required, an optional and an absent column; a column shared by siblings that differ on whether it is required; an inherited field at two levels; an unknown type and an abstract type; and a history row without a foreign key's version.
  - Run the schema check and expect no differences.
  - Drop one constraint, change another and add an unknown one. Expect two errors and one warning.
  - Run the fix SQL, and expect no errors.
  - Assert that the check leaves no table behind.
  - Prior art: the showcase schema check integration test, which already drifts, fixes and re-checks Database Indexes.
- **Showcase**: the existing test that its migrations match its Spec covers the new migration. The existing showcase tests show that generated repositories write rows that satisfy the constraints.
- **DDL text**: a few cases in the existing DDL renderer test: no constraint for a column that needs no rule, none for an Entity without subtypes, and a long name shortened to a stable, unique one.
- **Little Aircraft**: the existing Geographic Boundary black-box test keeps its badly formed rows and expects the new constraint names. The rest of the suite shows that real writes satisfy the constraints.

Build both projects with `-Dplaywright.headless=true`.

## Out of Scope

- `CHECK` constraints for Conditional presence rules (`requiredUnless`, `forbiddenWhen`). The Entity validator still enforces those.
- Constraints for other declared limits, such as length or enum values.
- Checking that a foreign key refers to the right subtype, for example that a City's country is a Country.
- Translating a failed constraint into a Violation or a friendly message.
- Changing which columns are nullable.
- Comparing the definitions of Database Indexes that are matched by name (ADR 0017).
- Any DSL to switch the constraints off or name them.

## Further Notes

- A new subtype always needs a migration to existing constraints, at least the one on the type discriminator.
- When a subtype's field becomes required later, older history rows may need a back-fill before the constraint can change.
- "Subtype presence rule" is the domain term. Use "check constraint" only for the database object.
- Suggested order: DDL and showcase migration, then schema check and fix SQL, then Little Aircraft. The showcase migration test cannot detect missing constraints until the schema check supports them.
- The glossary entry and ADR 0018 are written but not committed. ADR 0018 has status `proposed`.
