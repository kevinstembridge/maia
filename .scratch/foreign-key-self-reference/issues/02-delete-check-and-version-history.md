# 02: Delete check and Version history

**What to build:** The self-referencing Showcase Entity becomes deletable and records Version history. Deleting a referenced record is refused with the existing "is referenced" message, and the History entity records the target's version. See `../spec.md`.

**Blocked by:** 01.

**Status:** ready-for-agent

- [ ] The delete check reports a referenced record and not an unreferenced one (black-box test)
- [ ] A record referencing itself counts as referenced until the field is cleared
- [ ] The History entity records `withinVersion`, as for any foreign key to a Versioned entity
- [ ] Full clean build passes
