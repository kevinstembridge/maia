# 10: Migrate showcase Entities

**What to build:** Opt the remaining eligible Entities in the showcase reference app onto the generated validators, so the showcase demonstrates the mechanism across every Entity shape it contains (inheritance, history, many-to-many join Entities, effective ranges, composite keys). This is a "migrate" step of the expand–contract sequence: the old path still exists, so the showcase stays green on its own.

**Blocked by:** 05, 06, 07

**Status:** needs-info

- [x] Every eligible showcase Entity has opted in; abstract and history Entities are left alone (`AllFieldTypes` deliberately stays opted out)
- [x] Many-to-many join Entities, Entities with effective ranges and Entities with composite keys validate correctly, including the own-key exclusion on update
- [x] The showcase's black-box and Playwright suites pass, with changes only where they asserted a 400 for validation failure
- [ ] The showcase UI still shows validation errors correctly in its generated forms
- [x] The full clean build passes
