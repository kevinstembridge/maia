# 03: The fix SQL adds and replaces check constraints

**What to build:** When the schema check finds a missing or outdated check constraint, its fix SQL contains the statements that put it right, ready to review and run.

See `../spec.md` ("Fix SQL").

**Blocked by:** 02 (The schema check reports missing, outdated and unexpected check constraints)

**Status:** ready-for-agent

- [ ] A missing constraint is added by a live statement
- [ ] An outdated constraint is dropped and added in one live statement, so that a failure leaves the old one in place
- [ ] Each of these has a comment above it saying that rows breaking the rule must be fixed first
- [ ] They come after the statements that add columns, so that a constraint on a new column can be added in the same run
- [ ] An unexpected constraint gets a warning and a commented-out drop
- [ ] A test makes a real database drift (one constraint dropped, one changed, one unexpected), runs the fix SQL, and finds no errors when it checks again. The unexpected constraint is still there
- [ ] The Maia build passes with `-Dplaywright.headless=true`
