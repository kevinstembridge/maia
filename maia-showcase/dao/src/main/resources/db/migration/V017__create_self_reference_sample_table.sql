CREATE TABLE maia.self_reference_sample (
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    within_id uuid NULL REFERENCES maia.self_reference_sample(id),
    PRIMARY KEY(id)
);
