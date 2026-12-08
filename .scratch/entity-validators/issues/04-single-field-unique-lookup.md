# 04: Single-field unique lookup

**What to build:** An opted-in Entity's single-field unique indexes are checked by the Entity validator through a generated unique-value lookup. The lookup interface is generated in the domain layer, so the validator takes it through its constructor and a unit test can use a fake. A default implementation is generated in the repo layer on top of the repo's existing queries and registered as a Spring bean, and the generated CRUD service wires it in. The lookup answers "does any row other than this primary key hold this value?", so an update never collides with its own row, including for composite primary keys. The existing async "exists" endpoints for unique fields call the same lookup, so the form's live check and the server's final check cannot disagree. An Entity with no unique index gets no lookup and no collaborator.

**Blocked by:** 03

**Status:** ready-for-agent

- [ ] Creating a `ValidationSample` whose unique field value already exists returns 422 with a field-level Violation on that field
- [ ] Updating a `ValidationSample` without changing its unique value succeeds (its own row is excluded)
- [ ] Updating it to a value held by a different row returns 422
- [ ] The uniqueness exclusion works for an Entity with a composite primary key
- [ ] The exists endpoint for the field and the validator give the same answer for the same value and key
- [ ] Unit tests construct the validator with fake lookups and check both outcomes with no Spring or database
- [ ] An Entity with no unique index has a validator with no lookup parameters
- [ ] The database unique constraint stays in place as a backstop
