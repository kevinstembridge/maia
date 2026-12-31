# 02: Toggles dashboard follows the Styling contract

**What to build:** An application can restyle the toggles dashboard, including its dialogs if it has any, from its own stylesheet. With its stylesheet included, it looks as it does now, apart from status colours that change to match the other dashboards.

See `../spec.md` and ADR-0021. 

**Blocked by:** 01: Jobs dashboard follows the Styling contract, with shared status colours

**Status:** ready-for-agent

- [ ] Toggles components carry `maia-*` class names specific to the library, and have no component styles or inline styles
- [ ] Status is set as a class, its colour comes from the shared status variables, and no colour is left in TypeScript
- [ ] `maia-toggles` exports its own Default stylesheet, in the cascade layer `maia`
- [ ] Every application that uses the toggles dashboard includes the stylesheet
- [ ] Buttons have no `color` attribute, and one that signalled danger has a class
- [ ] The library's unit tests pass
- [ ] A browser test shows that an application's rule or status variable overrides a dashboard default
- [ ] The existing toggles dashboard browser tests pass in Showcase and Amy, with selectors updated where they used old names
- [ ] The docs list the library's classes and any status variables added
