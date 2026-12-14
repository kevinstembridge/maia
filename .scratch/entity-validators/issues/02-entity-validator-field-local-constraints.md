# 02: Entity validator for field-local constraints

**What to build:** A developer opts an Entity into generated validation with a per-Entity flag in the Spec, and the generator produces an **Entity validator** for it: a plain Kotlin class, with no Spring annotation and no reflection, whose `validate(entity)` returns a **Validation result** listing every Violation. This ticket covers the field-local constraints only: NotBlank, NotEmpty, Length, Min, Max, Email and Url, plus NotNull on nullable Entity fields. NotNull is skipped on non-null fields, and enum and period parse checks are left to the DTO stage. The validator is generated in the domain layer. It also adds the showcase fixture family: `ValidationRef`, abstract `ValidationBase` (a couple of inherited constrained fields) and concrete `ValidationSample` (a nullable and a non-null field for each constraint kind). Only `ValidationSample` opts in. The exact DSL name of the flag is open; choose one consistent with existing flags such as `withHandCodedDao` and `withVersionHistory`.

**Blocked by:** 01

**Status:** done

- [x] An opted-in concrete Entity gets a generated validator; an Entity that has not opted in is unchanged
- [x] Opting in an abstract Entity or a history Entity fails at generation time with a clear message
- [x] The validator reports every broken field rule in one result, not just the first
- [x] A subclass validator also checks the fields it inherits
- [x] A non-null Entity field gets no null check; a nullable one does
- [x] Violations carry the stable code, field, parameters and a default message built from the field's display name
- [x] The validator has no Spring annotation and can be constructed in a plain unit test
- [x] Unit tests (no Spring, no database) cover every constraint kind in the fixture, for both valid and invalid values, and the inherited fields
- [x] The Angular client-side validators are unchanged
