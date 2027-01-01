# 03: Generated dialogs follow the Styling contract

**What to build:** A generated dialog looks like the generated page form for the same Entity, and an application can style all dialogs with one rule. This covers create, edit, delete and foreign key check dialogs, and standalone forms shown as dialogs.

See `../spec.md` and ADR-0021. The old names are replaced outright, in Showcase, Amy and Little Aircraft together, so that every app works when the ticket is done.

**Blocked by:** 02: Form fields and form actions follow the Styling contract

**Status:** resolved

- [x] Every generated dialog carries `maia-dialog`, and those with a form carry the form classes too
- [x] Messages, loading states and actions in dialogs use contract classes, with no inline styles or Bootstrap names
- [x] Generated dialogs have no stylesheets, and their stylesheet renderers are gone
- [x] Dialog width is still set in TypeScript and is unchanged
- [x] Dialog buttons follow the same rule as forms: the main action is filled, Cancel is plain
- [x] The Default stylesheet covers dialogs
- [x] Renderer tests pin the class names for each kind of dialog
- [x] The existing Showcase dialog tests pass
- [x] The docs page lists the classes added here
- [x] Showcase, Amy and Little Aircraft are regenerated, and their tests pass
