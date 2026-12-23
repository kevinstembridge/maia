CREATE TABLE maia.lowercased_index_crud (
    category text NULL,
    code text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX lowercased_index_crud_name_key ON maia.lowercased_index_crud(lower(name));
CREATE UNIQUE INDEX lowercased_index_crud_category_code_key ON maia.lowercased_index_crud(category, lower(code));
