# 03: Spec errors for unsupported cases

**What to build:** A Spec author gets a clear error when declaring a Self-reference where it isn't supported, and the KDoc says what Maia does not check. See `../spec.md`.

**Blocked by:** 01.

**Status:** ready-for-agent

- [ ] Spec error on an Entity in Entity inheritance (abstract, parent or subtype)
- [ ] Spec error on an Entity with a composite primary key
- [ ] Spec-building tests cover both errors and a valid Self-reference
- [ ] KDoc says cycles are not prevented, including a record referencing itself
