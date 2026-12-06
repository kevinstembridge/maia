-- Age thresholds per Amy project and board column (copied from the generated create_entity_tables.sql)


CREATE TABLE amy.age_threshold (
    amy_project_id uuid NOT NULL REFERENCES amy.amy_project(id),
    column_name text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    critical_days integer NOT NULL,
    id uuid NOT NULL,
    overdue_days integer NOT NULL,
    version bigint NOT NULL,
    warning_days integer NOT NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX age_threshold_column_name_amy_project_id_uidx ON amy.age_threshold(column_name, amy_project_id);


CREATE TABLE amy.age_threshold_history (
    amy_project_id uuid NOT NULL,
    amy_project_version bigint NOT NULL,
    change_type text NOT NULL,
    column_name text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    critical_days integer NOT NULL,
    id uuid NOT NULL,
    overdue_days integer NOT NULL,
    version bigint NOT NULL,
    warning_days integer NOT NULL,
    PRIMARY KEY(id, version)
);
CREATE INDEX hist_age_threshold_column_name_amy_project_id_idx ON amy.age_threshold_history(column_name, amy_project_id);
ALTER TABLE amy.age_threshold_history ADD CONSTRAINT age_threshold_history_amy_project_id_fkey FOREIGN KEY (amy_project_id, amy_project_version) REFERENCES amy.amy_project_history(id, version);
