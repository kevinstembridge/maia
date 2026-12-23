CREATE TABLE maia.lowercased_index_sample (
    category text NOT NULL,
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX lowercased_index_sample_category_name_key ON maia.lowercased_index_sample(category, lower(name));
CREATE UNIQUE INDEX lowercased_index_sample_code_key ON maia.lowercased_index_sample(lower(code));
CREATE INDEX lowercased_index_sample_code_idx ON maia.lowercased_index_sample(code);


CREATE TABLE maia.lowercased_index_sample_history (
    category text NOT NULL,
    change_type text NOT NULL,
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY(id, version)
);
CREATE INDEX hist_lowercased_index_sample_code_idx ON maia.lowercased_index_sample_history(code);


-- Type Discriminators:
--    LowercasedIndexSub -> SUB
CREATE TABLE maia.lowercased_index_base (
    type_discriminator text not null,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX lowercased_index_sub_name_key ON maia.lowercased_index_base(lower(name), type_discriminator);
