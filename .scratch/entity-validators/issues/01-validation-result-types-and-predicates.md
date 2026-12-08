# 01: Validation result types and plain predicates

**What to build:** The shared building blocks every later ticket uses, in the common library with no Jakarta dependency. A **Validation result** that holds every **Violation**, where each Violation has a stable constraint-kind code, an optional field name (absent for object-level), the constraint parameters (such as the maximum length) and a default English message. An `EntityValidationException` that carries a result, and a helper that throws it from a failing result. Plain predicate functions for Email, Url, Period and Enum. Email is the pragmatic rule: one `@`, a non-empty local part, dot-separated domain labels with at least one dot, and a total length of at most 254. Url keeps today's behaviour. See `.scratch/entity-validators/spec.md` and ADR 0014.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] A result can report zero, one or many Violations, and can tell field-level from object-level ones
- [ ] A Violation carries its code, optional field, parameters and default message
- [ ] A failing result can be turned into `EntityValidationException`; a passing result cannot
- [ ] The Email predicate follows the pragmatic rule above, with unit tests for its edge cases
- [ ] The Url predicate gives the same answers as today's `UrlConstraintValidator` for the same inputs
- [ ] Period and Enum predicates are unit tested
- [ ] None of the new code depends on Jakarta Validation or Hibernate Validator
- [ ] Existing Jakarta constraints and validators are untouched, so nothing else changes behaviour
