CREATE TABLE maia.country_trip (
    created_timestamp timestamp(3) with time zone NOT NULL,
    destination_id uuid NOT NULL REFERENCES maia.selectable_country(id),
    id uuid NOT NULL,
    name text NOT NULL,
    origin_id uuid NOT NULL REFERENCES maia.selectable_country(id),
    stopover_id uuid NULL REFERENCES maia.selectable_country(id),
    trip_type text NOT NULL,
    PRIMARY KEY(id)
);
