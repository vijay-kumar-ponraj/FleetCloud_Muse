# FleetCloud_Muse

This repository is a take home exercise for Muse Gr.

> [!NOTE]
> The build and the Docker setup are in place, but none of the task commands exists yet.

## Current status

| Item | Status |
| --- | --- |
| Design | Written |
| Folder skeleton | Created |
| Shared module `common` | Built and tested |
| Gradle build | Covers all modules |
| Command dispatch | Built and tested |
| Docker files | Built and tried from a clean clone |
| Task A, permissions | Not started |
| Task B, fleet health | Not started |
| Task C, releases | Not started |

The next step is task A.

## How to run

> [!IMPORTANT]
> Building, testing and starting the service work today. The task commands are planned.

### Prerequisites

- You need Docker with Docker Compose version 2 to run the project.
- You also need JDK 25 to run the tests outside Docker.

### Building without Docker

```bash
./gradlew build
java -jar app/build/libs/app.jar
```

The second command starts the server on port 8080. It needs JDK 25. With a task and a command as arguments, it runs that command and exits. No command exists yet, so any arguments give a list of the available commands and exit status 2.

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

The API listens on port 8080 of your own machine only. It has no endpoints yet, and the application does not connect to the database yet.

Run this before any task command. If no image has been built, `docker compose run` builds it and writes the build log to standard output together with the answer.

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

Docker must be running, because the integration tests start a PostgreSQL container. If Gradle does not find JDK 25, set `JAVA_HOME` to its folder.

## Design

The [architecture document](ARCHITECTURE.md) describes the whole system and the decisions behind it. It links to the design of each task.
