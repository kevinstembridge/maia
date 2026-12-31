# 04: Elasticsearch dashboard follows the Styling contract

**What to build:** An application can restyle the elasticsearch dashboard, including its dialogs if it has any, from its own stylesheet. With its stylesheet included, it looks as it does now, apart from status colours that change to match the other dashboards.

See `../spec.md` and ADR-0021. 

**Blocked by:** 01: Jobs dashboard follows the Styling contract, with shared status colours

**Status:** ready-for-agent

- [ ] Elasticsearch components carry `maia-*` class names specific to the library, and have no component styles or inline styles
- [ ] Status is set as a class, its colour comes from the shared status variables, and no colour is left in TypeScript
- [ ] `maia-elasticsearch` exports its own Default stylesheet, in the cascade layer `maia`
- [ ] Every application that uses the elasticsearch dashboard includes the stylesheet
- [ ] Buttons have no `color` attribute, and one that signalled danger has a class
- [ ] The library's unit tests pass
- [ ] The screens are compared by eye before and after, because no browser test covers them, and the result is noted under Comments
- [ ] The docs list the library's classes and any status variables added
