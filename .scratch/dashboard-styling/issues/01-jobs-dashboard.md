# 01: Jobs dashboard follows the Styling contract, with shared status colours

**What to build:** An application can restyle the jobs dashboard and job history from its own stylesheet, and change a status colour in one place. With its stylesheet included, the dashboard looks as it does now, except that each status has one colour throughout.

See `../spec.md` and ADR-0021. This ticket sets up the shared status variables that the other dashboards use.

**Blocked by:** `ui-styling-contract` 01: Detail views follow the Styling contract

**Status:** ready-for-agent

- [ ] `maia-ui` defines the shared status variables, and an application can override them
- [ ] Jobs components carry `maia-*` class names specific to the library, and have no component styles or inline styles
- [ ] Status is set as a class, and no colour is left in TypeScript
- [ ] "Running" and "idle" each have one colour across the library, and the choice is in the docs
- [ ] `maia-jobs` exports its own Default stylesheet, in the cascade layer `maia`
- [ ] Every application that uses the jobs dashboard includes the stylesheet
- [ ] Buttons have no `color` attribute, and one that signalled danger has a class
- [ ] The library's unit tests pass
- [ ] The screens are compared by eye before and after, because no browser test covers them, and the result is noted under Comments
- [ ] The docs list the classes and status variables, and say that a dashboard needs its stylesheet
