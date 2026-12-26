-- Type Discriminators:
--    AbstractSubtypeLeafOne -> LEAF_ONE
--    AbstractSubtypeLeafTwo -> LEAF_TWO
--    AbstractSubtypeSibling -> SIBLING
CREATE TABLE maia.abstract_subtype_root (
    type_discriminator text not null,
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX abstract_subtype_middle_code_uidx ON maia.abstract_subtype_root(code, type_discriminator);
