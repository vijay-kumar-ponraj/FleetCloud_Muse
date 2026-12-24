-- The given tables, extended for permissions. Row-level security keeps each caller inside their companies.
CREATE TABLE companies (
    id      text PRIMARY KEY CHECK (id <> ''),
    name    text NOT NULL,
    version bigint NOT NULL DEFAULT 0
);

CREATE TABLE stores (
    id         text PRIMARY KEY,
    company_id text NOT NULL REFERENCES companies,
    name       text NOT NULL,
    version    bigint NOT NULL DEFAULT 0,
    UNIQUE (id, company_id)
);

CREATE TABLE robots (
    id         text PRIMARY KEY,
    store_id   text NOT NULL,
    company_id text NOT NULL,
    serial     text NOT NULL,
    version    bigint NOT NULL DEFAULT 0,
    FOREIGN KEY (store_id, company_id) REFERENCES stores (id, company_id)
);

CREATE TABLE users (
    id         text PRIMARY KEY,
    role       text NOT NULL CHECK (role IN ('ADMIN', 'ACCOUNT_MANAGER', 'COMPANY_ADMIN', 'COMPANY_USER')),
    company_id text REFERENCES companies,
    active     boolean NOT NULL,
    version    bigint NOT NULL DEFAULT 0,
    UNIQUE (id, company_id),
    -- Staff have no company, and everyone else has one.
    CHECK ((role IN ('ADMIN', 'ACCOUNT_MANAGER')) = (company_id IS NULL))
);

CREATE TABLE user_stores (
    user_id    text NOT NULL,
    company_id text NOT NULL,
    store_id   text NOT NULL,
    PRIMARY KEY (user_id, store_id),
    -- Both keys include the company, so a user and a store of different companies cannot be joined.
    FOREIGN KEY (user_id, company_id) REFERENCES users (id, company_id) ON DELETE CASCADE,
    FOREIGN KEY (store_id, company_id) REFERENCES stores (id, company_id) ON DELETE CASCADE
);

CREATE TABLE am_companies (
    user_id    text NOT NULL REFERENCES users ON DELETE CASCADE,
    company_id text NOT NULL REFERENCES companies ON DELETE CASCADE,
    PRIMARY KEY (user_id, company_id)
);

CREATE TABLE am_stores (
    user_id    text NOT NULL REFERENCES users ON DELETE CASCADE,
    company_id text NOT NULL,
    store_id   text NOT NULL,
    PRIMARY KEY (user_id, store_id),
    FOREIGN KEY (store_id, company_id) REFERENCES stores (id, company_id) ON DELETE CASCADE
);

CREATE INDEX ON stores (company_id);
CREATE INDEX ON robots (store_id, company_id);
CREATE INDEX ON robots (company_id);
CREATE INDEX ON users (company_id);
CREATE INDEX ON user_stores (store_id, company_id);
CREATE INDEX ON am_companies (company_id);
CREATE INDEX ON am_stores (store_id, company_id);

-- The application sets both settings for one transaction. When they are unset, nothing is visible.
CREATE FUNCTION company_is_visible(company text) RETURNS boolean LANGUAGE sql STABLE AS $$
    SELECT coalesce(current_setting('app.all_companies', true) = 'true', false)
        OR coalesce(company = ANY (string_to_array(current_setting('app.company_ids', true), E'\x1f')), false)
$$;

ALTER TABLE companies ENABLE ROW LEVEL SECURITY;
ALTER TABLE stores ENABLE ROW LEVEL SECURITY;
ALTER TABLE robots ENABLE ROW LEVEL SECURITY;
ALTER TABLE users ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_stores ENABLE ROW LEVEL SECURITY;
ALTER TABLE am_companies ENABLE ROW LEVEL SECURITY;
ALTER TABLE am_stores ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant ON companies USING (company_is_visible(id));
CREATE POLICY tenant ON stores USING (company_is_visible(company_id));
CREATE POLICY tenant ON robots USING (company_is_visible(company_id));
CREATE POLICY tenant ON users USING (company_is_visible(company_id));
CREATE POLICY tenant ON user_stores USING (company_is_visible(company_id));
CREATE POLICY tenant ON am_companies USING (company_is_visible(company_id));
CREATE POLICY tenant ON am_stores USING (company_is_visible(company_id));

-- The caller has to be loaded before the companies are known. This function runs as the owner and
-- returns the details of one user only.
CREATE FUNCTION load_principal(wanted text)
    RETURNS TABLE (
        role text,
        company_id text,
        active boolean,
        assigned_company_ids text[],
        assigned_store_ids text[],
        assigned_store_company_ids text[])
    LANGUAGE sql STABLE SECURITY DEFINER SET search_path = public AS $$
    SELECT u.role,
           u.company_id,
           u.active,
           ARRAY(SELECT c.company_id FROM am_companies c WHERE c.user_id = u.id),
           ARRAY(SELECT s.store_id FROM am_stores s WHERE s.user_id = u.id
                 UNION SELECT s.store_id FROM user_stores s WHERE s.user_id = u.id),
           ARRAY(SELECT s.company_id FROM am_stores s WHERE s.user_id = u.id
                 UNION SELECT s.company_id FROM user_stores s WHERE s.user_id = u.id)
    FROM users u
    WHERE u.id = wanted
$$;
REVOKE ALL ON FUNCTION load_principal(text) FROM PUBLIC;
