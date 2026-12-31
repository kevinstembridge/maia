# 07: Guard the contract and remove leftovers

**What to build:** The contract cannot erode unnoticed. A Maia developer who adds a utility class, an inline style or a component stylesheet to a renderer gets a failing test. Nothing from the old styling is left behind.

See `../spec.md` and ADR-0021. 

**Blocked by:** 02, 03, 04, 05, 06

**Status:** ready-for-agent

- [ ] A test renders a Spec that covers every kind of generated UI component, and fails on any class without the `maia-` prefix, any inline style, component style, stylesheet reference, or `color` or `appearance` attribute
- [ ] Exceptions, such as class names that Material or AG Grid need, are listed in the test with a reason
- [ ] UI renderers that nothing uses are deleted, after checking that they are unused
- [ ] No generated stylesheets remain in Showcase, Amy or Little Aircraft
- [ ] No app has a global rule for a class that is no longer emitted
- [ ] The docs page lists every class in the contract, checked against the generated output
- [ ] Full builds of Maia and Mahana pass, with headless Playwright
