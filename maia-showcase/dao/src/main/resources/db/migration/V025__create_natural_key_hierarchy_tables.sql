-- Type Discriminators:
--    NaturalKeyModifiableOne -> ONE
--    NaturalKeyModifiableTwo -> TWO
CREATE TABLE maia.natural_key_modifiable_base (
    type_discriminator text not null,
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    label text NOT NULL,
    PRIMARY KEY(code)
);


-- Type Discriminators:
--    NaturalKeyFixedOne -> ONE
--    NaturalKeyFixedTwo -> TWO
CREATE TABLE maia.natural_key_fixed_base (
    type_discriminator text not null,
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    PRIMARY KEY(code)
);
