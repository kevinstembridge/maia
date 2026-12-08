# 07: Request DTO `validateStructure()`

**What to build:** For an opted-in Entity, the generated request DTOs stop carrying Jakarta annotations and the endpoints stop using `@Valid`. Each DTO instead gets a generated `validateStructure()` that returns a **Validation result** reporting missing required fields and values that fail to parse (enum names, periods and similar), with the same Violation shape and codes (`ENUM`, `PERIOD`, and so on) as the Entity stage. The generated CRUD service calls it first. If it fails, the service throws `EntityValidationException` straight away and skips the Entity stage, since there is no Entity to validate. If it passes, the existing safe accessors can be used, the DTO is mapped to the Entity and the Entity validator runs. Clients see one error format whichever stage found the problem.

**Blocked by:** 03

**Status:** ready-for-agent

- [ ] A create request for `ValidationSample` that omits a required field returns 422 with a field-level Violation, not a server error
- [ ] An invalid enum name or period string returns 422 with an `ENUM` or `PERIOD` Violation on that field
- [ ] A request with both a structural problem and an Entity-rule problem reports only the structural ones (the Entity stage is skipped)
- [ ] The response shape is identical to Entity-stage failures
- [ ] The opted-in DTOs no longer have Jakarta annotations, and their endpoints no longer use `@Valid`
- [ ] Non-opted-in DTOs and endpoints are unchanged
- [ ] REST black-box tests cover the cases above
