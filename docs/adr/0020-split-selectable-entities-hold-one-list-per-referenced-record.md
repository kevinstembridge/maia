---
status: accepted
---

# Split Selectable Entities hold one list per referenced record

The choices for some foreign keys depend on another field: a user picks a State from those of the chosen Country. [ADR-0019](0019-selectable-entities-serve-every-entity-ref-from-hazelcast.md) left this out. An Entity will be able to declare `selectable(by = "country")`, naming one of its own required foreign keys. Maia then keeps one Hazelcast entry per referenced record, holding the list of Entity refs that share it, and serves one list per request: `GET /api/select-options/state-or-province?country=<id>`. Everything else follows ADR-0019, including the authority, start-up and the rebuild job.

A generated form needs to know which of its fields supplies the Country. It takes this from the Shared reference rule, `sameReference("stateOrProvince", "country")`, so the select offers only what the Entity validator will accept. Generation fails if an editable foreign key to a split Selectable Entity has neither that rule nor its own typeahead, because the field would otherwise become a text box for a UUID.

## Considered Options

- **One entry per record, with a Hazelcast index on the foreign key.** The populator's refresh by record id would work unchanged, but each read would be a query across the map's partitions instead of one key lookup.
- **Naming the source field on the foreign key**, such as `selectFrom("country")`. It would allow two foreign keys to Country on one Entity, but it repeats the Shared reference rule and could disagree with it.
- **Using whichever field of the form refers to Country.** Ambiguous when there are two, and it could offer choices that the Entity validator does not check.
- **Splitting by any field.** An enum or a string cannot be paired by a Shared reference rule. A nullable foreign key would leave records in no list, where nobody could pick them.

## Consequences

- A change re-reads whole lists: that of the record referred to before the change and that of the one referred to after it.
- The maximum number of records applies to each list. A list over it fails when read, and the others are still served. Nothing limits the total held in memory.
- A referenced record that does not exist gives an empty list, not a 404, because the map cannot tell it from one that has no records.
- An Entity is either split or offered whole, never both.
- A Shared reference rule needs the shared foreign key to have the same name on both Entities, so a form with a billing and a shipping Country cannot use the select until that is relaxed.
- As in ADR-0019, a list stays stale after a migration or direct SQL until someone runs the rebuild job. Checks made when saving therefore read the database, not the lists.
