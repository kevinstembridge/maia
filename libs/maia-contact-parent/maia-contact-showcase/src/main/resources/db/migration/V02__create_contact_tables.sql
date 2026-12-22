-- The maia-contact module's tables, copied from
-- maia-contact-dao/src/generated/sql/create_entity_tables.sql.

-- Type Discriminators:
--    PostalAddress -> PA
CREATE TABLE contact.contact_mechanism (
    type_discriminator text not null,
    address_line1 text NULL,
    address_line2 text NULL,
    address_line3 text NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    PRIMARY KEY(id)
);


CREATE TABLE contact.contact_mechanism_application (
    contact_mechanism_id uuid NOT NULL REFERENCES contact.contact_mechanism(id),
    created_timestamp timestamp(3) with time zone NOT NULL,
    from_date date NOT NULL,
    id uuid NOT NULL,
    label text NULL,
    thru_date date NULL,
    PRIMARY KEY(id)
);


CREATE TABLE contact.geographic_boundary (
    abbreviation text NULL,
    code text NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    type text NOT NULL,
    within_id uuid NULL,
    PRIMARY KEY(id)
);


CREATE TABLE contact.postal_address_boundary (
    created_timestamp timestamp(3) with time zone NOT NULL,
    from_date date NOT NULL,
    geographic_boundary_id uuid NOT NULL REFERENCES contact.geographic_boundary(id),
    id uuid NOT NULL,
    postal_address_id uuid NOT NULL REFERENCES contact.contact_mechanism(id),
    thru_date date NULL,
    PRIMARY KEY(id)
);


-- Hand-written: a spec cannot declare a foreign key from an entity to itself.
ALTER TABLE contact.geographic_boundary
    ADD CONSTRAINT geographic_boundary_within_id_fkey
    FOREIGN KEY (within_id) REFERENCES contact.geographic_boundary(id);

-- Hand-written: one city or postal code of a name, ignoring case, under the same parent.
CREATE UNIQUE INDEX geographic_boundary_typed_name_key
    ON contact.geographic_boundary (within_id, type, lower(name))
    WHERE type IN ('CITY', 'POSTAL_CODE');
