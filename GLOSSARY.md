# Maia

A framework for building full-stack web applications on Kotlin, Spring Boot, Angular and PostgreSQL, centred on a code generator that produces every layer of an application from a single declarative model.

## Language

### Code generation

**Spec**:
A Kotlin class extending `AbstractSpec` that declares an application's model. The only hand-written input to the Generator.
_Avoid_: Schema, model file

**Generator**:
The tool that reads Specs and emits source code for every Layer.
_Avoid_: Scaffolder, compiler

**Layer**:
One stage of the generated application, in the order spec → domain → dao → repo → service → web → app, plus the Angular UI. Each Layer is its own Gradle module and the Generator emits code into it.
_Avoid_: Tier, module

**Generated code**:
Source emitted by the Generator into a Layer's `src/generated/` directory. Never hand-edited; deleted by `clean` and recreated by `maiaGeneration`.
_Avoid_: Boilerplate

**Custom code**:
Hand-written source that lives beside Generated code in a Layer.
_Avoid_: Manual code

**Showcase**:
The reference application in `maia-showcase` that exercises every Generator feature and is the target of the Playwright integration tests.
_Avoid_: Demo, example app

**Domain docs**:
A static HTML site describing the domain model declared by one or more Specs: Entities, database tables, enums and value types. Derived from the Specs alone, never committed.
_Avoid_: API docs, Javadoc

**Styling contract**:
The set of class names, all starting with `maia-`, that Generated code and the Maia UI libraries promise to applications as the means of styling them. They say what an element is, never how it looks. Renaming one is a breaking change.
_Avoid_: CSS hooks, theme

**Default stylesheet**:
An optional stylesheet, supplied by a Maia UI library, that gives the classes of the Styling contract a basic appearance. An application chooses whether to include it, and any ordinary rule of the application overrides it.
_Avoid_: Base theme, Maia theme

### Entities and types

**Entity**:
A persisted domain object declared in a Spec with `entity()`, mapping to one database table. Many-to-many entities are kinds of Entity.
_Avoid_: Model, record, table

**Versioned entity**:
An Entity declared `versioned = true`, carrying a version number used for optimistic locking.
_Avoid_: Locked entity

**Stale version**:
The version a client sends with an update to a Versioned entity when it differs from the version currently stored. The update is refused as an optimistic locking failure and nothing is written.
_Avoid_: Version conflict, outdated record

**Version history**:
The feature, enabled with `recordVersionHistory = true`, that makes the Generator derive a History entity recording every version of an Entity. Implies a Versioned entity.
_Avoid_: Audit trail

**History entity**:
The Entity the Generator derives, named `<Entity>History`, for an Entity declared with version history. Holds one row per version of the audited record.
_Avoid_: Audit table

**Entity inheritance**:
An Entity declared with `superclass(parent)` that inherits the parent's fields. Its rows share the table of the hierarchy, and its repository covers only those of its own type and its descendants.
_Avoid_: Subclass table, polymorphic entity

**Type discriminator**:
The value, set with `typeDiscriminator`, that identifies which subtype an inherited Entity's row belongs to.
_Avoid_: Type code

**Abstract entity**:
An Entity declared `isAbstract = true` that only serves as a parent in Entity inheritance and is never instantiated on its own.
_Avoid_: Base table

**Entity ref**:
A minimal identifying projection of an Entity (its primary key, a display name, and optionally a shortcode), used wherever one Entity refers to another, such as foreign-key pickers, many-to-many sides, and the foreign-key columns of an Elasticsearch-backed Blotter, which are filtered and sorted on the display name.
_Avoid_: Pk and name, lookup, summary

**Selectable Entity**:
An Entity with few enough records that a user picks one from a list of them all, each shown as its Entity ref, rather than by searching. Wherever another Entity refers to it, that list is offered. The list may instead be split by one of the Entity's own references, so that the user picks from only the records that share it, such as the States of a chosen Country.
_Avoid_: Lookup entity, dropdown entity, reference data

**Dependent select**:
The form field with which a user picks a record of a Selectable Entity whose list is split. What it offers depends on another field of the same form, its **source**, which holds the record that the choices must share: the State or Province select offers only the States of the Country in the Country field. Without a source it offers nothing, and changing the source clears the choice.
_Avoid_: Cascading dropdown, linked select, child select

**Self-reference**:
A foreign key from an Entity to itself, declared with `foreignKeySelfReference()`, by which one record of an Entity points at another, such as a category lying within another. It is always optional.
_Avoid_: Recursive relationship, parent key

**Effective range**:
A pair of optional effective-from and effective-to bounds (timestamps or dates) on an Entity, managed either by the user or by the system, so that a record is only in force between them.
_Avoid_: Validity period, active dates

