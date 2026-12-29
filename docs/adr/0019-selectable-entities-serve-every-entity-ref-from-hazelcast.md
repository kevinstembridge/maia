---
status: accepted
---

# Selectable Entities serve every Entity ref from Hazelcast

Some Entities, such as Country, have so few records that a user should pick one from a list of them all. Maia had no way to generate that: a typeahead only returns matches for a search term, and a foreign key without a typeahead became a text box for a UUID. An Entity will be able to declare itself a Selectable Entity with `selectable()`. Maia then keeps all of its Entity refs in a Hazelcast map, serves them from one endpoint, `GET /api/select-options/<entity>`, and renders every foreign key to it as a select, unless the field declares its own typeahead. Requests do not query the database once the map is filled.

The declaration is on the Entity, not on each foreign key as for typeaheads, because being small enough to list is a fact about the Entity. The URL leaves out the Entity's module, because applications restrict access by module, and a list is often needed by users who may not administer the Entity. Any authenticated user may read a list unless the declaration names an authority.

Population, after-commit refresh and start-up follow [ADR-0008](0008-hazelcast-backed-blotters-are-client-side-and-rebuilt-from-the-database.md), using the same `HazelcastClusterPopulator`.

## Considered Options

- **A Hazelcast option on `typeahead(...)`.** One concept for every picker, but its index version, search term field and search parameter mean nothing for a list that is loaded whole.
- **The fetch-all endpoint of a Hazelcast-backed Blotter.** Already generated, but it returns the Blotter's columns, including audit fields, from a URL meant for administrators, and a change to the grid would change what forms receive.
- **The same endpoint, reading the database on each request.** Simpler, with nothing to refresh, and cheap at this size. Rejected to keep these reads off the database.
- **Reloading the list whenever an application instance starts.** It would pick up changes made by migrations. Rejected in favour of behaving as Hazelcast-backed Blotters do.

## Consequences

- A change that does not go through the generated CRUD service, such as a migration or direct SQL, does not refresh the list. An instance that joins a running cluster keeps the list it finds there, so the list can stay stale after a rolling deployment. Someone must then run the generated rebuild job, which has no schedule.
- An Entity that outgrows its limit (1,000 records by default) fails with an error instead of returning a shortened list. It should then get a typeahead instead.
- A select whose choices depend on another field, such as the States of a chosen Country, is not covered here. See [ADR-0020](0020-split-selectable-entities-hold-one-list-per-referenced-record.md).
