CREATE TABLE maia.selectable_currency (
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    PRIMARY KEY(id)
);
