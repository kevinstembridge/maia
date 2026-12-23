# Contact mechanisms are a Maia module, and have no owner

> Superseded on 2026-12-23. The module moved to the Little Aircraft application, its only user, which records the model in its own ADR. Maia no longer provides Contact Mechanisms.

Maia provides contact mechanisms (postal address first, telecommunications numbers and electronic addresses later) as a library module, following Len Silverston's Level 4 Contact Mechanism Pattern. A Contact Mechanism has no owner and may be shared by more than one Party. Whoever uses it is linked to it by a dated Contact Mechanism Application.

A Maia library cannot know an application's Party or other records, so the library's Application has no target. Each application adds its own link table per target type (for example application to Party, application to Aircraft) with real foreign keys.

Alternatives considered: building it in Little Aircraft and extracting it later (rejected: it is wanted as reusable from the start); giving each mechanism an owning Party (rejected: two Parties must be able to share one); moving Party into Maia (rejected: much larger, and non-Party targets would still need link tables); and a generic target type and id (rejected: the database could not enforce that the target exists).

Consequences. Each application, not the database, must ensure that an Application has exactly one target. Editing a shared record can affect other Parties, so an in-place correction is allowed only while a single Party uses the Contact Mechanism; any other change gives the editing Party a different one. The application enforces this too, because only it knows which Party is behind a link.
