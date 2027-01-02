# 02: Toggles dashboard follows the Styling contract

**What to build:** An application can restyle the toggles dashboard, including its dialogs if it has any, from its own stylesheet. With its stylesheet included, it looks as it does now, apart from status colours that change to match the other dashboards.

See `../spec.md` and ADR-0021. 

**Blocked by:** 01: Jobs dashboard follows the Styling contract, with shared status colours

**Status:** resolved

- [x] Toggles components carry `maia-*` class names specific to the library, and have no component styles or inline styles
- [x] Status is set as a class, its colour comes from the shared status variables, and no colour is left in TypeScript
- [x] `maia-toggles` exports its own Default stylesheet, in the cascade layer `maia`
- [x] Every application that uses the toggles dashboard includes the stylesheet
- [x] Buttons have no `color` attribute, and one that signalled danger has a class
- [x] The library's unit tests pass
- [x] A browser test shows that an application's rule or status variable overrides a dashboard default
- [x] The existing toggles dashboard browser tests pass in Showcase and Amy, with selectors updated where they used old names
- [x] The docs list the library's classes and any status variables added

## Comments

**2027-01-02: done**

- The stylesheet is `@maia/maia-toggles/styles/toggles`.
- New statuses `enabled`, `disabled` and `overdue`, each with one colour on the tile, the card and the badge. Enabled was green on the tile but blue on the card. All three have the shades of the jobs dashboard. A badge is a light tint of its status colour.
- The button that disables a toggle has `maia-danger-button`. Its `color="warn"` had no effect, so the Default stylesheet has no rule for it. The props dashboard has a button like it.
- Material's rules for the size of an icon are unlayered, so the large icon of the empty state is enlarged with `zoom`.
- The stylesheet is global, where the styles used to load with the page. That put the Showcase's initial bundle 1.8 kB over its limit of 2 MB, which is now 2.1 MB.
- `DashboardStylingPlaywrightTest` in the Showcase shows that an application's rule and status variable override the defaults.
- Compared before and after in Showcase, Amy and Little Aircraft at 1280 and 390 wide, with made-up data. Only the status colours and the dot of the total differ. Little Aircraft's copy of the library was also out of date, so it gains the message for an application without toggles.
