CREATE TABLE maia.selectable_country (
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    PRIMARY KEY(id)
);
