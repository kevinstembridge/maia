CREATE TABLE maia.selectable_airport (
    code text NOT NULL,
    country_id uuid NOT NULL REFERENCES maia.selectable_country(id),
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    note text NOT NULL,
    PRIMARY KEY(id)
);
