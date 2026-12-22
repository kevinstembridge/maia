# Foreign key self-reference

Status: ready-for-agent

## Problem Statement

As a developer writing a Spec, I can't declare that an Entity has a foreign key to itself. `foreignKey()` needs an already built EntityDef, which doesn't exist while that Entity is still being declared.

The workaround is a plain uuid field plus a foreign key constraint added by hand in a migration. The Generator then doesn't know the field is a reference: the Entity validator doesn't check that the target exists, the delete check ignores it, and schema check and Domain docs don't see it. maia-contact does this today for the Geographic Boundary that another lies "within".

## Solution

A Spec can declare a Self-reference inside the `entity { }` block:

```kotlin
foreignKeySelfReference("within")
```

The Generator treats it as a real foreign key from the Entity to itself. It is always optional. Maia does not check for cycles.

## User Stories

1. As a Spec author, I want to declare a Self-reference with `foreignKeySelfReference()`, so that I can model records that point at other records of the same Entity.
2. As a Spec author, I want it to take the same options as `foreignKey()` (display name, placeholder text, editable by user, not creatable by user, modifiable by system, column name, constraint name), so that there is nothing new to learn.
3. As a Spec author, I want a Self-reference to be nullable without writing `nullable()`, so that the first record can exist with nothing to point at.
4. As a Spec author, I want to declare more than one Self-reference on an Entity, each under its own name, so that I can model distinct relationships.
5. As a Spec author, I want a clear spec error if I declare a Self-reference on an Entity that takes part in Entity inheritance (abstract, parent or subtype), so that I don't get an ambiguous model.
6. As a Spec author, I want a clear spec error if I declare a Self-reference on an Entity with a composite primary key, so that I learn it is unsupported before code is generated.
7. As a Spec author, I want the KDoc to say that cycles are not prevented, including a record referencing itself, so that I know to guard against them myself.
8. As an application developer, I want the generated table to have the column and foreign key constraint, so that I don't write them by hand.
9. As an application developer, I want the column and default constraint names to follow the same conventions as other foreign keys, so that an existing hand-written constraint can be adopted without a migration.
10. As an application developer, I want the Entity and its DTOs to carry the property under the declared name (`within`), so that it reads like any other foreign key.
11. As an application developer, I want to create and update records with or without a target, so that both roots and children can be stored.
12. As an application developer, I want the Entity validator to report a Violation when the target does not exist, so that I get the same result as for any other foreign key.
13. As a user of the application, I want deleting a referenced record to be refused with the existing "is referenced" message, so that I don't break other records.
14. As a user of the application, I want to delete an unreferenced record as before, so that the Self-reference doesn't get in the way.
15. As an application developer using Version history, I want a Self-reference to behave like any foreign key to a Versioned entity, so that the History entity also records the target's version (`withinVersion`).
16. As an application developer, I want schema check to verify the column and constraint, so that drift is detected.
17. As a reader of Domain docs, I want the Self-reference shown as a relationship, so that the model is described completely.
18. As a user of maia-contact, I want Geographic Boundary "within" declared as a Self-reference, so that the Generator knows about it.
19. As a user of maia-contact, I want the column and constraint to stay as they are, so that I don't need to migrate my database.
20. As a Maia contributor, I want a Self-reference in the Showcase, so that the feature is exercised end to end.
21. As a Maia contributor, I want existing Specs to generate the same code as before (Geographic Boundary aside), so that the feature carries no regression risk.

## Implementation Decisions

- **Spec DSL:** the Entity builder gains `foreignKeySelfReference(fieldName, ...)`. It has no typeahead option. No placeholder "self" target is added to `foreignKey()`.
- **Model:** the reference target is the Entity being built, so it must be resolved once that EntityDef exists. Everything downstream should see an ordinary foreign key, not a second kind of field.
- **Nullability:** always nullable. There is no way to make it required.
- **Naming:** the property is the declared name; the column follows the existing foreign key rule (`within` gives `within_id` with a surrogate primary key).
- **Spec errors:** raised for Entity inheritance and for a composite primary key.
- **Cycles:** not checked, by the Spec, the database or generated code.
- **Delete check:** counts any row that points at the target, including the target itself. A record that references itself shows as referenced until the field is cleared. The Entity's own History rows are not counted: their foreign key points at the history table, so they don't block.
- **Version history:** no new rule. The existing one (a History entity may only reference Entities with history or non-deletable ones) is satisfied by a Self-reference.
- **Self-cycles in the model:** renderers and model code that follow foreign keys from one Entity to the next must be checked for loops and for clashing names when source and target are the same Entity. This has not been verified yet.
- **maia-contact:** replace the `withinId` uuid field on Geographic Boundary with `foreignKeySelfReference("within")`. The property is renamed to `within`, a breaking change for code reading `withinId`; update the services, DAO and tests. The hand-written constraint in the existing migration stays, and its name and column already match. No new migration. Update the Spec comment that says a self-reference can't be declared.
- **Showcase:** add a small deletable Entity with a Self-reference and Version history, with its migration and whatever it needs for CRUD over HTTP.
- **Glossary:** "Self-reference" has been added. No ADR.

## Testing Decisions

Good tests check behaviour from outside: HTTP responses, stored data, spec errors and rendered docs. No tests comparing generated source text.

1. **Showcase black-box test against real Postgres (main seam).** Create and read a child with its `within`; create a root without one; an unknown target is refused by the Entity validator; the delete check reports a referenced record and not an unreferenced one. Prior art: the validation black-box tests.
2. **Spec-building test.** The two spec errors, and that a valid Self-reference builds a model. Prior art: `HistoryFkValidationTest`.
3. **Domain docs relationships test.** One case showing the Self-reference as a relationship. Prior art: `DomainDocsRelationshipsTest`.

Regression cover: the Showcase schema check integration test and the maia-contact black-box tests. Finish with a full clean build.

## Out of Scope

- Typeahead or other UI picker for choosing the target. It needs the EntityDef before it exists, so it is a separate design.
- A target-name column in Blotters or Searchable DTOs.
- Queries for children, ancestors or whole trees.
- Cycle prevention.
- Self-references on Entities in Entity inheritance or with composite primary keys.

## Further Notes

Any application outside this repo that uses maia-contact will need the `withinId` to `within` rename.
