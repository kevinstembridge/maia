-- Type Discriminators:
--    SubtypeLinkCountry -> COUNTRY
--    SubtypeLinkRegion -> REGION
--    SubtypeLinkCity -> CITY
CREATE TABLE maia.subtype_link_place (
    type_discriminator text not null,
    country_id uuid NULL REFERENCES maia.subtype_link_place(id),
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    region_id uuid NULL REFERENCES maia.subtype_link_place(id),
    PRIMARY KEY(id)
);
