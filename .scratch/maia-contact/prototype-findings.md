# maia-contact prototype findings (2026-12-22)

Throwaway library + app modules, real generator, compiled; migrations run on a temporary postgres:18.

## App table with a foreign key to a library entity: works
- App spec instantiates the library spec and passes its EntityDef to `foreignKey(...)`, without adding the library's `modelDef` to the app's `modelDefs`.
- Generated SQL has `REFERENCES contact.contact_mechanism_application(id)`; the history table gets a composite FK to the library's history table.
- Generated validator lookups use the library's Repo. Compiles. A link to a missing application is rejected by Postgres.

## Library-shipped reference data: works
- Library jar holds `db/contact/R__contact_reference_data.sql` (fixed ids, `ON CONFLICT (id) DO UPDATE`).
- App adds `classpath:db/contact` to Flyway locations. Applies after versioned migrations, not again when unchanged, again when the file changes.
- Upsert only: a row dropped from the file stays in the database.
- App still creates the library's tables in its own migration, as with other Maia libraries.

## Limitation found
- A Spec cannot declare a foreign key from an entity to itself: `foreignKey()` needs an already built EntityDef. So Geographic Boundary "within" is a plain uuid field plus a hand-written constraint, unless the Generator gains self references.

## Not verified
- Spring wiring of the library's repo beans in a running app.
- How `schemaDiff` treats the hand-written constraint.
