# Maia Framework

Maia is a framework for building full-stack web applications or microservices 
based on a Kotlin, Angular, Spring Boot and PostgreSQL tech stack.

## Why?

Spring Boot is a fantastic framework. It saves us so much time by doing so 
much of the generic stuff that is not specific to the business functionality
of our applications. But even so, we still have a lot of generic work
to do.

Maia adds on top of what Spring Boot provides. It aims to get you closer to
the point where you don't have to write generic code and can focus more of
your effort on the business logic of your application.

## How?

At the heart of Maia is a code generator. That's already going to put a lot of 
people off because code generators are unloved. Even the Spring 
Boot documentation proudly states that their framework contains "Absolutely 
no code generation". But this framework embraces it. To understand
why we think the good outweighs the bad, see 
[Generate source code instead of using runtime proxies](adr/0002-generate-code-instead-of-runtime-proxies.md).

See the [Getting Started](getting_started.md) section to begin creating your first application.

See [Styling the UI](ui-styling.md) for how an application styles the generated components.



## Entity validators in a batch Job

A generated Entity validator (for example `ValidationSampleValidator`) is a plain class. It takes its lookups through
its constructor: one interface per unique index, per foreign key and per Shared reference rule, all in the domain
layer. REST uses the repo-backed defaults (`ValidationSampleUniqueLookups`, `ValidationSampleForeignKeyLookups`). A
Job builds the same validator with its own lookups, for example wrapping the repo-backed ones in a cache that lives
for one run:

```kotlin
val caching = CachingValidationSampleForeignKeyLookups(foreignKeyLookups, foreignKeyLookups)
val validator = ValidationSampleValidator(
    groupCodeAndItemCodeLookup = uniqueLookups, uniqueCodeLookup = uniqueLookups,
    refExistsLookup = caching, optionalRefExistsLookup = caching
)
rows.map { validator.validate(it) }   // a ValidationResult per row; validate() never throws
```

Cache only for the length of one run, and do not cache unique lookups (earlier rows of the run can change the answer).
`validate()` returns a `ValidationResult`, so the Job records each row's Violations and carries on; call
`throwIfInvalid()` only if a failure should stop the run. The worked, tested example is `ValidationSampleBatchValidation`
in `maia-showcase/service`.



## Updating a whole Entity from code

An Entity that opts in to the Entity validator gets `update(entity)` on its generated CRUD service, mirroring
`create(entity)`, for code that builds an Entity directly. It loads the stored row (a missing row throws the same
`record_not_found` problem as the DTO update), overlays the fields the Spec marks as editable by user or modifiable by
system (including `effectiveFrom`/`effectiveTo`, `lastModifiedBy` and `lastModifiedTimestamp`, as the caller supplies
them) and keeps every other stored value, such as the primary key and create-only fields. It validates the merged
Entity (a breach throws `EntityValidationException`, nothing is written), then persists through `setFields`, so CRUD
listeners are notified. For a Versioned entity the passed Entity's `version` is the optimistic locking version: a
stale one throws `OptimisticLockingException`. Entities that have not opted in, or have no modifiable fields, get no
`update(entity)`; `setFields(updater)` is unchanged and still does not validate.



## Selectable Entities

An Entity with few records, such as a Country, can be offered as a list to pick from instead of a typeahead. Declare it
with `selectable()`:

```kotlin
refDtoFieldNames("name", shortcodeFieldName = "code")
selectable(authority = writeAuthority, maxRows = 200)   // both arguments are optional
crud {}
```

Maia then keeps the Entity ref of every record in a Hazelcast map and refreshes it after each committed change made
through the generated CRUD services. See [ADR 0019](adr/0019-selectable-entities-serve-every-entity-ref-from-hazelcast.md)
for the reasoning.

- **Prerequisites.** The Entity must not be abstract, and needs `refDtoFieldNames(...)`, a `crud {}` block without
  `withCrudListener(false)`, and a single UUID primary key named `id`. The list includes the records of its subtypes, so
  each subtype that is not abstract needs a CrudListener too, and may be deletable only if the Entity itself is.
  Generation fails, naming the Entity, if any of these is missing.
- **Endpoint.** `GET /api/select-options/<entity-in-kebab-case>` returns the `id`, `displayName` and, if declared,
  `shortcode` of every record, ordered by display name. The URL leaves out the Entity's module.
- **`authority`.** The authority a user needs to read the list. Without it, any signed-in user may.
- **`maxRows`.** The most records the list may hold, 1,000 by default. A longer list is never shortened: the request
  fails with a **422** whose message names the Entity and the limit. The default population mode is eager, which fills
  the list when the application starts, so there **an Entity already over its limit stops the application from starting**.
  In lazy mode (`maia.hazelcast.blotter.population-mode.default=LAZY`, shared with Blotters) the first request fails
  instead. Raise `maxRows`, or use a typeahead.
