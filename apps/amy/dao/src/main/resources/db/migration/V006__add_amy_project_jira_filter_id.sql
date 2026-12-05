-- An Amy project remembers which Jira filter scopes it (the filter's JQL is read from Jira on every pull).
-- The old jql column stays until the typed-JQL path is removed.
ALTER TABLE amy.amy_project ADD COLUMN jira_filter_id text NULL;
ALTER TABLE amy.amy_project_history ADD COLUMN jira_filter_id text NULL;
