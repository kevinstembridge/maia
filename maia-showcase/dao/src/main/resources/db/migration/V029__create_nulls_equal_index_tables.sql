CREATE TABLE maia.nulls_equal_sample (
    alias text NULL,
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    label text NULL,
    type text NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX nulls_equal_sample_code_type_key ON maia.nulls_equal_sample(code, type) NULLS NOT DISTINCT;
CREATE UNIQUE INDEX nulls_equal_sample_type_alias_key ON maia.nulls_equal_sample(type, lower(alias)) NULLS NOT DISTINCT;


CREATE TABLE maia.nulls_equal_single (
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    key text NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX nulls_equal_single_key_key ON maia.nulls_equal_single(key) NULLS NOT DISTINCT;


-- Type Discriminators:
--    NullsEqualFixedOne -> ONE
--    NullsEqualFixedTwo -> TWO
CREATE TABLE maia.nulls_equal_fixed_base (
    type_discriminator text not null,
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    note text NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX nulls_equal_fixed_one_code_note_key ON maia.nulls_equal_fixed_base(code, note, type_discriminator) NULLS NOT DISTINCT WHERE type_discriminator = 'ONE';