**Field type**:
The Spec-level type of an Entity field, which determines its database column, wire format, user-interface input and search mapping. A decimal Field type carries a precision and a scale.
_Avoid_: Data type, column type

**BigDecimal**:
A Field type for exact decimals, declared in a Spec as `FieldTypes.bigDecimal` (precision 19, scale 4) or `FieldTypes.bigDecimal(precision, scale)`. It is stored as `NUMERIC(precision,scale)` and sent over the wire as a JSON string.
_Avoid_: Decimal, Money

**Microtype**:
A class wrapping a primitive to give a field its own domain type, declared in a Spec with `stringType`, `intType`, `longType` or `booleanType`.
_Avoid_: Type, wrapper type

**Value class**:
The Kotlin inline-class variant of a Microtype, declared in a Spec with `stringValueClass` or `booleanValueClass`.
_Avoid_: Wrapper

**Provided type**:
A Microtype or Value class whose class is hand-written and only referenced by the Spec, marked with `provided()`.
_Avoid_: External type

### User interface

**Searchable DTO**:
A read-model projection of one or more Entities, declared with `searchableDto()`, with a generated search endpoint.
_Avoid_: View, query model

**Blotter**:
The AG Grid table that displays a Searchable DTO, one row per entry, with the columns declared on it.
_Avoid_: Grid, table, list view

**Blotter row DTO**:
The DTO holding exactly the columns a Blotter displays, one per row, projected from its Searchable DTO. A Hazelcast-backed Blotter's map stores these.
_Avoid_: Row model, grid row

**Paginated blotter**:
A Blotter that shows its results one page at a time, with controls to move between pages and choose the page size. The default mode.
_Avoid_: Paged grid

**Infinite-scroll blotter**:
A Blotter that loads more results as the user scrolls down. Declared with `infiniteScroll()`.
_Avoid_: Endless list

**Client-side blotter**:
A Blotter that loads its entire result set once and filters and sorts it in the browser. Suited to small data sets only.
_Avoid_: Local grid

**Hazelcast-backed Blotter**:
A Blotter whose rows come from a Hazelcast cache holding one entry per row, each exactly what the Blotter displays, kept fresh whenever any field of its Searchable DTO is updated. Always a Client-side blotter.
_Avoid_: Cached blotter

**Filter model**:
The filter conditions a user has set on a Blotter's columns. A column may have several conditions, combined with AND or OR; a row must satisfy the conditions of every filtered column.
_Avoid_: Filter state, search criteria

**Blank**:
A value that is null or missing, or, for text, the empty string.
_Avoid_: Empty, null value

**Blotter page**:
The Angular page that hosts a Blotter, declared with `blotterPage()` or `withBlotterPage {}`.
_Avoid_: List page

**Short ID**:
The truncated display of a uuid, with the full value available in a tooltip on hover and a copy-to-clipboard control. Used wherever a uuid is shown to the user, in forms and in Blotter cells.
_Avoid_: Truncated uuid

### Database

**Database Index**:
An index on the table that stores an Entity, declared on the Entity. A unique Database Index is a rule that no two rows may clash. It may cover only the rows meeting a condition, and may treat values that differ only in letter case, or two missing values, as the same.
_Avoid_: Index (which means an Elasticsearch index)

### Validation

**Entity validator**:
The generated check, opted into per concrete, non-history Entity, that decides whether an Entity instance obeys the constraints declared on its fields and Database Indexes. It runs automatically before an Entity is created or updated, and can be called directly by code that must carry on after a failure, such as a batch Job.
_Avoid_: Bean validator, constraint checker

**Conditional presence rule**:
A rule declared on an Entity that makes one nullable field's presence depend on the value of another enum field: the field is either required unless the other field has one of the listed values, or forbidden when it has one. A broken one is a field-level Violation on the dependent field.
_Avoid_: Cross-field constraint, dependent field rule

**Subtype presence rule**:
The rule, implied by Entity inheritance, that a stored row has a value for every required field of its own subtype and none for a field that its subtype does not have. Unlike a Conditional presence rule, it is never declared.
_Avoid_: Check constraint, subtype constraint

**Shared reference rule**:
A rule declared on an Entity that a record it refers to must itself refer to the same record as the Entity does, such as a City's State or Province being in the City's own Country. It does not apply when either reference is missing. A broken one is a field-level Violation on the reference to the record that disagrees.
_Avoid_: Matching foreign keys, cross-entity constraint

**Validation result**:
The outcome of running an Entity validator: every Violation found, or none. It is not an exception; the caller decides what to do with it.
_Avoid_: Validation errors, constraint violations

