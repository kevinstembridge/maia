Status: ready-for-agent

# Entity validators

See ADR 0014 (`docs/adr/0014-generate-entity-validators-instead-of-hibernate-validator.md`) for why. Terms (Entity validator, Validation result, Violation) are defined in `GLOSSARY.md`.

## Problem Statement

Maia checks the rules declared in a Spec by putting Jakarta annotations on generated request DTOs and letting Hibernate Validator run them at the endpoint. A developer building on Maia cannot rely on that for anything beyond a REST call:

- A batch Job that builds Entities directly gets no validation at all, because the rules live on the DTOs.
- Hibernate Validator creates each validator itself and wires its dependencies once, from the application context. A rule that needs the database (uniqueness, foreign key existence) cannot use a different repository when run from a batch Job than when run from REST.
- Violations arrive as an exception with property-path strings, which is awkward to turn into a response. The `ProblemDetailFactory` that was meant to do it is an unfinished stub.
- The rules exist in two forms, annotations on the server and separately rendered validators in Angular, and the server form cannot be reused or tested without a container.

## Solution

For each Entity that opts in, the generator produces an **Entity validator**: a plain Kotlin class, built from the constraints the Spec already declares. `validate(entity)` returns a **Validation result** listing every **Violation**, each either field-level or object-level.

- The generated CRUD service runs it automatically before create and update. A failure becomes an `EntityValidationException`, which a shared handler turns into a **422** ProblemDetail carrying field errors and object errors.
- Batch code can construct the validator with its own lookups, call `validate`, and carry on past a failure.
- A generated `validateStructure()` on the opted-in request DTO reports missing required fields and parse failures (enum, period) before any Entity exists, using the same result type.
- The change is staged. Opting in is a per-Entity flag in the Spec. The Jakarta path stays the default until the last Entity has moved, and then Jakarta Validation and Hibernate Validator are removed.

## User Stories

