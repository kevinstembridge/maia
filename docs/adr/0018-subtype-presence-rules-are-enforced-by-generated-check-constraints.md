---
status: proposed
---

# Subtype presence rules are enforced by generated check constraints

The subtypes of an Entity hierarchy share a table, so a column that belongs to a subtype has to be nullable even when its field is required. The database therefore accepted a row without a required value, or with a value that its subtype does not have, unless someone wrote a `CHECK` constraint by hand. The generated DDL will enforce every Subtype presence rule with a `CHECK` constraint on the type discriminator, one per column. It will also limit the type discriminator to the hierarchy's concrete types. This applies to every hierarchy and to its history table, with no flag in the Spec, because the constraints only restate what the Spec already says.

A history table's rules include the version columns of its foreign keys. Postgres skips a composite foreign key when any of its columns is null, so a missing version would otherwise switch the foreign key off unnoticed.

## Considered Options

- **Opt in per hierarchy.** No hierarchy has a reason to go without the constraints.
- **Require values, but do not refuse those of other subtypes.** A value in another subtype's column is never read, so it can only be a mistake.
- **One constraint per table or per subtype.** Fewer constraints, but a failure would not name the column at fault.

## Consequences

- A new subtype needs a migration that changes existing constraints: always the one on the type discriminator, and also those of columns whose rule it alters. Without it, the database refuses the new subtype's rows.
- The schema check compares definitions as well as names, because a new subtype changes a constraint without renaming it. Postgres rewrites a constraint when storing it, so the check creates the expected one on a temporary table, reads it back and rolls back. It therefore needs permission to create temporary tables. Database Indexes matched by name (ADR 0017) are still compared by name and uniqueness only.
- The schema check reports a missing or outdated constraint as an error, and a `CHECK` constraint that is not in the Spec as a warning, including one written by hand on purpose.
- When a subtype's field becomes required, older history rows may need a back-fill before the constraint can be changed.
- A constraint name over Postgres's 63-character limit is shortened and ends in a hash of the full name. Other generated names fail generation instead, but these are never declared, so there would be nothing in the Spec to rename.
- Conditional presence rules are not covered. The Entity validator still enforces those.
