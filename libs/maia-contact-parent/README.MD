# maia-contact

Contact mechanisms (ADR-0016), following Len Silverston's Level 4 Contact Mechanism Pattern. So far:
postal addresses, the applications that record their use, and the Geographic Boundaries that place
them. Backend only.

## Using it

1. Depend on `maia-contact-starter`, which auto-configures the repos and services.
2. In your own migration, create the `contact` schema and copy in the tables from
   `maia-contact-dao/src/generated/sql/create_entity_tables.sql`.
3. In the same migration, add the constraints the Generator cannot declare:

       ALTER TABLE contact.geographic_boundary
           ADD CONSTRAINT geographic_boundary_within_id_fkey
           FOREIGN KEY (within_id) REFERENCES contact.geographic_boundary(id);

       CREATE UNIQUE INDEX geographic_boundary_typed_name_key
           ON contact.geographic_boundary (within_id, type, lower(name))
           WHERE type IN ('CITY', 'POSTAL_CODE');

4. Add `classpath:db/contact` to Flyway's locations for the reference data.
5. To link records of your own, instantiate `ContactSpec` in your spec and pass
   `contactMechanismApplicationEntityDef` to `foreignKey()`, with a unique index on that field.
   Do not add the module's `modelDef` to your `modelDefs`.

`maia-contact-showcase` is a test application that does all of this.

## Geographic Boundaries

Countries and their states or provinces are preloaded. `GeographicBoundaryService` lists them,
ordered by name. Cities and postal codes are created by `PostalAddressService` from what is typed:
a name is trimmed, and one that matches ignoring case under the same parent reuses the existing
record, keeping the spelling first typed. A city lies within the address's state, or within its
country when it has none. A postal code lies within the country.

Only the top level of each country's ISO 3166-2 subdivisions is loaded, so that a state or province
always lies directly within its country. That gives, for example, the four nations of the United
Kingdom and the regions of France and Italy, not their counties, departments or provinces.

The generator drops the annotations iso-codes puts in some names (`Wales [Cymru GB-CYM]` becomes
`Wales`), and where states of one country share a name it adds the type: `Toshkent (City)` and
`Toshkent (Region)`. Ids come from the ISO codes, so neither changes them.

## Using and changing an address

`ContactMechanismApplicationService` records the use of a mechanism (`apply`), renames it
(`relabel`) and ends it (`end`). `PostalAddressService.findAllByIds` reads many addresses in a fixed
number of queries.

There are two ways to edit. `PostalAddressService.correct` changes an address in place (a
Correction), so that everything using it sees the new value. `ContactMechanismApplicationService.change`
ends one application and starts a new one, with the same label, on a different mechanism, leaving
every other user of the old one as it was; create the new address first, then link the returned
application to whoever the old one reached. The module cannot tell who uses a mechanism, so your
application decides whether a Correction is allowed.

## Schema diff

The schema diff only compares the tables of the specs you give it, so your application's diff does
not look at the `contact` tables. A diff of `ContactApplicationSpec` itself reports the hand-written
foreign key as a warning (`extra foreign key on column 'within_id'`), with no error and no fix SQL.
Keep the constraint, and the index.

## Reference data and its licence

Countries are ISO 3166-1 and states or provinces ISO 3166-2, taken from the Debian
[iso-codes](https://salsa.debian.org/iso-codes-team/iso-codes) dataset. iso-codes is licensed
**LGPL-2.1-or-later**, unlike the rest of Maia (Apache-2.0). That licence allows using, changing and
redistributing the data, so the derived file
`maia-contact-dao/src/main/resources/db/contact/R__contact_reference_data.sql` stays under it: it
carries the copyright and licence notice, and the licence text ships in the same jar at
`META-INF/licenses/iso-codes-LGPL-2.1.txt`. Keep all three when changing or repackaging it.

To regenerate the file from a newer iso-codes release, update the version in
`maia-contact-dao/reference-data/generate_reference_data.py` and run it.
