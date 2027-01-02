# 03: Props dashboard follows the Styling contract

**What to build:** An application can restyle the props dashboard, including its dialogs if it has any, from its own stylesheet. With its stylesheet included, it looks as it does now, apart from status colours that change to match the other dashboards.

See `../spec.md` and ADR-0021. 

**Blocked by:** 01: Jobs dashboard follows the Styling contract, with shared status colours

**Status:** resolved

- [x] Props components carry `maia-*` class names specific to the library, and have no component styles or inline styles
- [x] Status is set as a class, its colour comes from the shared status variables, and no colour is left in TypeScript
- [x] `maia-props` exports its own Default stylesheet, in the cascade layer `maia`
- [x] Every application that uses the props dashboard includes the stylesheet
- [x] Buttons have no `color` attribute, and one that signalled danger has a class
- [x] The library's unit tests pass
- [x] The existing props dashboard browser tests pass in Showcase and Amy, with selectors updated where they used old names
- [x] The docs list the library's classes and any status variables added

## Comments

**2027-01-02: done**

- The stylesheet is `@maia/maia-props/styles/props`.
- New statuses `overridden`, `redundant` and `default`, and `overdue` is shared with the toggles dashboard. The tiles had fixed colours and the cards those of the Material theme. The cards and badges now have the colours of the tiles, so redundant is yellow throughout.
- The button that removes an override has `maia-danger-button`, like the one that disables a toggle.
- Material's rules for the size and colour of an icon are unlayered, so the lock is scaled with `zoom` and coloured with `--mat-icon-color`.
- Compared before and after in Showcase, Amy and Little Aircraft at 1280 and 390 wide, with made-up data. Only the status colours and the dot of the total differ.
- Left as it was: the table in the history dialog has no space between its columns, and the comment field of the dialog that removes an override is narrow.