1. As an application developer, I want to opt an Entity into generated validation with one flag in its Spec, so that I can migrate one Entity at a time without breaking the others.
2. As an application developer, I want Entities that have not opted in to behave exactly as they do today, so that the migration is safe.
3. As an application developer, I want a validator generated for each opted-in concrete Entity, so that I never write validation code by hand.
4. As an application developer, I want opting in an abstract Entity or a history Entity to fail at generation time with a clear message, so that a Spec mistake is not silently ignored.
5. As an application developer, I want a subclass Entity's validator to cover both its own and its inherited fields, so that an inheritance hierarchy is validated completely.
6. As an application developer, I want the validator to be a plain class with no Spring annotation and no reflection, so that I can construct it anywhere and read its generated code.
7. As an application developer, I want `validate(entity)` to return every Violation found and not stop at the first, so that a form can show all errors at once.
8. As an application developer, I want a Validation result that is a value and not an exception, so that I decide what to do with failures.
9. As an application developer, I want a helper that throws `EntityValidationException` from a failing result, so that I can opt into exception flow when I want it.
10. As an application developer, I want the generated CRUD service to validate automatically before create, so that REST callers can never persist an invalid Entity.
11. As an application developer, I want the generated CRUD service to validate automatically before update, so that edits are held to the same rules as creates.
12. As a batch Job author, I want to construct the Entity validator with my own lookup implementations, so that validation in a Job can use different repositories (for example a caching one) from the ones REST uses.
13. As a batch Job author, I want to call `validate` and keep going when it fails, so that one bad row does not abort the whole run.
14. As a batch Job author, I want a lookup implementation that caches reference data, so that validating many rows does not issue a foreign key query per row.
15. As an application developer, I want the lookup interfaces generated in the domain layer, so that the validator and its unit tests have no dependency on persistence.
16. As an application developer, I want a default lookup implementation generated in the repo layer and registered as a Spring bean, so that online code works with no extra wiring.
17. As an application developer, I want an Entity with no unique index and no foreign key to get a validator with no collaborators, so that simple Entities stay simple.
18. As an application developer, I want a single-field unique index violation reported against that field, so that a form can highlight it.
19. As an application developer, I want a multi-field unique index violation reported as an object-level Violation, so that it is not wrongly pinned to one field.
20. As an application developer, I want the uniqueness check to ignore the Entity's own primary key, so that updating an Entity does not collide with its own row.
21. As an application developer, I want the uniqueness check to work for composite primary keys, so that Entities with composite keys validate correctly.
22. As an application developer, I want a missing foreign key target reported as a field-level Violation on the foreign key field, so that the user knows which selection to fix.
23. As an application developer, I want foreign key existence checked on every validation, so that the validator stays stateless and predictable.
24. As an application developer, I want the existing "exists" endpoints for unique fields to use the same generated lookup as the validator, so that the live form check and the server's final check cannot disagree.
25. As an application developer, I want the validator to check NotBlank, NotEmpty, Length, Min, Max, Email and Url on the Entity, so that every declared field rule is enforced.
26. As an application developer, I want NotNull checks skipped on non-null Entity fields, so that the validator checks only what the compiler cannot guarantee.
27. As an application developer, I want the NotNull check to run on nullable Entity fields that the Spec marks required, so that the rule is not lost.
28. As an application developer, I want enum and period parse failures reported while the request DTO is mapped, so that the entity validator never repeats a check the type system already settles.
29. As an application developer, I want `validateStructure()` on an opted-in request DTO to report missing required fields, so that the `!!` accessors are safe once it passes.
30. As an application developer, I want the service to skip the Entity stage when the structure check fails, so that no half-built Entity is validated.
31. As an API client, I want every validation failure to return one error format regardless of which stage found it, so that I only handle one shape.
32. As an API client, I want validation failures to return HTTP 422, so that "valid syntax, invalid content" is distinguishable from a malformed request.
33. As an API client, I want the response to keep `fieldErrors` and `globalErrors`, so that existing form handling keeps working.
34. As an API client, I want machine-readable violations (code, field, parameters) in the response alongside the messages, so that I can map errors without parsing text.
35. As a form user, I want to see a clear default message for each broken rule built from the field's display name, so that I understand what to fix.
36. As a form user, I want every error shown at once, so that I do not fix one and then discover another.
37. As a maintainer, I want the stable constraint-kind codes to be a contract that messages can change without breaking, so that I can improve wording or add translations later.
38. As a maintainer, I want the Email rule to be a documented pragmatic check, so that its behaviour is easy to test and explain.
39. As a maintainer, I want the Url check to behave as it does today, so that moving it causes no regressions.
40. As a maintainer, I want the Url, Email and related predicates to be plain functions in the common library with no Jakarta dependency, so that they can be reused by generated code and by hand-written code.
41. As a maintainer, I want the `ProblemDetailFactory` finished on top of the new result type, so that the stub is gone and error mapping has one implementation.
42. As a maintainer, I want the Angular client-side validators to keep deriving from the same constraint definitions, so that browser and server rules stay in step.
43. As a maintainer, I want Jakarta Validation and Hibernate Validator removed from the platform and generated code once the last Entity has opted in, so that there is one source of truth.
44. As a maintainer, I want a showcase fixture family that exercises every scenario, so that the generator and its tests have a stable reference that does not depend on unrelated Entities.
45. As a maintainer, I want the exceptions to the old behaviour (400 to 422, the Email rule) listed in migration notes, so that downstream users are not surprised.

## Implementation Decisions