**Violation**:
One broken rule in a Validation result, identified by a stable constraint kind and its parameters, and carrying a default English message. A field-level Violation names one field; an object-level Violation concerns the Entity as a whole, such as a clash on a multi-field unique Database Index.
_Avoid_: Error, constraint violation

### Runtime services

**Authority**:
A function that can be performed on some aspect of the domain model, usually one of the CRUD operations. Declared statically in a Spec with `authority()`, never created dynamically.
_Avoid_: Permission, privilege

**CrudListener**:
A per-Entity callback interface that is told when an Entity instance is created, updated or deleted. Created, updated and deleted callbacks run after the transaction commits, outside it; the before-update and before-delete callbacks run inside the transaction, before the change.
_Avoid_: Observer, hook

**CrudNotifier**:
The per-Entity component that delivers CRUD events to every CrudListener. It only notifies listeners of changes that were committed.
_Avoid_: Publisher, dispatcher

**Props**:
The lookup facade for named application properties. Returns a Property override when one exists, otherwise the Spring Environment value.
_Avoid_: Config, settings

**Property override**:
A runtime-editable value for a named property, stored in the Props repo and taking precedence over the Spring Environment value of the same name.
_Avoid_: Dynamic property

**Feature**:
A class extending `Feature` that names a runtime-switchable behaviour. Its name is the class name.
_Avoid_: Flag

**Feature toggle**:
The persisted on/off state of a Feature, which can be flipped at runtime without redeploying.
_Avoid_: Feature flag

**Activation strategy**:
A pluggable rule that decides, from stored parameters, whether a toggled Feature is active for a given request.
_Avoid_: Toggle condition

**Job**:
A Spring bean implementing `MaiaJob`, identified by a unique job name and run on demand by the job service.
_Avoid_: Task, batch

**Job execution**:
One recorded run of a Job, with a status of running, success, failed or abandoned.
_Avoid_: Job run

### Elasticsearch

**Index**:
One versioned Elasticsearch index managed by Maia, identified by a base name and a version. Only one version of a base name is active at a time.
_Avoid_: Collection, table

**Document count**:
The number of documents in one Index, shown as "Docs" on the Elastic Indices dashboard.
_Avoid_: Record count, row count

### Amy

**Amy project**:
A named workspace in amy with a Bound board and an optional Jira filter that scopes its issues, accessible only to the users in User groups linked to it. Its creator becomes its project admin.
_Avoid_: Board, dashboard, workspace

**Selected project**:
The Amy project the user is currently working in. It is set by choosing a project in the project selector or by opening any page of a project, and stays selected on pages that belong to no project until another is chosen, the user signs out, or the project is no longer one the user can reach. It is not remembered between visits.
_Avoid_: Current project, active project, open project

**Project selector**:
The control in amy's site header that shows the Selected project, or a prompt to select one, and opens a list of the user's Amy projects with a "New project..." choice at the bottom.
_Avoid_: Project switcher, project picker

**Jira project**:
A project in the connected Jira Cloud site, identified by its Jira project key.
_Avoid_: Amy project (a different thing)

**User group**:
A named set of users that carries authorities, and is linked to zero or more Amy projects. Its authorities apply only to the Amy projects it is linked to.
_Avoid_: Team, role

**User state**:
Whether a user can sign in: invited (no password yet), active (can sign in) or deactivated (cannot sign in; users are never deleted).
_Avoid_: Account status

**Invitation**:
A single-use token, stored only as a hash, that lets an invited person (purpose invite, 7 days) or an active user (purpose reset, 1 hour) choose a password. The emailed link that carries it is called the set-password link, and is only ever emailed, never shown in a response or a screen. The one exception is the `dev` profile, which logs each email, link included, instead of sending it; it refuses to start beside a real mail key.
_Avoid_: Invite link (as a stored thing)

**Project admin**:
A user who holds `AMY_PROJECT_ADMIN` on an Amy project through a User group linked to it.
_Avoid_: Project owner

**Jira filter**:
A saved, named JQL query in the connected Jira Cloud site. An Amy project may reference one by id to scope its issues; its JQL is read from Jira on every pull, so edits in Jira apply on the next refresh.
_Avoid_: Saved search, query, JQL (as a stored thing on an Amy project)

**Board filter**:
The Jira filter that defines which issues a Jira board shows. Not chosen by amy; it belongs to the Bound board.
_Avoid_: Jira filter (a different thing)

**Bound board**:
The Jira Kanban board an Amy project reads its columns from. It maps every Jira status to a board column.
_Avoid_: Linked board

