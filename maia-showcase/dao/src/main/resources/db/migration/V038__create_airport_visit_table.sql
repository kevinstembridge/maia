CREATE TABLE maia.airport_visit (
    airport_id uuid NOT NULL REFERENCES maia.selectable_airport(id),
    country_id uuid NULL REFERENCES maia.selectable_country(id),
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    PRIMARY KEY(id)
);