- **Forms.** Every foreign key to the Entity becomes a select in the generated forms, unless the field declares its own
  typeahead. If a record's current choice is missing from the list, the field says so, and submitting keeps that choice
  unless the user picks another.
- **Rebuild job.** Changes that bypass the CRUD services, such as a migration, direct SQL or a DAO call, do not refresh
  the list, and a restart does not either while another node keeps the list in memory. **Run the generated job
  `rebuild<Entity>SelectOptions` after such a change**, for example after deploying a migration that touches the table.
  It has no schedule, so it only runs when someone starts it.

### Splitting the list

When a user should pick from only some of the records, such as the States of a chosen Country, name the foreign key that
decides which:

```kotlin
foreignKey("country", countryEntityDef) { fieldDisplayName("Country") }
selectable(by = "country")
```

Maia then keeps one list for each Country instead of one of all the records. An Entity is either split or offered whole,
never both. Everything above still applies, except as follows. See
[ADR 0020](adr/0020-split-selectable-entities-hold-one-list-per-referenced-record.md) for the reasoning.

- **`by`.** One of the Entity's own foreign keys. Generation fails, naming the Entity and the field, if the field does
  not exist, is not a foreign key, is nullable, or refers to an Entity whose primary key is not a UUID.
- **Endpoint.** `GET /api/select-options/<entity-in-kebab-case>?<by>=<id>`, such as
  `/api/select-options/state-or-province?country=<id>`, returns the records that refer to that one. A missing or malformed
  id gives a **400**. An id that refers to nothing gives an empty list, as does a Country without States.
- **Handwritten code.** `<Entity>SelectOptionsService.fetchBy<By>(id)` returns the same list on the server, without
  checking the authority. The Angular `<Entity>SelectOptionsApiService.fetchBy<By>(id)` fetches it, and leaves a failure
  to the caller.
- **`maxRows`.** Applies to each list, when that list is read. A list over it fails with the **422**, which names the
  Entity, the id and the limit. The other lists are still served, and the application still starts. Nothing limits the
  number of records in all the lists together.
- **Refresh.** A committed change made through the CRUD services reads the whole list of the Country concerned again. If
  the State's Country itself was edited, the State leaves the old Country's list and joins the new one's.
- **Forms.** On a generated create or edit form, a foreign key to the Entity becomes a **dependent select**, which
  follows the field named by `by`, its source. It is disabled while there is no source, and otherwise offers only that
  record's list. A user who changes the source clears the choice. Loading a record into an edit form does not, and where
  the source is read-only there, the list is that of the record's current one.
- **Handwritten forms.** The select component takes the id of the source as its `sourceId` input. To load a record, set the
  source and the choice together. If the source is set in a later render, that counts as a change and clears the choice.

The form finds the source through the Shared reference rule that names the foreign key together with the `by` field, so
the select offers only what the Entity validator accepts:

```kotlin
foreignKey("country", countryEntityDef) { fieldDisplayName("Country") }
foreignKey("stateOrProvince", stateOrProvinceEntityDef) { fieldDisplayName("State or Province") }
sameReference("stateOrProvince", "country")
```

Other Shared reference rules on the field make no difference, and a typeahead declared on it takes precedence. For an
Entity with a generated create or edit page, generation fails, naming the Entity and the field, if a user can set the
foreign key on that page and:

- it has neither that rule nor a typeahead, or
- the source is not on the create form, because it is `notCreatableByUser()`, or
- the edit form does not have the source's current value, because the source is `editableByUser()` and is shown as a text
  box for the id. Make the Entity it refers to `selectable()`, or declare a typeahead on it.

A foreign key that is itself `notCreatableByUser()` needs no rule for the create form, nor one for the edit form unless it
is `editableByUser()`.



## Migrating to Entity validators

Opting an Entity in with `withEntityValidator = WithEntityValidator.TRUE` changes behaviour for that Entity's clients.
Entities that have not opted in are unchanged. See ADR 0014 for the reasoning.

- **Status code.** A failed validation on create or update now returns **422**, not 400. Update any client or test that
  checks for 400.
- **Body.** The response keeps `fieldErrors` and `globalErrors`, and adds `violations`: a list of objects with `code`
  (for example `LENGTH`, `UNIQUE`, `FOREIGN_KEY`), `field` (null for an object-level rule such as a multi-field unique
  index), `parameters` and `message`.
