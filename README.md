# FleetCloud_Muse

The cloud service for a fleet of robots that photograph shop shelves. It covers permissions (task A), fleet health (task B) and releases (task C).

## Status

| Task | Done | Not done |
| --- | --- | --- |
| A, permissions | Design, schema, `check`, `visible` and an HTTP API with a local login | AWS setup with Cognito |
| B, fleet health | Design, schema and `replay` | Live heartbeat intake, detector, alert sending and status API |
| C, releases | Design, `diff`, `plan`, schema and a rollout API with the download window and stop rule | Robot software, file storage, signing and IoT Jobs |

Nothing is deployed to AWS, and no load test has been run.

## What I would do next

1. Build the live part of task B: heartbeat intake, the detector, alert sending and the status API.
2. Run load tests for 2,000 API requests a second and 1,000 heartbeats a second.
3. Describe the AWS resources as code and connect Cognito.
4. Serve release files from S3 and CloudFront with signed manifests, and send jobs through IoT Jobs.

## Run

You need Docker with Docker Compose version 2 or later. You do not need Java, secrets or paid services.

```bash
git clone https://github.com/vijay-kumar-ponraj/FleetCloud_Muse.git
cd FleetCloud_Muse
```

Copy the folders `data-a`, `data-b` and `data-c` of the data pack into a `data` folder here. Compose mounts it read only at `/data`.

```bash
docker compose up --build -d
```

Every command prints its answer to standard output. Run the line above first, and again after a code change, so that no build log mixes with an answer. A command checks its data files first. It exits with status 1 for bad data and 2 for an unknown command or wrong arguments.

### Task A

```bash
docker compose run --rm app a check <user_id> <read|write> <company|store|robot|user> <id>
docker compose run --rm app a visible <user_id> robot
```

`check` prints `allow` or `deny`. `visible` prints the robot ids that the user can see, sorted. Both reload the data of `data-a` into the database, which replaces changes made through the API.

### Task B

```bash
docker compose run --rm app b replay
```

Prints the incidents and alerts as JSON, with times in UTC. See the [replay rules](b/ARCHITECTURE.md#replay-command).

### Task C

```bash
docker compose run --rm app c diff r-41 r-42
docker compose run --rm app c plan 2026-05-02T12:00:00Z
```

`diff` prints the files to add, change and remove. `plan` prints the rollout waves and their UTC start times as JSON. See the [plan rules](c/ARCHITECTURE.md#plan-command).

### HTTP API

The API listens on `127.0.0.1:8080`. Load the data with any task A command, then ask for a token. This login exists for local use only.

```bash
curl -s -X POST http://localhost:8080/dev/login -H 'Content-Type: application/json' -d '{"user_id": "<user_id>"}'
curl -s 'http://localhost:8080/api/v1/robots?limit=10' -H 'Authorization: Bearer <token>'
```

For the next page, send `next_cursor` back as the `cursor` parameter until it is null. See the [permission endpoints](a/ARCHITECTURE.md#http-api) and the [rollout endpoints](c/ARCHITECTURE.md#http-api), which need an admin token. A rollout refuses a download with status 409 while the store is open.

### Logs

Logs are written to a file in the `logs` volume, not to the console. Errors appear in both.

```bash
docker compose exec app tail -f logs/application-logs.txt
docker compose exec app grep 'ROLLOUT\.' logs/application-logs.txt
```

The `exec` commands need the server to be running. See the [log prefixes](ARCHITECTURE.md#logging).

### Stop

```bash
docker compose down
```

Add `-v` to remove the log file too.

## Test

The tests need JDK 25 and a running Docker, because the database tests start PostgreSQL.

```bash
./gradlew clean test
```

The build fails when line or branch coverage is below 98 percent. The report is in `app/build/reports/jacoco/testCodeCoverageReport/html`.

## Design

Start with the [system architecture](ARCHITECTURE.md), then read the designs for [permissions](a/ARCHITECTURE.md), [fleet health](b/ARCHITECTURE.md) and [releases](c/ARCHITECTURE.md).
