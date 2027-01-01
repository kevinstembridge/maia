# 07: Guard the contract and remove leftovers

**What to build:** The contract cannot erode unnoticed. A Maia developer who adds a utility class, an inline style or a component stylesheet to a renderer gets a failing test. Nothing from the old styling is left behind.

See `../spec.md` and ADR-0021. 

**Blocked by:** 02, 03, 04, 05, 06

**Status:** resolved

- [x] A test renders a Spec that covers every kind of generated UI component, and fails on any class without the `maia-` prefix, any inline style, component style, stylesheet reference, or `color` or `appearance` attribute
- [x] Exceptions, such as class names that Material or AG Grid need, are listed in the test with a reason
- [x] UI renderers that nothing uses are deleted, after checking that they are unused
- [x] No generated stylesheets remain in Showcase, Amy or Little Aircraft
- [x] No app has a global rule for a class that is no longer emitted
- [x] The docs page lists every class in the contract, checked against the generated output
- [x] Full builds of Maia and Mahana pass, with headless Playwright
