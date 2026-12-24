# FleetCloud_Muse

The cloud service for a fleet of robots that photograph shop shelves. It covers permissions (task A), fleet health (task B) and releases (task C).

## Status

| Task | Done | Not done |
| --- | --- | --- |
| A, permissions | Design, schema, `check` and `visible` | HTTP API, login and AWS setup with Cognito |
| B, fleet health | Design, schema and `replay` | Live heartbeat intake, detector, alert sending and status API |
| C, releases | Design, `diff`, `plan`, and the download window and stop rules | Rollout service, its schema, robot software, file storage, signing and IoT Jobs |

The application serves no HTTP API, because the brief lists no endpoint as a deliverable. Nothing is deployed to AWS, and no load test has been run.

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

`check` prints `allow` or `deny`. `visible` prints the robot ids that the user can see, sorted. Both reload the data of `data-a` into the database.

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

### Logs

Logs are written to a file in the `logs` volume, not to the console. Errors appear in both.

```bash
docker compose exec app tail -f logs/application-logs.txt
docker compose exec app grep 'DATA\.' logs/application-logs.txt
```

The `exec` commands need the `app` container to be running. See the [log prefixes](ARCHITECTURE.md#logging).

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

## Why SpringBoot and Hibernates?
I generally avoid introducing technology unless there is a clear need for it. At the same time, I believe in being proactive when the future requirements are already evident.

Although the current deliverable is a CLI application, the problem statement explicitly describes a larger cloud service involving HTTP APIs, authorization, fleet monitoring and release management. A significant part of Task C would also benefit from REST APIs for managing releases, initiating rollouts, tracking progress and handling failures.

Given these known requirements, I felt adopting Spring Boot upfront was a reasonable architectural decision. It provides dependency injection, transaction management, configuration management and a straightforward path towards exposing REST APIs without significant restructuring later.

Similarly, Hibernate simplifies relational persistence and dynamic authorization queries in Task A, while I retain JDBC for operations where direct SQL is more appropriate.

I acknowledge the additional startup time and memory footprint, but I consider that an acceptable trade-off for development productivity, maintainability and extensibility. If this were a permanent CLI app, I would have gone without springboot.

## What I would do next

1. Build the live part of task B: heartbeat intake, the detector, alert sending and the status API.
2. Build the HTTP API with Cognito login, on the permission rules that exist.
3. Run load tests for 2,000 API requests a second and 1,000 heartbeats a second.
4. Describe the AWS resources as code.
5. Build the rollout service, serve release files from S3 and CloudFront with signed manifests, and send jobs through IoT Jobs.

