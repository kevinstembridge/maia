# 03: CRUD service integration and the 422 response

**What to build:** For an opted-in Entity, creating or updating it through its generated REST endpoints now runs the Entity validator automatically before anything is persisted. A failure returns HTTP **422** with a body that keeps the existing `fieldErrors` and `globalErrors` keys and adds a machine-readable list of Violations (code, field, parameters). Non-opted-in Entities keep returning 400 until the Jakarta path is removed. The unfinished `ProblemDetailFactory` is completed on top of the result type so there is one mapping. Hand-written code that wants to continue after a failure can still call the validator directly.

**Blocked by:** 02

**Status:** done

- [x] Creating an invalid `ValidationSample` through REST returns 422 with `fieldErrors` naming each broken field and its messages
- [x] Updating an invalid `ValidationSample` returns 422 the same way
- [x] Inherited-field violations on the subclass are reported
- [x] The response also contains the machine-readable Violations (code, field, parameters)
- [x] A valid create or update still succeeds and nothing invalid is persisted after a 422
- [x] Entities that have not opted in still return 400 with their current body
- [x] The generated Angular forms still show the errors for an opted-in Entity (they store the error body without checking the status)
- [x] `ProblemDetailFactory` is no longer a stub and is covered by tests
- [x] REST black-box tests (built on the showcase's existing black-box base) cover the above
