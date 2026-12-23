# 07: Reactive form templates fail the Angular type check

**What to build:** Generated reactive forms compile. Today their templates fail `ngc` with TS4111 on `formGroup.errors.message` (property access on an index signature). No showcase Entity uses reactive forms, so the build never notices. Seen by switching one over temporarily.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] A showcase Entity permanently uses a reactive form, so the type check covers it
- [ ] `npx ngc -p tsconfig.app.json --noEmit` passes on the showcase UI
- [ ] Every renderer emitting `errors.message` in a template is fixed, not just the one that showed the error
