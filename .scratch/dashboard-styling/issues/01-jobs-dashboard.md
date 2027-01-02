# 01: Jobs dashboard follows the Styling contract, with shared status colours

**What to build:** An application can restyle the jobs dashboard and job history from its own stylesheet, and change a status colour in one place. With its stylesheet included, the dashboard looks as it does now, except that each status has one colour throughout.

See `../spec.md` and ADR-0021. This ticket sets up the shared status variables that the other dashboards use.

**Blocked by:** `ui-styling-contract` 01: Detail views follow the Styling contract

**Status:** resolved

- [x] `maia-ui` defines the shared status variables, and an application can override them
- [x] Jobs components carry `maia-*` class names specific to the library, and have no component styles or inline styles
- [x] Status is set as a class, and no colour is left in TypeScript
- [x] "Running" and "idle" each have one colour across the library, and the choice is in the docs
- [x] `maia-jobs` exports its own Default stylesheet, in the cascade layer `maia`
- [x] Every application that uses the jobs dashboard includes the stylesheet
- [x] Buttons have no `color` attribute, and one that signalled danger has a class
- [x] The library's unit tests pass
- [x] The screens are compared by eye before and after, because no browser test covers them, and the result is noted under Comments
- [x] The docs list the classes and status variables, and say that a dashboard needs its stylesheet

## Comments

**2027-01-01: done**

- The stylesheet is `@maia/maia-jobs/styles/jobs`, not `styles/defaults`: Sass refuses two stylesheets with the same last name in one file. The other dashboards should be named after their library too.
- "Running" is the darker of the two blues, `#1976d2`. "Idle" is grey, because green means success in the history.
- A status class is on the card or tile, not only on the dot, so that an application can style the whole card.
- The chosen tile is styled by `aria-pressed`, which the tile for all jobs now has too.
- No button signalled danger, so there is no class for it.
- The docs are in a page of their own, `docs/dashboard-styling.md`. The guard test covers the library: add the next ones to its lists.
- Compared pixel by pixel in Showcase and Little Aircraft, 10 screens each at 1280 and 390 wide, with made-up data. Differences: the status dots as above, the indent of the name in the run dialog, by about a pixel, and long job names in the history, which now wrap on a phone instead of making the page scroll sideways.
