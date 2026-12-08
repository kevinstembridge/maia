CREATE TABLE maia.validation_ref (
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    PRIMARY KEY(id)
);


-- Type Discriminators:
--    ValidationSample -> SAMPLE
CREATE TABLE maia.validation_base (
    type_discriminator text not null,
    base_code text NULL,
    base_name text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    email text NULL,
    email_nullable text NULL,
    group_code text NULL,
    id uuid NOT NULL,
    item_code text NULL,
    length_text text NULL,
    length_text_nullable text NULL,
    max_count bigint NULL,
    max_count_nullable bigint NULL,
    min_count integer NULL,
    min_count_nullable integer NULL,
    not_blank_text text NULL,
    not_blank_text_nullable text NULL,
    not_empty_text text NULL,
    not_empty_text_nullable text NULL,
    optional_note text NULL,
    ref_id uuid NULL REFERENCES maia.validation_ref(id),
    required_note text NULL,
    unique_code text NULL,
    website text NULL,
    website_nullable text NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX validation_sample_unique_code_uidx ON maia.validation_base(unique_code, type_discriminator);
CREATE UNIQUE INDEX validation_sample_group_code_item_code_uidx ON maia.validation_base(group_code, item_code, type_discriminator);
