ALTER TABLE maia.self_reference_sample
    ADD COLUMN replaces_id uuid NULL REFERENCES maia.self_reference_sample(id);

ALTER TABLE maia.self_reference_sample
    ADD COLUMN version bigint NOT NULL DEFAULT 1;

ALTER TABLE maia.self_reference_sample
    ALTER COLUMN version DROP DEFAULT;

CREATE TABLE maia.self_reference_sample_history (
    change_type text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    name text NOT NULL,
    replaces_id uuid NULL,
    replaces_version bigint NULL,
    version bigint NOT NULL,
    within_id uuid NULL,
    within_version bigint NULL,
    PRIMARY KEY(id, version)
);
ALTER TABLE maia.self_reference_sample_history ADD CONSTRAINT self_reference_sample_history_replaces_id_fkey FOREIGN KEY (replaces_id, replaces_version) REFERENCES maia.self_reference_sample_history(id, version);
ALTER TABLE maia.self_reference_sample_history ADD CONSTRAINT self_reference_sample_history_within_id_fkey FOREIGN KEY (within_id, within_version) REFERENCES maia.self_reference_sample_history(id, version);
