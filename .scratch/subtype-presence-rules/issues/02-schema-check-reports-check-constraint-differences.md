# 02: The schema check reports missing, outdated and unexpected check constraints

**What to build:** Running the schema check tells an application developer when a generated check constraint is missing or no longer says what the Spec implies, for example after adding a subtype without a migration. It also warns about check constraints that are not in the Spec.

See `../spec.md` ("Schema check") and ADR 0018.

**Blocked by:** 01 (The database refuses rows that break a Subtype presence rule)

**Status:** ready-for-agent

- [ ] A database created from the generated DDL shows no differences
- [ ] A missing constraint is an error
- [ ] A constraint with the right name but a different definition is an error, including when only the list of types differs
- [ ] Definitions are compared as Postgres stores them, by creating the expected constraints on a temporary table. The check does not parse or normalise the text itself
- [ ] The check leaves nothing behind in the database
- [ ] A check constraint that is not in the Spec is a warning, on any table in the Spec, and does not fail the check
- [ ] `NOT NULL` is never reported as a check constraint
- [ ] A column that is missing from the database, along with its constraint, is reported without the check itself failing
- [ ] Failure to create the temporary table gives a message that says so, not one about failing to connect
- [ ] The console and JSON reports both include the new differences
- [ ] The existing test that the showcase's migrations match its Spec passes, which proves the migration from ticket 01 is complete
- [ ] The Maia build passes with `-Dplaywright.headless=true`
