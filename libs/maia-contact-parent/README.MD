# maia-contact

Contact mechanisms (ADR-0016), following Len Silverston's Level 4 Contact Mechanism Pattern. So far:
postal addresses, the applications that record their use, and countries. Backend only.

## Using it

1. Depend on `maia-contact-starter`, which auto-configures the repos and services.
2. In your own migration, create the `contact` schema and copy in the tables from
   `maia-contact-dao/src/generated/sql/create_entity_tables.sql`.
3. In the same migration, add the foreign key the Generator cannot declare:

       ALTER TABLE contact.geographic_boundary
           ADD CONSTRAINT geographic_boundary_within_id_fkey
           FOREIGN KEY (within_id) REFERENCES contact.geographic_boundary(id);

4. Add `classpath:db/contact` to Flyway's locations for the reference data.
5. To link records of your own, instantiate `ContactSpec` in your spec and pass
   `contactMechanismApplicationEntityDef` to `foreignKey()`, with a unique index on that field.
   Do not add the module's `modelDef` to your `modelDefs`.

`maia-contact-showcase` is a test application that does all of this.

## Schema diff

The schema diff only compares the tables of the specs you give it, so your application's diff does
not look at the `contact` tables. A diff of `ContactApplicationSpec` itself reports the hand-written
foreign key as a warning (`extra foreign key on column 'within_id'`), with no error and no fix SQL.
Keep the constraint.

## Reference data and its licence

Countries are ISO 3166-1, taken from the Debian
[iso-codes](https://salsa.debian.org/iso-codes-team/iso-codes) dataset. iso-codes is licensed
**LGPL-2.1-or-later**, unlike the rest of Maia (Apache-2.0). That licence allows using, changing and
redistributing the data, so the derived file
`maia-contact-dao/src/main/resources/db/contact/R__contact_reference_data.sql` stays under it: it
carries the copyright and licence notice, and the licence text ships in the same jar at
`META-INF/licenses/iso-codes-LGPL-2.1.txt`. Keep all three when changing or repackaging it.

To regenerate the file from a newer iso-codes release, update the version in
`maia-contact-dao/reference-data/generate_reference_data.py` and run it.
