
CREATE ROLE amy_read_only IN ROLE pg_read_all_data;

CREATE ROLE amy_read_write IN ROLE pg_write_all_data, amy_read_only;

CREATE ROLE amy_owner_role IN ROLE amy_read_write;
GRANT ALL ON SCHEMA public TO amy_owner_role;

CREATE ROLE amy_owner LOGIN PASSWORD 'amy_owner_password' IN ROLE amy_owner_role;

CREATE ROLE amy_app LOGIN PASSWORD 'amy_app_password' IN ROLE amy_read_write;

CREATE DATABASE amy_db OWNER amy_owner;
