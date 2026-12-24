# FleetCloud_Muse

This repository is a take home exercise for Muse Gr.

> [!NOTE]
> Nothing is built yet. The repository holds only the design and an empty project skeleton, so no command runs and nothing has been tested.

## Current status

| Item | Status |
| --- | --- |
| Design | Written |
| Folder skeleton | Created |
| Build and Docker files | Not started |
| Task A, permissions | Not started |
| Task B, fleet health | Not started |
| Task C, releases | Not started |

The next step is to add the Gradle build, the compose services and the command dispatch.

## How to run

> [!IMPORTANT]
> These steps are planned. The files they need do not exist yet, so none of them works today.

### Prerequisites

- You need Docker with Docker Compose version 2 to run the project.
- You also need JDK 25 to run the tests outside Docker.

### Mounting the data

The data pack is not committed. Copy its three folders into a `data` folder at the top of the repository, and Compose will mount that folder at `/data`.

```text
data/
├── data-a/
├── data-b/
└── data-c/
```

### Starting the service

```bash
docker compose up --build
```

### Commands for task A

```bash
docker compose run --rm app a check <user_id> <read|write> <company|store|robot|user> <id>
docker compose run --rm app a visible <user_id> robot
```

The first command prints `allow` or `deny`. The second prints the ids of the robots that the user can see, sorted, with one on each line.

### Commands for task B

```bash
docker compose run --rm app b replay
```

This command prints the incidents and alerts as JSON, with times in UTC.

### Commands for task C

```bash
docker compose run --rm app c diff <old> <new>
docker compose run --rm app c plan <start time, UTC>
```

The first command prints the files to add, change and remove. The second prints the rollout waves and their start times.

### Running the tests

```bash
./gradlew test
```

Docker must be running, because the integration tests start a PostgreSQL container.

## Design

The [architecture document](ARCHITECTURE.md) describes the whole system and the decisions behind it. It links to the design of each task.
