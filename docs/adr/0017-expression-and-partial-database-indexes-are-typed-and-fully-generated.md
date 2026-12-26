---
status: proposed
---

# Expression and partial Database Indexes are typed in the Spec and fully generated

A Spec could only declare a Database Index over plain fields, so a Database Index such as "unique `lower(name)` within a parent, for cities and postal codes only" had to be written by hand in a migration. The Spec will declare these with typed methods (`withFieldLowercased`, `whereFieldIn`, `whereOwnSubtype`, `nullsEqual`), not raw SQL, so that a wrong field fails when the Spec is built and the generator knows enough to produce the usual finders, upsert, delete, Entity validator check and exists endpoint. Only unique Database Indexes are supported for now, they need an explicit name, and their columns keep the declared order.

`whereOwnSubtype` limits a Database Index declared on a subtype to the rows with that subtype's own type discriminator. Every Database Index in a hierarchy already includes the type discriminator as a column, but that only stops rows of different subtypes from clashing: a unique Database Index on fields that siblings share still keeps each sibling's rows unique among themselves. It is opt-in, so that existing Database Indexes do not change, and it can be combined with the other options.

`nullsEqual` makes a unique Database Index treat nulls as equal, with Postgres's `NULLS NOT DISTINCT` (Postgres 15 or later), so that two rows that both lack an optional value can clash. It is opt-in too, because by default a row with a null in any indexed field clashes with nothing. It can be combined with the other options.

## Considered Options

- **Raw SQL for the expression and condition.** It covers any Database Index without new DSL, but the generator could not build lookups from it.
- **Generate only the DDL.** Much less work, but lookups would stay hand-written and an Entity validator could not report a clash.

## Consequences

- A finder, upsert or delete called with values outside the Database Index condition fails with an argument error, because uniqueness is not guaranteed there. Returning nothing would look like a missing row. The validator and exists check report no clash, as the database would not either.
- The condition field must also be one of the Database Index's fields, so that every lookup is told its value. A Database Index whose condition is on any other field is a spec error.
- `whereOwnSubtype` needs no such field or argument check, because a subtype's lookups only ever match rows of its exact type. It does not cover rows of the subtype's own descendants. Using it on an Entity without a type discriminator is a spec error.
- The lookups of a Database Index with `nullsEqual` accept null for its nullable fields and match it to null, and the Entity validator and exists endpoint no longer skip the check when such a field is null. Using it on a Database Index with no nullable field is a spec error.
- A generated form does not check for a clash while the field is empty, so a clash on a missing value is reported only when the form is submitted.
- Lookups on a lowercased field ignore case, and their names end in `IgnoreCase`.
- The schema check matches these Database Indexes by name and uniqueness only, because Postgres rewrites expressions and conditions. A condition or null rule changed under the same name goes unnoticed.
- Because they are matched by name, two different Database Indexes with the same name in one Entity hierarchy are a spec error.
- Each new function or kind of condition needs new DSL.
