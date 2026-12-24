-- Fleet health. Runs after the task A schema, whose company_is_visible function it uses.
ALTER TABLE stores ADD COLUMN account_manager_id text REFERENCES users;
ALTER TABLE robots ADD COLUMN time_zone text NOT NULL DEFAULT 'UTC';
-- Lets the tables below point at a robot together with its company.
ALTER TABLE robots ADD UNIQUE (id, company_id);

-- Times in the local time of the store. A window whose end is before its start crosses midnight.
CREATE TABLE maintenance_windows (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id    text NOT NULL,
    company_id  text NOT NULL,
    local_start time NOT NULL,
    local_end   time NOT NULL,
    CHECK (local_start <> local_end),
    FOREIGN KEY (store_id, company_id) REFERENCES stores (id, company_id) ON DELETE CASCADE
);

-- The latest state of each robot. Raw heartbeats are not stored here.
CREATE TABLE robot_status (
    robot_id   text PRIMARY KEY,
    company_id text NOT NULL,
    last_seen  timestamptz NOT NULL,
    battery    smallint NOT NULL CHECK (battery BETWEEN 0 AND 100),
    state      text NOT NULL,
    FOREIGN KEY (robot_id, company_id) REFERENCES robots (id, company_id) ON DELETE CASCADE
);

CREATE TABLE incidents (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    robot_id   text NOT NULL,
    company_id text NOT NULL,
    offline_at timestamptz NOT NULL,
    online_at  timestamptz,
    UNIQUE (robot_id, offline_at),
    UNIQUE (id, company_id),
    CHECK (online_at > offline_at),
    FOREIGN KEY (robot_id, company_id) REFERENCES robots (id, company_id) ON DELETE CASCADE
);

-- An alert is saved before it is sent. sent_at stays empty until the delivery succeeds.
CREATE TABLE alerts (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    incident_id  bigint NOT NULL UNIQUE,
    company_id   text NOT NULL,
    recipient_id text NOT NULL REFERENCES users,
    alert_at     timestamptz NOT NULL,
    sent_at      timestamptz,
    FOREIGN KEY (incident_id, company_id) REFERENCES incidents (id, company_id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX one_open_incident ON incidents (robot_id) WHERE online_at IS NULL;
CREATE INDEX ON stores (account_manager_id);
CREATE INDEX ON maintenance_windows (store_id, company_id);
CREATE INDEX ON robot_status (company_id);
-- For the offline detector, which looks for robots that have been silent too long.
CREATE INDEX ON robot_status (last_seen);
CREATE INDEX ON incidents (company_id, offline_at);
CREATE INDEX ON incidents (offline_at);
CREATE INDEX ON alerts (alert_at) WHERE sent_at IS NULL;

ALTER TABLE maintenance_windows ENABLE ROW LEVEL SECURITY;
ALTER TABLE robot_status ENABLE ROW LEVEL SECURITY;
ALTER TABLE incidents ENABLE ROW LEVEL SECURITY;
ALTER TABLE alerts ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant ON maintenance_windows USING (company_is_visible(company_id));
CREATE POLICY tenant ON robot_status USING (company_is_visible(company_id));
CREATE POLICY tenant ON incidents USING (company_is_visible(company_id));
CREATE POLICY tenant ON alerts USING (company_is_visible(company_id));
