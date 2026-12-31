# 04: Many-to-many controls follow the Styling contract

**What to build:** The controls for adding, dating and removing linked records in a generated form carry `maia-join-*` classes and are tidily laid out by default, so an application can arrange them like the rest of the form.

See `../spec.md` and ADR-0021. The old names are replaced outright, in Showcase, Amy and Little Aircraft together, so that every app works when the ticket is done.

**Blocked by:** 02: Form fields and form actions follow the Styling contract

**Status:** ready-for-agent

- [ ] The `join-*` class names become `maia-join-*`, for signal and reactive forms, with and without effective dates
- [ ] The controls have no inline styles and no utility classes
- [ ] The Default stylesheet lays out the entries, the form for adding one, and the remove button
- [ ] Renderer tests pin the class names
- [ ] Showcase page objects that find entries by the old names use the new ones, and the many-to-many tests pass
- [ ] The docs page lists the classes added here
- [ ] Showcase, Amy and Little Aircraft are regenerated, and their tests pass
