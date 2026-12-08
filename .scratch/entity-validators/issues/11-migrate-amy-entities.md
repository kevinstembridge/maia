# 11: Migrate the Amy app Entities

**What to build:** Opt the eligible Entities of the Amy application onto the generated validators, and update any Amy-specific hand-written code that relied on the Jakarta path or on a 400 for validation failure. This is a "migrate" step of the expand–contract sequence: the old path still exists, so Amy stays green on its own.

**Blocked by:** 05, 06, 07

**Status:** ready-for-agent

- [ ] Every eligible Amy Entity has opted in; abstract and history Entities are left alone
- [ ] Amy's endpoints return 422 with the new body on validation failure
- [ ] Amy's UI still shows validation errors correctly
- [ ] Any hand-written Amy code that used Jakarta annotations or tested for a 400 is updated
- [ ] Amy's existing tests pass, with changes only where they asserted a 400 for validation failure
- [ ] The full clean build passes
