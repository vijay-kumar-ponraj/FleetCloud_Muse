-- Runs after the schema files. The API connects as this role, which row-level security applies to.
CREATE ROLE app_rw LOGIN NOSUPERUSER NOBYPASSRLS;
GRANT USAGE ON SCHEMA public TO app_rw;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO app_rw;
GRANT EXECUTE ON FUNCTION load_principal(text) TO app_rw;
