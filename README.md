# FleetCloud_Muse

This repository is a take home exercise for Muse Gr.

> [!NOTE]
> Task A is implemented. Task B has its replay command and schema. Task C has its two commands and a design.

## Current status

| Item | Status |
| --- | --- |
| Design | Written |
| Folder skeleton | Created |
| Shared module `common` | Built and tested |
| Gradle build | Covers all modules |
| Command dispatch | Built and tested |
| Database setup | Task A and task B schemas |
| Docker files | Built and tried from a clean clone |
| Task A, permissions | Commands, schema and HTTP API done |
| Task B, fleet health | Replay command, schema and design done. The live service is not built |
| Task C, releases | `diff`, `plan` and design done. The rollout service is not built |

The next step for task B is the live service: heartbeat intake, the offline detector, alert sending and the status API.

## How to run

### Prerequisites

You need Git and Docker with Docker Compose version 2 or later. Docker must be running. You do not need Java, a password or a paid service.

### Get the code

```bash
git clone https://github.com/vijay-kumar-ponraj/FleetCloud_Muse.git
cd FleetCloud_Muse
```

### Add the data

The data pack is not committed. Copy its three folders into a `data` folder at the top of the repository. Compose mounts that folder at `/data`, and the application cannot change it.

```text
data/
├── data-a/
├── data-b/
└── data-c/
```

The service starts without the data pack. A task A command checks the data files before it changes anything. If a file is missing or does not fit the expected layout, the command prints the problem to standard error and exits with status 1.

### Build and start

```bash
docker compose up --build
```

This builds the image and starts the database and the application in the foreground. Press Control and C to stop them. To run them in the background instead, add the `-d` option.

```bash
docker compose up --build -d
```

The API listens on port 8080 of your own machine only.

### Check the services

```bash
docker compose ps
docker compose logs app
docker compose logs db
```

To open a database shell while the services run, use this command.

```bash
docker compose exec db psql -U postgres -d fleet
```

### Run a command

Every command has the following form. It starts a new container, prints the answer and removes the container.

```bash
docker compose run --rm app <task> <command>
```

Build the image with `docker compose up --build` before you run a command, and again after you change the code. If no image has been built, `docker compose run` builds it and writes the build log to standard output together with the answer.

A command exits with status 0 on success and 2 for an unknown command or wrong arguments. Compose writes its own progress messages to standard error.

### Task A commands

```bash
docker compose run --rm app a check <user_id> <read|write> <company|store|robot|user> <id>
docker compose run --rm app a visible <user_id> robot
```

The first command prints `allow` or `deny`. The second prints the ids of the robots that the user can see, sorted, with one on each line.

Both commands first replace the permission data in the database with the contents of `data/data-a`. Changes made through the API are therefore lost when you run either command.

### Try the HTTP API

Start the services, then run any task A command once, so that the database holds the data. Ask for a token with a user id from your data, and send it with each request. This login exists for local use only.

```bash
curl -s -X POST http://localhost:8080/dev/login -H 'Content-Type: application/json' -d '{"user_id": "<user_id>"}'
curl -s http://localhost:8080/api/v1/robots -H 'Authorization: Bearer <token>'
```

Lists return one page at a time. To read the next page, send the `next_cursor` value of the response back as the `cursor` parameter, until it is null.

```bash
curl -s 'http://localhost:8080/api/v1/robots?limit=10&cursor=<next_cursor>' -H 'Authorization: Bearer <token>'
```

The endpoints are listed in the [permissions design](a/ARCHITECTURE.md#http-api).

### Task B command

```bash
docker compose run --rm app b replay
```

This command reads `data/data-b` and prints the incidents and alerts as one line of JSON, with times in UTC. The [fleet health design](b/ARCHITECTURE.md#replay-command) lists the rules and the choices made where the rules leave room. It checks the files first, and on bad data prints the problem to standard error and exits with status 1.

### Task C commands

```bash
docker compose run --rm app c diff <old> <new>
docker compose run --rm app c plan <start time, UTC>
```

The first command prints the files to add, change and remove, such as `c diff r-41 r-42`. The second prints the rollout waves and their start times as one line of JSON. The start time is in UTC, such as `2026-05-02T12:00:00Z`. The [releases design](c/ARCHITECTURE.md#plan-command) lists the rules of the plan. Both commands check the data files first, and on bad data print the problem to standard error and exit with status 1.

### Stop and clean up

```bash
docker compose down
```

This removes the containers and the network. The database keeps its files in memory, so its contents are removed too.

### Run the tests

The tests run outside Docker. You need JDK 25, and Docker must be running because the database tests start a PostgreSQL container.

```bash
./gradlew test
```

If Gradle does not find JDK 25, set `JAVA_HOME` to its folder.

Every full test run also measures coverage with JaCoCo across all modules. The build fails when line coverage or branch coverage is below 98 percent. The report is written to `app/build/reports/jacoco/testCodeCoverageReport/html`. A run of selected tests with the `--tests` option is not checked.

## Design

The [architecture document](ARCHITECTURE.md) describes the whole system and the decisions behind it. It links to the design of each task.
