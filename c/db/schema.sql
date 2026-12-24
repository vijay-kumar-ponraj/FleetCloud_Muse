-- Releases and rollouts. Runs after the task A and task B schemas.
-- Releases and rollouts belong to no company. company_is_visible(NULL) lets only an admin see them.
CREATE TABLE releases (
    id         text PRIMARY KEY CHECK (id <> ''),
    file_count integer NOT NULL
);

CREATE TABLE release_files (
    release_id text NOT NULL REFERENCES releases ON DELETE CASCADE,
    path       text NOT NULL,
    size       bigint NOT NULL CHECK (size >= 0),
    sha256     text NOT NULL,
    PRIMARY KEY (release_id, path)
);

CREATE TABLE robot_releases (
    robot_id   text PRIMARY KEY,
    company_id text NOT NULL,
    time_zone  text NOT NULL,
    release_id text NOT NULL REFERENCES releases,
    FOREIGN KEY (robot_id, company_id) REFERENCES robots (id, company_id) ON DELETE CASCADE
);

CREATE TABLE rollouts (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    release_id text NOT NULL REFERENCES releases,
    status     text NOT NULL CHECK (status IN ('RUNNING', 'STOPPED', 'COMPLETED')),
    start_at   timestamptz NOT NULL
);

CREATE TABLE rollout_robots (
    rollout_id bigint NOT NULL REFERENCES rollouts ON DELETE CASCADE,
    robot_id   text NOT NULL,
    company_id text NOT NULL,
    wave       integer NOT NULL,
    status     text NOT NULL CHECK (status IN ('PENDING', 'SUCCEEDED', 'FAILED')),
    error      text,
    PRIMARY KEY (rollout_id, robot_id),
    FOREIGN KEY (robot_id, company_id) REFERENCES robots (id, company_id) ON DELETE CASCADE
);

-- Only one rollout runs at a time, even when two are created at once.
CREATE UNIQUE INDEX one_running_rollout ON rollouts (status) WHERE status = 'RUNNING';
CREATE INDEX ON release_files (release_id, sha256);
CREATE INDEX ON robot_releases (release_id);
CREATE INDEX ON rollout_robots (robot_id);

ALTER TABLE releases ENABLE ROW LEVEL SECURITY;
ALTER TABLE release_files ENABLE ROW LEVEL SECURITY;
ALTER TABLE robot_releases ENABLE ROW LEVEL SECURITY;
ALTER TABLE rollouts ENABLE ROW LEVEL SECURITY;
ALTER TABLE rollout_robots ENABLE ROW LEVEL SECURITY;

CREATE POLICY staff ON releases USING (company_is_visible(NULL));
CREATE POLICY staff ON release_files USING (company_is_visible(NULL));
CREATE POLICY staff ON rollouts USING (company_is_visible(NULL));
CREATE POLICY tenant ON robot_releases USING (company_is_visible(company_id));
CREATE POLICY tenant ON rollout_robots USING (company_is_visible(company_id));
