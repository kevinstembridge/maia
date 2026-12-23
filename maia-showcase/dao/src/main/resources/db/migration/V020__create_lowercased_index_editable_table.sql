CREATE TABLE maia.lowercased_index_editable (
    alias text NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    key text NOT NULL,
    label text NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX lowercased_index_editable_key_key ON maia.lowercased_index_editable(lower(key));
CREATE UNIQUE INDEX lowercased_index_editable_alias_key ON maia.lowercased_index_editable(lower(alias));


CREATE TABLE maia.lowercased_index_editable_history (
    alias text NULL,
    change_type text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    key text NOT NULL,
    label text NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY(id, version)
);
