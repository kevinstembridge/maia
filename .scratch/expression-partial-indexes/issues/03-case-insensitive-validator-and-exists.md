# 03: Entity validator, exists endpoint and UI async validator ignore case

**What to build:** A user entering a value that clashes ignoring case gets a friendly Violation, from the form through to the API, rather than a database error. See `../spec.md` and ADR-0017.

**Blocked by:** 02.

**Status:** resolved

- [x] Entity validator reports a Violation for a clash differing only in case
- [x] Editing a row does not clash with itself
- [x] A null indexed field never clashes
- [x] Exists endpoint, where declared, ignores case
- [x] UI async validator agrees with the exists endpoint
- [x] Showcase Entity has a validator and exists endpoint, with behaviour tested against real Postgres and the API
