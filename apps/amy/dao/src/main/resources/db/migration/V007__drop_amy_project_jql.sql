-- Hand-typed JQL is gone: a Jira filter is the only way to scope a project beyond its board.
-- A project that had typed JQL (and no filter) is now scoped by its board alone; the stored values are discarded with the column.
ALTER TABLE amy.amy_project DROP COLUMN jql;
ALTER TABLE amy.amy_project_history DROP COLUMN jql;
