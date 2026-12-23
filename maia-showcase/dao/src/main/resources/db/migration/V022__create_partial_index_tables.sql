CREATE TABLE maia.partial_index_boundary (
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    shortcode text NOT NULL,
    type text NOT NULL,
    within_id uuid NULL REFERENCES maia.partial_index_boundary(id),
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX partial_index_boundary_typed_name_key ON maia.partial_index_boundary(within_id, type, lower(name)) WHERE type IN ('CITY', 'POSTAL_CODE');
CREATE UNIQUE INDEX partial_index_boundary_type_shortcode_uidx ON maia.partial_index_boundary(type, shortcode);
CREATE UNIQUE INDEX partial_index_boundary_country_key ON maia.partial_index_boundary(type) WHERE type IN ('COUNTRY');


CREATE TABLE maia.partial_index_sample (
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    key text NOT NULL,
    type text NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX partial_index_sample_key_type_key ON maia.partial_index_sample(key, type) WHERE type IN ('CITY');
