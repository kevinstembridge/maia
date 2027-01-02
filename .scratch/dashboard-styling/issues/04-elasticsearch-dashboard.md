# 04: Elasticsearch dashboard follows the Styling contract

**What to build:** An application can restyle the elasticsearch dashboard, including its dialogs if it has any, from its own stylesheet. With its stylesheet included, it looks as it does now, apart from status colours that change to match the other dashboards.

See `../spec.md` and ADR-0021. 

**Blocked by:** 01: Jobs dashboard follows the Styling contract, with shared status colours

**Status:** resolved

- [x] Elasticsearch components carry `maia-*` class names specific to the library, and have no component styles or inline styles
- [x] Status is set as a class, its colour comes from the shared status variables, and no colour is left in TypeScript
- [x] `maia-elasticsearch` exports its own Default stylesheet, in the cascade layer `maia`
- [x] Every application that uses the elasticsearch dashboard includes the stylesheet
- [x] Buttons have no `color` attribute, and one that signalled danger has a class
- [x] The library's unit tests pass
- [x] The screens are compared by eye before and after, because no browser test covers them, and the result is noted under Comments
- [x] The docs list the library's classes and any status variables added

## Comments

**2027-01-02: done**

- The stylesheet is `@maia/maia-elasticsearch/styles/elasticsearch`.
- New statuses `green`, `yellow` and `red`, which are Elasticsearch's own names for the health of an index, and `not-created`. Their colours are as before, and have the shades of the other dashboards.
- An index without a known health has the status class `unknown`, which has no colour. Like an index that is not created, its card has no dot.
- No button signalled danger.
- The library's unit tests did not compile, because their test data no longer matched the generated type. The data is corrected.
- Compared pixel by pixel in Showcase and Little Aircraft, 7 screens each at 1280 and 390 wide, with made-up data. Little Aircraft is identical. In Showcase the name of the index in the two dialogs moves slightly, because its indent is now a style and not spaces.
- The message that the indices could not be loaded was not compared. The service turns a failed request into an empty list, so the page never shows it.