- **Email.** `withEmailConstraint()` is checked by a pragmatic rule, not Hibernate's grammar: exactly one `@`, a
  non-empty local part with no whitespace, a domain of at least two dot-separated labels made of letters, digits and
  hyphens, and at most 254 characters. Some addresses Hibernate accepted (quoted local parts containing spaces, IP-literal domains,
  single-label domains) are now rejected.
- **Url.** `withUrlConstraint()` gives the same answers as before: a value is valid when `java.net.URL(value)` accepts
  it, and null or blank is valid. It is not checked with the stricter `java.net.URI`, so a value with a space or
  braces still passes.
- **Updating a missing row.** For an opted-in Entity, an update (including an inline update) of a row that does not
  exist returns **404** with a `record_not_found` problem, because the merged Entity has to be validated before
  anything is written. Without the opt-in, such an update is still a silent no-op.
- **Stale version.** For an opted-in Versioned entity, every update (full, single-field and inline, including
  composite primary keys) compares the request's `version` with the stored row's right after the 404 check and before
  Entity validation. A **Stale version** returns **409** with a problem body carrying the table, the primary key and
  `staleVersion`; nothing is written, and the 409 wins over any 422 about values the client did not see. Structural
  errors are still reported first as 422. The 409 also covers the database lock for Versioned entities that have not
  opted in; for those, an update to a missing row is also reported as 409, because the database's lock throws when
  no row matches. Clients that retried on a generic server error for a stale
  version should reload the record instead.
- **Field constraints.** `notEmptyConstraint()` is refused at generation time on a non-string field, the same as
  `notBlankConstraint()`; the error names the Entity and field.
- **Conditional presence rules.** An opted-in Entity can declare that a nullable field's presence depends on the value
  of an enum field: `requiredUnless(field, whenField, vararg values)` makes the field required unless the enum field
  has one of the values, and `forbiddenWhen(field, whenField, vararg values)` makes it forbidden when it has one. Both
  may be declared on one field. A broken rule is a field-level Violation on the dependent field with the code
  `REQUIRED_UNLESS` or `FORBIDDEN_WHEN` (not `REQUIRED`, which still means a request left out a required field) and
  the parameters `whenField` and `values`. A null enum field counts as not having one of the values, so
  `requiredUnless` then requires the field and `forbiddenWhen` does not apply. A declaration that cannot work (the
  other field is not an enum, a value the enum lacks, no values, a field that is not nullable, a field that depends on
  itself, or an Entity that has not opted in) is refused at generation time. The worked example is `optionalNote` on
  `ValidationSample`. The generated signal forms enforce the rules too: a breach is an error on the dependent field
  that blocks submit and clears when the other field changes. The server stays the authority. A rule is skipped on a
  form whose model lacks the dependent field, or has the other field in neither the model nor the fetched DTO.
  Whitespace-only text counts as absent in the form, which is stricter than the server. The deprecated reactive forms
  do not enforce the rules. A subtype does not inherit a rule declared on its parent Entity: neither its validator nor
  its forms apply the rule, so each subtype must declare it.
- **Shared reference rules.** An opted-in Entity can declare `sameReference(field, sharedField)`: the record that the
  foreign key `field` refers to must refer to the same record through `sharedField` as the Entity does, such as a
  City's Region being in the City's own Country. `sharedField` is a foreign key with the same name on both Entities,
  and inherited foreign keys count. A broken rule is a field-level Violation on `field` with the code `SAME_REFERENCE`
  and the parameter `sharedField`. Its message, such as "Region must have the same Country", is made from the display
  names and cannot be overridden. The rule runs on create and on every update, against the merged Entity. It does not
  apply when `field` or `sharedField` is null, or when the referenced record has no `sharedField`. A referenced record
  that does not exist, or is the wrong subtype, is reported only as `FOREIGN_KEY`. The validator takes one more lookup
  per rule, `<Entity><SharedField>Of<Field>Lookup`, which returns the `sharedField` of the record that `field` refers
  to, or null if there is none; the Entity's generated `ForeignKeyLookups` is the repo-backed default. A declaration
  that cannot work (a field that does not exist or is not a foreign key, one field named twice, a referenced Entity
  with no foreign key named `sharedField`, shared foreign keys that refer to different Entities, or an Entity that has
  not opted in) is refused at generation time. The worked example is `region` on `SubtypeLinkCity`. If the
  referenced Entity is `selectable(by = sharedField)`, as Region is, the generated forms show `field` as a dependent
  select, which offers only the matching choices (see [Splitting the list](#splitting-the-list)). Otherwise the forms do
  nothing about the rule. Either way the validator remains the check, and its refusal shows on the field. A subtype's
  validator does not apply a rule declared on its parent Entity, so each subtype must declare it, as
  `SubtypeLinkLandmark` does for the foreign keys it inherits.
