# 06: Foreign key existence check

**What to build:** Each foreign key field on an opted-in Entity is checked by the validator through a generated foreign-key-exists lookup ("does the referenced row exist?"), following the same pattern as the unique lookup: interface in the domain layer, repo-layer default implementation, injected through the validator's constructor. The check runs on every validation, create or update, because the validator is stateless and does not know whether the key changed. A missing target is a field-level Violation on the foreign key field. An Entity with no foreign key gets no such lookup.

**Blocked by:** 04

**Status:** ready-for-agent

- [ ] Creating a `ValidationSample` whose foreign key points at a missing `ValidationRef` returns 422 with a field-level Violation on that field
- [ ] A valid reference succeeds
- [ ] Updating an Entity re-checks the reference
- [ ] A nullable foreign key that is null is not looked up and is not an error
- [ ] Unit tests with fake lookups cover present and missing targets
- [ ] The database foreign key stays in place as a backstop