**Triage column**, **Backlog column** and **Done column**:
The bound board columns the project admin marks to say where work is before it begins and where it ends. A project has exactly one Triage column, one or more Backlog columns (somewhere work waits once it has been triaged), and one Done column. The admin must choose every one; none is assumed. They are chosen from the bound board's columns, not from its statuses. Reading the board left to right, the Triage column comes first, then the Backlog columns, then the started columns, then the Done column, which must be the last column that has statuses: Done means Done, and further work on an issue after it is a new issue.
_Avoid_: Start column, start status, done status, backlog status, lead time start column

**Started column**:
Any bound board column that is not the Triage column, a Backlog column or the Done column. An issue in one has work begun on it.
_Avoid_: In-progress column, active column

**Waiting column**:
A Started column the project admin marks to say that an issue in it is held up, not being worked on, such as "Blocked" or "Ready for QA". Marking is optional. Every Started column not marked is an **active column**. The Triage, Backlog and Done columns are neither.
_Avoid_: Blocked column, queue column, idle column

**Workflow stage**:
Where a bound board column stands: not started (the Triage column and the Backlog columns), in progress (a Started column) or done (the Done column).
_Avoid_: Phase, status category

**Age**:
The elapsed calendar days since an issue's first-ever entry into its current board column.
_Avoid_: Time in status

**Age threshold**:
An Age, in whole days, at which an Amy project considers issues in a board column to have reached a level of concern. A column has three, **Warning**, **Overdue** and **Critical**, each the Age at which that level starts. An issue whose Age has reached none of the column's thresholds is healthy.
_Avoid_: SLA, limit, green/amber/red threshold

**Cycle time**:
The elapsed calendar days from an issue's first entry into a Started column or the Done column to its most recent entry into the Done column.
_Avoid_: Throughput time

**Lead time**:
The elapsed calendar days from an issue's first entry into any Backlog column to its most recent entry into the Done column. An issue that never entered a Backlog column starts at the same moment as its Cycle time, so its Lead time equals its Cycle time. It differs from Cycle time only in where the clock starts.
_Avoid_: Throughput time, cycle time (a different clock)

**Flow efficiency**:
The share of an issue's Cycle time spent in active columns, in calendar days: active time divided by active plus waiting time. Time is summed over every visit to a column between the issue's Cycle time start and its most recent entry into the Done column, so a reopened or bouncing issue counts all its visits. Time in the Triage and Backlog columns, even a return to one inside that window, is part of neither side, so it is never measured against Lead time.
_Avoid_: Process efficiency, touch time ratio

**Weekly flow efficiency**:
For a week, the Flow efficiency of the chosen issue types' issues whose most recent entry into the Done column fell in that week, taken as the sum of their active time over the sum of their active plus waiting time, not the average of their individual Flow efficiencies. An issue with no active or waiting time is left out. A week with no counted issues has no value. Weeks run Monday to Sunday in the viewer's time zone.
_Avoid_: Average flow efficiency

**Correctness**:
For a week, the share of counted issues that are not bugs: the non-bug issues whose most recent entry into the Done column fell in that week, divided by those same issues plus the bug issues logged that week. Weeks run Monday to Sunday in the viewer's time zone.
_Avoid_: Quality, defect rate

**Bug**:
An issue whose Jira issue type is named "Bug", compared case-insensitively. Every other issue is a non-bug.
_Avoid_: Defect

**Throughput**:
For a week, the number of issues of the chosen issue types whose most recent entry into the Done column fell in that week. Weeks run Monday to Sunday in the viewer's time zone. An issue that left the board still counts; an issue reopened since is counted again only when it re-enters the Done column.
_Avoid_: Velocity, completion rate

**Monte Carlo forecast**:
A prediction of future delivery made by repeatedly resampling the weeks of the Forecast window and adding up their Throughput. It answers either "how many issues will be done by a date" or "when will a number of issues be done", each at a stated confidence.
_Avoid_: Simulation, projection, estimate

**Forecast start**:
The Monday after today. A Monte Carlo forecast counts whole weeks from here; the current week is neither history nor forecast.
_Avoid_: Start date

**Confidence level**:
The share of a Monte Carlo forecast's trials that did at least as well as a stated result: at least that many issues done by the date, or done by that week. The levels shown are 50, 70, 85 and 95 percent.
_Avoid_: Probability, percentile

**Forecast window**:
The past weeks whose Throughput a Monte Carlo forecast resamples: the weeks inside the dashboard's date range once the user has chosen one, and the last 12 complete weeks until then (the dashboard's own starting range, the last 90 days, is not used). The card says which it is using. Only whole Monday-to-Sunday weeks lying fully inside the range count: a week the range covers only partly at its start or end, and the current week, are never part of it. Weeks with no Throughput count as samples. Only issues of the chosen issue types are counted.
_Avoid_: History, sample period

**System admin**:
A user with the system-wide admin role, who administers users, user groups and every Amy project, as distinct from a project admin.
_Avoid_: Super admin, global admin