- **Opt-in** is a per-Entity flag in the Spec DSL. Its exact name is open. Default is off, which keeps the Jakarta path. When every Entity has opted in, the default flips and the Jakarta path is deleted.
- **Eligibility.** Only concrete, non-history Entities get a validator. Opting in any other Entity is a generation-time error. A subclass validator covers all fields (own and inherited) and its own unique indexes.
- **Validator.** One generated plain Kotlin class per eligible Entity, in the domain layer, with `validate(entity): ValidationResult`. It has no Spring annotation; the service layer registers it as a bean. It is stateless and holds only its injected lookups.
- **Lookups.** Generated interfaces in the domain layer, produced only for what the Entity has: a unique-value lookup per unique index (single or multi-field) and a foreign-key-exists lookup per foreign key. The unique lookup takes the primary key to exclude and answers "does any other row hold this value or tuple?". An Entity with neither gets a validator with no collaborators. Default implementations are generated in the repo layer on top of existing repo queries and are Spring beans.
- **Validation result and Violation.** Shared types in the common library. A Violation carries a stable constraint-kind code, the field name (absent for object-level), the constraint parameters (such as the max length) and a default English message built from the field's display name. A result holds all Violations and distinguishes field-level from object-level. No i18n, no per-constraint message overrides in the Spec.
- **Object-level Violations** come only from multi-field unique indexes for now. The result model supports spec-declared cross-field rules later without change.
- **What the entity stage checks.** Constraints the Entity's Kotlin type cannot guarantee. NotNull is skipped on non-null fields. Enum and Period parse checks are not run on the Entity when its type already enforces them. Email and Url are checked on the Entity.
- **Request DTO stage.** An opted-in request DTO stops emitting Jakarta annotations and gains a generated `validateStructure()` that reports missing required fields and parse failures (enum, period, and similar) as Violations with the same shape and codes (`ENUM`, `PERIOD`, and so on). The endpoint stops using `@Valid` for opted-in DTOs.
- **Service flow.** The generated CRUD service calls `validateStructure()`, and if clean, maps to the Entity and calls the Entity validator. A failure from either stage throws `EntityValidationException` carrying the result.
- **Error response.** A shared handler maps `EntityValidationException` to HTTP **422** with the existing `fieldErrors` and `globalErrors` keys and an additional machine-readable violations list. Non-opted-in Entities keep returning 400 until the Jakarta path is removed. The generated Angular forms store the error body without checking the status, so they are unaffected; hand-written clients that test for 400 need updating. `ProblemDetailFactory` is completed on the new type.
- **Exists endpoints.** The existing async uniqueness endpoints and the validator share the one generated unique lookup. The service's exists function becomes a thin call into the repo-layer implementation.
- **Predicates.** Url, Email, Period and Enum checks become plain functions in the common library with no Jakarta dependency. Email is a pragmatic rule: one `@`, a non-empty local part, dot-separated domain labels with at least one dot, and a total length of at most 254. Url keeps its current behaviour.
- **Constraint definitions.** They stay as pure data. A new Entity-validator renderer branches on the constraint kind, as the Angular renderers already do. The Angular validators keep deriving from the same definitions.
- **Staging.** (1) Add the validator, result types and lookups alongside the old path, behind the flag. (2) Switch endpoints and services of opted-in Entities. (3) Move remaining Entities, flip the default, then remove the annotations, the `@Valid` usage, the custom `ConstraintValidator`s and the dependencies from the platform and common library.
- **Showcase fixture.** A small family in the showcase Spec: `ValidationRef` (foreign key target), abstract `ValidationBase` (inherited constrained fields), and concrete `ValidationSample` (a nullable and a non-null field for each constraint kind, a single-field unique index with an exists endpoint, a multi-field unique index, and a foreign key to `ValidationRef`). Only `ValidationSample` opts in.

## Testing Decisions

- **What makes a good test.** It asserts external behaviour: the Violations produced for a given input, and the HTTP status and body for a given request. It does not assert generated source text or which internal function ran.
- **Seam 1, primary: REST black-box.** Create and update `ValidationSample` through its generated endpoints against the real database and assert the 422 status and the `fieldErrors`, `globalErrors` and violations body. This covers `validateStructure()`, the Entity validator, the repo-backed lookups, the service wiring, the exception handler, unique and foreign key checks, inheritance, and an update that excludes its own key. It also covers the exists endpoints sharing the lookup. Prior art: the showcase app's black-box tests built on `AbstractBlackBoxTest`, and the scenario-driven filter parity tests.
- **Seam 2, secondary: validator with fake lookups.** Construct the generated validator directly with in-memory fake lookups and no Spring or database. It checks each constraint kind cheaply and is the only place that proves the batch-versus-online swap by passing two different lookup implementations to the same validator class.
- **Not tested.** No renderer string-assertion tests for the new renderers; the two seams cover them more reliably.
- **Predicates.** The common library's plain predicate functions (Email, Url, Period, Enum) get direct unit tests, since they are pure and have documented edge cases.

## Out of Scope

- Cross-field rules declared in the Spec (for example "effectiveTo after effectiveFrom"). The result model leaves room for them.
- i18n and per-constraint message overrides.
- Validating history Entities, abstract Entities, or hand-written code outside the generated CRUD flow.
- Changing the Angular client-side validators.
- Skipping unchanged foreign keys on update; optimisation is left to lookup implementations.
- Removing Jakarta from the Entities that have not yet opted in; that is the final stage.

## Further Notes

- Constraint-kind codes and their parameters are the contract; default messages are a convenience and may change.
- The exact DSL name for the opt-in flag is not decided.
- The decision and its reasoning are recorded in ADR 0014, which is `proposed` until implementation starts.
