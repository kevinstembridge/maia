CREATE TABLE maia.unique_lookup_overload_sample (
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX unique_lookup_overload_sample_code_uidx ON maia.unique_lookup_overload_sample(code);
CREATE UNIQUE INDEX unique_lookup_overload_sample_name_uidx ON maia.unique_lookup_overload_sample(name);
CREATE UNIQUE INDEX unique_lookup_overload_sample_lower_name_key ON maia.unique_lookup_overload_sample(lower(name));
