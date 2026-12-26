# 01: The database refuses rows that break a Subtype presence rule

**What to build:** A table created from Maia's generated DDL refuses a row that lacks a required field of its subtype, has a value for a field its subtype does not have, or has a type discriminator that is not a concrete type of the hierarchy. This holds for every Entity hierarchy and its history table, with nothing to declare in the Spec. The showcase's database gets the same protection through one new migration.

See `../spec.md` ("Which rule a column gets", "DDL", "Maia showcase") and ADR 0018.

**Blocked by:** None (can start immediately).

**Status:** ready-for-agent

- [ ] Tests declare a small Spec, run its generated DDL in the Postgres container, and assert which rows are refused and by which constraint
- [ ] A row without a required field of its subtype is refused, including a field inherited from an intermediate subtype
- [ ] A row with a value for a field its subtype does not have is refused
- [ ] A subtype's nullable field may be present or absent for that subtype
- [ ] A column shared by siblings follows each sibling's own declaration when one requires it and another does not
- [ ] An unknown type discriminator is refused, and so is that of an abstract Entity that declares one
- [ ] A history row that has a required foreign key but not its version is refused
- [ ] Each constraint covers one column and is named `<table>_<column>_chk`
- [ ] A name over 63 characters is shortened to one that is within the limit, the same on every run, and different for different columns
- [ ] A column that needs no rule gets no constraint, and the DDL of an Entity without subtypes is unchanged
- [ ] Constraints, and the types within them, are in a stable order
- [ ] No column's nullability changes
- [ ] The constraints are part of the expected schema extracted from the Spec, so that the schema check can use them later
- [ ] One new showcase migration adds the constraints to every showcase hierarchy and history table, matching the regenerated SQL. Earlier migrations are not edited
- [ ] The Maia build passes with `-Dplaywright.headless=true`
