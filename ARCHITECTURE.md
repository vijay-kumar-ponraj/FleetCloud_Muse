# Fleet cloud architecture

The service does three jobs for many customer companies, each with its own stores and robots. It decides who may read or change what, it tracks which robots are online and alerts when one goes silent, and it plans how new files reach the robots over weak store networks.

| Task | Design | Module |
| --- | --- | --- |
| A | [Permissions](a/ARCHITECTURE.md) | `permissions` |
| B | [Fleet health](b/ARCHITECTURE.md) | `fleet-health` |
| C | [Releases](c/ARCHITECTURE.md) | `releases` |

## System on AWS

The system runs in one AWS region and is run by three engineers, so it favours managed services.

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

The one service box runs the API, the heartbeat consumer, the offline detector, the alert sender and the rollout service.

## Local system

Two containers run the system without an AWS account, secrets or paid services.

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

With arguments, the `app` container runs one command and exits without a web server. Logs go to a [file](#logging), so standard output holds only the answer. Command arguments are not read as Spring settings. Without arguments, the container serves the HTTP API, on the local machine only because the local login is not real.

The database keeps its files in memory, so each new container runs the current schema files. All data comes from `/data`. A named volume was rejected because an old schema would survive a schema change.

## Modules

| Folder | Module | Java package | Holds |
| --- | --- | --- | --- |
| `common/` | `common` | `fleet.common` | Shared entities, data file checks and interfaces |
| `a/` | `permissions` | `fleet.permissions` | Permissions and users |
| `b/` | `fleet-health` | `fleet.health` | Heartbeats, incidents and alerts |
| `c/` | `releases` | `fleet.releases` | Release differences and rollouts |
| `app/` | `app` | `fleet.app` | Application start and command dispatch |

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

Task modules depend only on `common`, and `app` connects them. A task module that must check access uses the interface in `common`, which `permissions` implements. Modules split their code into `domain`, `persistence`, `service`, `web` and `cli` packages as they need them. The `domain` package is plain Java.

## Decisions

| Decision | Reason | Rejected alternative |
| --- | --- | --- |
| Java 25 | It is a current long term support release | Java 21, which starts a new project one release behind |
| Spring Boot 4 | It is the current major line for web, security and transactions | Spring Boot 3, which would soon need an upgrade |
| Hibernate 7 | It supports filters that limit queries to a tenant | Plain JDBC, where every query repeats the tenant condition |
| PostgreSQL | It is already in use through Aurora and has row-level security | DynamoDB, because the data and permission rules are relational |
| A Hibernate filter and row-level security | The database still holds the company boundary if a query misses the filter | The filter alone, where one mistake exposes a customer |
| One shared schema | Staff work across companies | A schema for each of 300 companies, which slows migrations |
| Each robot row carries its company id | Tenant rules need no join | Deriving the company through the store in every query |
| Permissions cached for 30 seconds in each instance | It removes most lookups at 2,000 requests a second and meets the 60 second limit | ElastiCache, which adds a service and another source of stale data |
| Only the latest robot status in Aurora, raw heartbeats in S3 for 7 days | 10,000 robots produce about 86 million heartbeats a day | Storing every heartbeat in Aurora |
| Unknown fields in data files are ignored | An extra field should not stop a command | Rejecting them |
| No frontend | The HTTP API is enough for a web app | A status page inside this project |

A caller with no companies is matched against a blank id, which no company may have, so that caller sees nothing.

## API design

| Topic | Decision | Rejected alternative |
| --- | --- | --- |
| Versioning | Endpoints sit under `/api/v1`, except the local `/dev/login` | A version header, which is harder to log and to route |
| Format | Plural resource names, snake case fields and UTC timestamps | Returning entities, which ties clients to the database |
| Input | Validated at the edge, and unknown fields are rejected | Ignoring a mistyped field |
| Strictness | A wrong type or a repeated field is rejected, in requests and data files | Converting it, which reads `7` as a success |
| Ids | Letters, digits, dots, underscores and hyphens, starting with a letter or digit | Any text, which breaks paths and `Location` headers |
| Errors | Problem Details of RFC 9457, also from the security handlers | A custom error format |
| Exceptions | All extend `FleetCloudException`, and one handler maps its error kind to a status | A handler for each exception, which is easy to forget |
| Paging | A cursor and a limit, sorted by id, 50 by default and 200 at most | Page numbers, which skip or repeat records as data changes |
| Cursor | An opaque token that works only on its own list | The last id, which clients would come to depend on |

A list response holds `items` and `next_cursor`, which is null on the last page.

## Logging

Every log line goes to `logs/application-logs.txt`, and errors also go to standard error. In Compose the file sits in the `logs` volume. Command answers and error messages do not change.

A line of the application reads `[PREFIX] message | name="value"`, with the request id and the caller in front. `FleetCloudLoggerStore` in `common` lists every line.

| Prefix | Covers |
| --- | --- |
| `HTTP.REQUEST` | One line for each request, with method, path, status and duration |
| `AUTH.`, `ACCESS.` | Local logins and refused requests |
| `REQUEST.` | Why a request was rejected or failed |
| `COMPANY.`, `STORE.`, `ROBOT.`, `USER.` | Changes and robot reports |
| `RELEASE.`, `ROLLOUT.` | Releases and the life of a rollout |
| `DATA.`, `COMMAND.` | Data loading and commands |

| Decision | Reason | Rejected alternative |
| --- | --- | --- |
| A change is logged after its commit | A change that is rolled back was not made | Logging inside the transaction |
| Values are quoted and kept on one line | A client cannot forge a line | Writing values as they arrive |
| A volume holds the file | The application user can write to it on every system | A folder of the host, which that user may not be able to write to |

The file is not rotated. On AWS the lines would go to standard error and from there to CloudWatch, which handles retention and counts by prefix.

## Validation limits

The brief gives the expected scale and no limits, so each limit below is set well above that scale. A request over a limit gets status 400, and a data file over a limit is refused.

| Value | Limit | Reason |
| --- | --- | --- |
| Request body | 16 MiB, else status 413 | Holds the largest release, and keeps one request from filling memory |
| Page size | 1 to 200, default 50 | A page stays small |
| Id | 1 to 64 characters of the id rule | Fits in a path and an index |
| Name | 1 to 200 characters | Room for a full company or store name |

A chunked body over the limit gets status 400, because it declares no length. The number of companies, stores, robots and users is not capped, because the business can outgrow the scale of the brief. The request rates of the brief are capacity targets, not limits for one client. Rate limiting belongs to API Gateway on AWS and is not built.

## Assumptions and open questions

- The task schemas share one database. The task A script creates the given tables, and the task B script adds to them.
- Task A commands load their data into the database. Task B and C commands work in memory, so ids from different data sets stay apart.
- The web app belongs to another team.
- The Cognito subject claim holds the user id. This needs confirmation.
- A company user cannot read their company record or their own user record. This needs confirmation.
- It is open whether an account manager sees the live status of all robots or only of assigned ones.

## Risks

- A Hibernate filter does not apply to native queries or bulk statements, so row-level security is their only protection.
- A permission check loads the user before the company setting exists, through one narrow database function.
- Wrong robot clocks would distort the replay.
