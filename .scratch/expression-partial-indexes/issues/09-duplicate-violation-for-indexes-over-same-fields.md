# 09: Plain and lowercased indexes over the same fields report the same Violation twice

**What to build:** A user whose value clashes gets one Violation, even when a plain and a lowercased unique Database Index both cover the same several fields. Today the Entity validator adds two identical object-level Violations.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] One object-level Violation when both indexes clash
- [ ] One Violation when only the lowercased index clashes
- [ ] The same holds for two partial indexes over the same fields, if both can apply to one row
- [ ] Check single-field indexes for the same duplication and fix it if present
- [ ] Behaviour tested against real Postgres in the showcase
