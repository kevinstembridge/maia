# 08: Multi-field reactive async validator is never attached to the form

**What to build:** A user of a reactive form sees a clash on a multi-field unique Database Index before saving. From reading the generator only: the component injects the async validator but never attaches it to the form group. It also has no own-value skip, so attaching it as it is would flag a row against itself on edit.

**Blocked by:** 07 (a reactive form must compile first).

**Status:** ready-for-agent

- [ ] Confirmed that the validator is not attached (close as `wontfix` with the evidence if it is, or if reactive forms are about to be removed: they are marked for deletion)
- [ ] A clash shows an object-level message in the form
- [ ] Editing a row without changing its indexed values, or changing only the case of a lowercased field, shows no clash
- [ ] A value outside a partial index's condition shows no clash
- [ ] Type check passes on the showcase UI

Signal forms have no multi-field async validator at all. That is a missing feature, not part of this ticket.
