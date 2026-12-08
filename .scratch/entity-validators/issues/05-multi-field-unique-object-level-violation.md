# 05: Multi-field unique index as an object-level Violation

**What to build:** A multi-field unique index on an opted-in Entity is checked by the validator through the same lookup mechanism as single-field ones, but a clash is reported as an **object-level** Violation about the combination of fields, not pinned to one field. In the REST response it appears under `globalErrors`, and in the machine-readable list with no field. The `ValidationSample` fixture already declares a multi-field unique index for this.

**Blocked by:** 04

**Status:** ready-for-agent

- [ ] Creating a `ValidationSample` whose tuple of values already exists returns 422 with the clash in `globalErrors` and no field error for it
- [ ] The machine-readable Violation has no field and carries the field names as parameters
- [ ] Updating without changing the tuple succeeds (own row excluded)
- [ ] Updating to a tuple held by another row returns 422
- [ ] A single-field unique clash is still reported as field-level
- [ ] Unit tests with fake lookups cover the multi-field case
