# 09: Migrate library Entities

**What to build:** Move the Entities defined in the reusable framework libraries (props, toggles, jobs and any others) onto the generated validators by opting them in. Hand-written request DTOs in those libraries that use Jakarta annotations directly (for example the property override request DTO) move to the new mechanism too, so no library depends on Jakarta Validation any more. This is the "migrate" step of an expand–contract sequence: the old path still exists, so each library stays green on its own.

**Blocked by:** 05, 06, 07

**Status:** ready-for-agent

- [ ] Every eligible Entity in the framework libraries has opted in, and abstract and history Entities are left alone
- [ ] The libraries' REST endpoints return 422 with the new body on validation failure
- [ ] The libraries' UIs (for example the toggles and props dashboards) still show validation errors correctly
- [ ] Hand-written Jakarta-annotated DTOs in the libraries use the new mechanism
- [ ] The libraries' existing tests pass, with changes only where they asserted a 400 for validation failure
- [ ] The full clean build passes
