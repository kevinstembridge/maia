-- Type Discriminators:
--    UpsertModifiableLeaf -> LEAF
--    UpsertModifiableSub -> SUB
CREATE TABLE maia.upsert_modifiable_base (
    type_discriminator text not null,
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    extra text NULL,
    id uuid NOT NULL,
    label text NOT NULL,
    note text NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX upsert_modifiable_base_code_uidx ON maia.upsert_modifiable_base(code, type_discriminator);


-- Type Discriminators:
--    UpsertFixedLeaf -> LEAF
--    UpsertFixedSub -> SUB
CREATE TABLE maia.upsert_fixed_base (
    type_discriminator text not null,
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    extra text NULL,
    id uuid NOT NULL,
    note text NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX upsert_fixed_base_code_uidx ON maia.upsert_fixed_base(code, type_discriminator);
