# Fleet cloud architecture

> [!NOTE]
> This document describes the design. Task A is implemented, and tasks B and C are not.

## Table of contents

- [What the system does](#what-the-system-does)
- [Task designs](#task-designs)
- [System on AWS](#system-on-aws)
- [Local system](#local-system)
- [Folders and modules](#folders-and-modules)
- [Project decisions](#project-decisions)
- [API design](#api-design)
- [Assumptions](#assumptions)
- [Open questions](#open-questions)
- [Risks](#risks)

## What the system does

This is the cloud service behind a fleet of robots that move through shops and photograph their shelves. Many customer companies share the service, and each company owns several stores with robots in them. The service has three jobs.

1. It decides whether a person may read or change a company, a store, a robot or a user, so that no customer can reach the data of another.
2. It tracks which robots are online and sends one alert to the responsible account manager when a robot goes silent.
3. It plans how new maps and software reach the robots over weak store networks.

## Task designs

| Task | Design | Module |
| --- | --- | --- |
| A | [Permissions](a/ARCHITECTURE.md) | `permissions` |
| B | [Fleet health](b/ARCHITECTURE.md) | `fleet-health` |
| C | [Releases](c/ARCHITECTURE.md) | `releases` |

## System on AWS

The system is designed for one AWS region and a team of three engineers, so it favours managed services.

```mermaid
flowchart LR
  user["Web app"]
  robot["Robot with X.509 certificate"]
  ci["Release build"]

  subgraph aws["One AWS region"]
    cognito["Cognito"]
    alb["Application Load Balancer"]
    service["Spring Boot on ECS Fargate"]
    db[("Aurora PostgreSQL")]
    iot["IoT Core rule"]
    queue["SQS queue"]
    firehose["Firehose"]
    raw[("S3 raw heartbeats")]
    ses["SES email"]
    jobs["IoT Jobs"]
    files[("S3 release files")]
    cdn["CloudFront"]
    kms["KMS signing key"]
  end

  user -->|"login"| cognito
  user -->|"HTTPS with token"| alb
  alb --> service
  service --> db
  robot -->|"heartbeats over MQTT"| iot
  iot --> queue
  queue --> service
  iot --> firehose
  firehose --> raw
  service -->|"alerts"| ses
  service -->|"rollout jobs"| jobs
  jobs <-->|"job and status"| robot
  ci -->|"files"| files
  ci -->|"sign manifest"| kms
  files --> cdn
  cdn -->|"range requests"| robot
```

The diagram shows the service as one box. It runs the API, the heartbeat consumer, the offline detector, the alert sender and the rollout service.

## Local system

The local setup uses two containers. It needs no AWS account, no secrets and no paid service.

```mermaid
flowchart LR
  shell["Developer shell"]
  data[("Local data folder")]
  schema["Schema files"]

  subgraph compose["Docker Compose"]
    app["app container"]
    db[("db container with PostgreSQL")]
  end

  shell -->|"run one command"| app
  shell -->|"HTTP requests"| app
  data -->|"read only mount at /data"| app
  schema -->|"run on first start"| db
  app --> db
```

With arguments, the `app` container runs one command, prints the answer and exits without starting a web server. Without arguments, it serves the HTTP API. In command mode the startup banner is off and logs go to standard error, so standard output holds only the answer. A command exits with status 0 on success and 2 for an unknown command or wrong arguments. The command arguments are not read as Spring settings, so they cannot change the configuration.

The database keeps its files in memory, so every new database container starts empty and runs the current schema files. All data comes from `/data`, so nothing of value is lost. A named volume was rejected because an old schema would survive a change to the schema files.

The API port is published only on the local machine, because the local API has no real login. Publishing it on every network interface was rejected because other machines could then reach it.

## Folders and modules

```text
.
├── common/          module common
├── a/               module permissions
│   ├── db/          schema for task A
│   └── ARCHITECTURE.md
├── b/               module fleet-health
│   ├── db/          schema for task B
│   └── ARCHITECTURE.md
├── c/               module releases
│   ├── db/          schema for task C
│   └── ARCHITECTURE.md
├── app/             module app
├── ARCHITECTURE.md
└── README.md
```

The brief fixes the folder names `a`, `b` and `c`. The modules have descriptive names. The command arguments stay `a`, `b` and `c`.

| Folder | Module | Java package | Holds |
| --- | --- | --- | --- |
| `common/` | `common` | `fleet.common` | Shared entities and interfaces |
| `a/` | `permissions` | `fleet.permissions` | Permissions and users |
| `b/` | `fleet-health` | `fleet.health` | Heartbeats, incidents and alerts |
| `c/` | `releases` | `fleet.releases` | Release differences and rollouts |
| `app/` | `app` | `fleet.app` | Application start and command dispatch |

The `common` module holds the company, store and robot entities, the JSON reading code, the command interface and a small access check interface. Each task module is split into `domain`, `persistence`, `service`, `web` and `cli` packages. The `domain` package is plain Java with no Spring dependency.

```mermaid
flowchart TD
  app["app"] --> permissions["permissions"]
  app --> health["fleet-health"]
  app --> releases["releases"]
  app --> common["common"]
  permissions --> common
  health --> common
  releases --> common
```

An arrow means that the first module depends on the second. The following rules apply.

- The `common` module depends on no other module in the project.
- Each task module depends only on `common`, and never on another task module.
- The `app` module depends on every other module and connects them.
- When `fleet-health` or `releases` must check access, it uses the interface in `common`, which `permissions` implements.

## Project decisions

### Java 25

The project uses Java 25 because it is a current long term support release. Java 21 was rejected because a new project would start one long term support release behind.

### Spring Boot 4

Spring Boot 4 provides the web server, security, transactions and configuration, and it is the current major line. Spring Boot 3 was rejected because a new project on it would soon need a major upgrade.

### Hibernate 7

Hibernate 7 is the persistence layer that comes with Spring Boot 4, and it supports filters that limit queries to a tenant. Hand written SQL through JDBC was rejected because every query would have to repeat the tenant condition.

### PostgreSQL

PostgreSQL is the database that the target environment already uses, through Aurora, and it offers row-level security. DynamoDB was rejected because the data is relational and the permission rules join users, companies, stores and robots.

### Tenant isolation

Two layers protect tenant data. A Hibernate filter limits entity queries to the companies that the caller may access. PostgreSQL row-level security enforces the same company boundary inside the database, so a missed filter or a native query still cannot cross it. The exact rules, such as which stores a person may see, stay in the application.

Using only the Hibernate filter was rejected because one mistake in the code would expose another customer. A separate schema for each company was rejected because staff work across companies and 300 schemas would make migrations slow. The [permissions design](a/ARCHITECTURE.md) has the details.

The filter is defined on the shared entities, and it also applies to lookups by id. Each robot row carries the company of its store, so the company rule needs no join. Deriving the company through the store on every query was rejected because it makes each tenant rule more complex. A caller with no companies is matched against a blank id, which no company may have, so that caller sees nothing.

### Data file format

Field names in the data files are read in snake case, as in the required output, and unknown fields are ignored. Rejecting unknown fields was not chosen because an extra field in the data should not stop a command.

### Permission cache of 30 seconds

Each instance caches the role and assignments of a user for 30 seconds. This removes most database lookups at 2,000 requests a second, and a change still takes effect well within the required 60 seconds. A shared cache such as ElastiCache was rejected because it adds a service to run and a second way for access data to become stale.

### Heartbeat storage

Aurora keeps only the latest status of each robot, along with incidents and alerts. Raw heartbeats go to S3 and expire after 7 days. Storing every heartbeat in Aurora was rejected because 10,000 robots produce about 86 million rows a day. The [fleet health design](b/ARCHITECTURE.md) has the details.

### No frontend

The project has no web pages. The system offers an HTTP API and commands, and the API is enough for a web app to use. A status page inside this project was rejected because it would add a second thing to build and run without changing how the service works.

## API design

These decisions apply to every HTTP endpoint in the system.

### Versioning

Endpoints sit under `/api/v1`, so a breaking change can be offered as a new version while clients move over. The local `/dev/login` endpoint is outside the versioned API. A version header was rejected because it is harder to see in logs and to route at the load balancer.

### Requests and responses

Resources are named with plural nouns. Requests and responses are records with snake case field names, which matches the command output, and timestamps are in UTC. Input is validated at the edge, and unknown fields are rejected so that a mistyped field is not silently ignored. Returning entities directly was rejected because it ties clients to the database model and can leak fields.

### Errors

Every error uses the Problem Details format of RFC 9457. All custom exceptions extend `FleetCloudException` and carry an error kind, and one handler turns the kind into a status. A handler for each exception was rejected because a new exception could then be forgotten and answered with status 500. One controller advice produces it, and the security handlers use the same form for authentication and access failures. A custom error format was rejected because clients would have to learn it and Spring already supports the standard.

### Lists

List endpoints use a cursor and a limit, sorted by id, with a default of 50 records and a maximum of 200. A response holds the records in `items` and the position of the next page in `next_cursor`, which is null on the last page. The cursor is an opaque token that works only on the list that issued it, so clients cannot depend on its content and it can change later. Using the last id as the cursor was rejected for that reason. The fleet status list can also be narrowed by company or store. Returning whole lists was rejected because there are 10,000 robots. Page numbers were rejected because records can be skipped or repeated while the data changes.

## Assumptions

- The three task schemas share one database. The task A script creates the given tables first, and the other scripts only add to them.
- The task A commands load their data into the database, while the task B and task C commands work in memory. This keeps ids from different data sets apart.
- The web app belongs to another team or a later phase.

## Open questions

- Which claim of a Cognito token holds our user id? The current design uses the subject.
- Should a company user be able to read their company record or their own user record? The current design denies both.
- Does the replay end at the latest timestamp or at the last line of the heartbeat file? The current design uses the latest timestamp.
- Should an account manager see the live status of all robots or only of assigned ones?

## Risks

- A Hibernate filter does not apply to native queries or bulk statements, so row-level security is the only protection for them.
- Loading a user for a permission check happens before the company setting exists, so that lookup needs a narrow way through row-level security.
- Robot clocks may be wrong, which would distort the replay results.
