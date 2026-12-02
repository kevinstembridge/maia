
CREATE TABLE amy.jira_project_allowlist_entry (
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    jira_project_key text NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX jira_project_allowlist_entry_jira_project_key_uidx ON amy.jira_project_allowlist_entry(jira_project_key);


CREATE TABLE amy.jira_project_allowlist_entry_history (
    change_type text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    jira_project_key text NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY(id, version)
);
CREATE INDEX hist_jira_project_allowlist_entry_jira_project_key_idx ON amy.jira_project_allowlist_entry_history(jira_project_key);


CREATE TABLE amy.amy_project (
    board_id bigint NOT NULL,
    created_by_id uuid NOT NULL REFERENCES amy.user(id),
    created_timestamp timestamp(3) with time zone NOT NULL,
    done_column text NOT NULL,
    id uuid NOT NULL,
    jira_project_keys text[] NOT NULL,
    jql text NULL,
    last_modified_timestamp timestamp(3) with time zone NOT NULL,
    name text NOT NULL,
    start_column text NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX amy_project_name_uidx ON amy.amy_project(name);


CREATE TABLE amy.amy_project_history (
    board_id bigint NOT NULL,
    change_type text NOT NULL,
    created_by_id uuid NOT NULL,
    created_by_version bigint NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    done_column text NOT NULL,
    id uuid NOT NULL,
    jira_project_keys text[] NOT NULL,
    jql text NULL,
    last_modified_timestamp timestamp(3) with time zone NOT NULL,
    name text NOT NULL,
    start_column text NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY(id, version)
);
CREATE INDEX hist_amy_project_name_idx ON amy.amy_project_history(name);
ALTER TABLE amy.amy_project_history ADD CONSTRAINT amy_project_history_created_by_id_fkey FOREIGN KEY (created_by_id, created_by_version) REFERENCES amy.user_history(id, version);


CREATE TABLE amy.group_project_link (
    amy_project_id uuid NOT NULL REFERENCES amy.amy_project(id),
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    user_group_id uuid NOT NULL REFERENCES amy.user_group(id),
    version bigint NOT NULL,
    PRIMARY KEY(id)
);
CREATE INDEX group_project_link_user_group_id_idx ON amy.group_project_link(user_group_id);
CREATE INDEX group_project_link_amy_project_id_idx ON amy.group_project_link(amy_project_id);


CREATE TABLE amy.group_project_link_history (
    amy_project_id uuid NOT NULL,
    amy_project_version bigint NOT NULL,
    change_type text NOT NULL,
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    user_group_id uuid NOT NULL,
    user_group_version bigint NOT NULL,
    version bigint NOT NULL,
    PRIMARY KEY(id, version)
);
CREATE INDEX hist_group_project_link_user_group_id_idx ON amy.group_project_link_history(user_group_id);
CREATE INDEX hist_group_project_link_amy_project_id_idx ON amy.group_project_link_history(amy_project_id);
ALTER TABLE amy.group_project_link_history ADD CONSTRAINT group_project_link_history_amy_project_id_fkey FOREIGN KEY (amy_project_id, amy_project_version) REFERENCES amy.amy_project_history(id, version);
ALTER TABLE amy.group_project_link_history ADD CONSTRAINT group_project_link_history_user_group_id_fkey FOREIGN KEY (user_group_id, user_group_version) REFERENCES amy.user_group_history(id, version);
