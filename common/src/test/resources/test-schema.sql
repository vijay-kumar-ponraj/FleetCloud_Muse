-- The tables that the common entities map. The application schema belongs in a/db/schema.sql.
CREATE TABLE companies (id text PRIMARY KEY, name text NOT NULL, version bigint NOT NULL DEFAULT 0);
CREATE TABLE stores (
    id text PRIMARY KEY,
    company_id text NOT NULL REFERENCES companies,
    name text NOT NULL,
    version bigint NOT NULL DEFAULT 0,
    UNIQUE (id, company_id)
);
CREATE TABLE robots (
    id text PRIMARY KEY,
    store_id text NOT NULL,
    company_id text NOT NULL,
    serial text NOT NULL,
    version bigint NOT NULL DEFAULT 0,
    FOREIGN KEY (store_id, company_id) REFERENCES stores (id, company_id)
);
