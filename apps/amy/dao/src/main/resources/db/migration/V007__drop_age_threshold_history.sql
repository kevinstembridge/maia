-- Age thresholds keep no version history: nothing reads it and saving replaces the rows (copied from the generated create_entity_tables.sql)

DROP TABLE amy.age_threshold_history;
ALTER TABLE amy.age_threshold DROP COLUMN version;
