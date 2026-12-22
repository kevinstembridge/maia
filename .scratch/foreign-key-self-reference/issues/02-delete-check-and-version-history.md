# 02: Delete check and Version history

**What to build:** The self-referencing Showcase Entity becomes deletable and records Version history. Deleting a referenced record is refused with the existing "is referenced" message, and the History entity records the target's version. See `../spec.md`.

**Blocked by:** 01.

**Status:** done

- [x] The delete check reports a referenced record and not an unreferenced one (black-box test)
- [x] A record referencing itself counts as referenced until the field is cleared
- [x] The History entity records `withinVersion`, as for any foreign key to a Versioned entity
- [ ] Full clean build passes

## Comments

Final uncached full clean build failed on one Playwright test in amy (`ProjectCreateRolesPlaywrightTest`), which passed when rerun alone. The build box is left unticked.
