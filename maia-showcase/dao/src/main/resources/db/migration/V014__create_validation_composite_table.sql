CREATE TABLE maia.validation_composite (
    created_timestamp timestamp(3) with time zone NOT NULL,
    key_number integer NOT NULL,
    key_part text NOT NULL,
    unique_code text NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY(key_number, key_part)
);
CREATE UNIQUE INDEX validation_composite_unique_code_uidx ON maia.validation_composite(unique_code);
