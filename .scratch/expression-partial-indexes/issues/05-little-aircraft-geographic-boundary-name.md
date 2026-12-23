# 05: Little Aircraft declares the Geographic Boundary name index in its Spec

**What to build:** The `geographic_boundary_typed_name_key` index (unique within parent and type, on the lowercased name, cities and postal codes only) comes from the Spec, and the generated finder replaces the hand-written case-insensitive one. Behaviour for a User saving a Postal Address is unchanged. The changes are in the `mahana` repository (`apps/littleaircraft`), which consumes Maia as an included build. See `../spec.md`.

**Blocked by:** 04.

**Status:** ready-for-agent

- [ ] Index declared on Geographic Boundary under its current name, columns ordered parent, type, lowercased name
- [ ] Hand-written find-by-name replaced by the generated finder; the advisory lock stays hand-written
- [ ] Hand-written SQL and its "Written by hand" comment in the migration replaced by generated SQL; no new migration
- [ ] Reference data black-box test and address tests pass
- [ ] `./gradlew clean build -Dplaywright.headless=true` passes
