# 01: Create and read a Self-reference

**What to build:** A Spec author declares `foreignKeySelfReference("within")` on a new, non-deletable Showcase Entity without Version history, with an Entity validator. The generated application stores and returns records with and without a target over HTTP. See `../spec.md`.

First check how the generator and model code cope with an Entity that references itself (loops, clashing names). This has not been verified.

**Blocked by:** None (can start immediately).

**Status:** done

- [x] `foreignKeySelfReference()` takes the same options as `foreignKey()`, except typeahead, and is always nullable
- [x] The table has the column and foreign key constraint, named as for any other foreign key
- [x] Black-box test against real Postgres: create and read a root, and a child with its `within`
- [x] The Entity validator reports a Violation for an unknown target
- [x] Showcase schema check passes
- [ ] Full clean build passes

## Comments

Final uncached full clean build failed on one Playwright test in amy (`ProjectCreateRolesPlaywrightTest`), which passed when rerun alone. The build box is left unticked.
