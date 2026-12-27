---
status: proposed
---

# Generate entity validators instead of using Hibernate Validator

Maia validates with Jakarta annotations on generated request DTOs, checked by Hibernate Validator at the endpoint. We are replacing this with a generated Entity validator per opted-in Entity, built from the constraints the Spec already declares. Hibernate Validator creates validators itself, so a validator's collaborators are fixed once from the application context. A batch Job therefore cannot give a validator a different repository from the one REST uses. The annotations also tie the rules to DTO constructors, so batch code that builds Entities directly gets no validation.

The Entity validator is a plain class that takes its lookups (unique-value, foreign-key-exists and Shared reference) through its constructor. It returns a Validation result holding field-level and object-level Violations. The generated CRUD service runs it automatically before create and update, and batch code can call it directly.

## Considered Options

- **Keep Hibernate Validator and supply a custom `ConstraintValidatorFactory`.** This could inject different collaborators, but the choice would still be made once per factory, not per caller. The rules would also stay tied to annotations on DTOs.
- **Pass a context to every `validate` call.** This allows one shared instance, but it makes every call site carry the lookups. Constructor injection keeps `validate(entity)` simple and lets a test use fake lookups without a container.

## Consequences

- Validation moves from the request DTO to the Entity. Rules that the compiler already guarantees (null on non-null fields) are not rechecked, and enum and period parse failures are reported by a generated `validateStructure()` on the request DTO, which returns the same result type.
- Validation failures return HTTP **422**, not the 400 that Spring produces today. The body keeps the `fieldErrors` and `globalErrors` keys and adds machine-readable Violations. Clients that test for 400 on validation failure need updating.
- Email is checked with a deliberately pragmatic rule, not Hibernate's grammar. Url keeps its current behaviour.
- The change is staged. Opting an Entity in is a per-Entity flag in the Spec, and the Jakarta path remains the default until the last Entity has moved. Then Jakarta Validation and Hibernate Validator are removed from the platform and the generated code.
