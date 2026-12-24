# Task B: Fleet health

See the [system architecture](../ARCHITECTURE.md). The schema and the `replay` command are built. The live flow below is a design.

## Flow on AWS

```mermaid
flowchart LR
  robot["Robot with X.509 certificate"] -->|"MQTT, Basic Ingest"| rule["IoT Core rule"]
  rule --> queue["SQS queue"]
  queue --> consumer["Consumer on Fargate"]
  rule --> firehose["Firehose"]
  firehose --> raw[("S3, expires after 7 days")]
  consumer --> db[("Aurora PostgreSQL")]
  detector["Offline detector"] --> db
  sender["Alert sender"] --> db
  sender --> ses["SES email"]
  page["Status page"] -->|"poll every 5 seconds"| api["API"]
  api --> db
```

## Getting heartbeats in

Each robot may publish only under its own identity, which its IoT policy enforces. The consumer reads heartbeats in batches, keeps the latest one for each robot and writes them with one bulk upsert. The last seen time is the time the server received the heartbeat, and it never moves backwards. The rule also sends every message to Firehose, which gathers them into larger files in S3 and keeps them for 7 days. A direct write from the rule to S3 was rejected because it makes one object for each heartbeat, about 86 million a day. The archive does not depend on the consumer, so a slow or broken consumer loses no raw data.

## Finding offline robots

A robot is offline when the service has received no heartbeat from it for 60 seconds. The `offline_at` time is 60 seconds after the last heartbeat, and the next heartbeat sets `online_at`.

The detector runs every 5 seconds and holds a database advisory lock, so only one instance does the work. If the oldest message in the queue is more than 30 seconds old, the detector pauses and pages the team. This avoids false alerts when the delay is in the cloud.

## Alerting

The alert goes to the account manager of the store at the `offline_at` time. Two rules limit alerts.

- Flapping incidents are grouped together when the robot was back online for less than 10 minutes between them, and each group gets at most one alert.
- No alert is sent when `offline_at` falls inside a maintenance window, but an alert is sent at the end of the window if the robot is still offline.

The detector saves each alert as a row before anything is sent. The alert sender then delivers the saved rows, so a failed delivery can be retried. A retry after a partial failure could send the same email twice. A local sender would only write a log entry. It is not built.

## Keeping the status page live

The status page asks `GET /api/v1/fleet/status` for one page of robots every 5 seconds. With 300 viewers this is about 60 requests a second, which needs no push channel.

These endpoints are not built. Every path below starts with `/api/v1`, and the [API design](../ARCHITECTURE.md#api-design) covers errors, validation and paging.

| Method and path | Purpose |
| --- | --- |
| `POST /heartbeats` | Heartbeat intake for local use, in place of IoT Core and the queue |
| `GET /fleet/status` | Current state of robots |
| `GET /incidents` | Offline history |
| `GET`, `POST`, `DELETE /maintenance-windows` | Planned maintenance |

## Validation limits

The data files of the replay follow the [shared limits](../ARCHITECTURE.md#validation-limits) and these.

| Value | Limit | Reason |
| --- | --- | --- |
| Battery | 0 to 100 | A percentage |
| State | 1 to 32 characters | The states of the data are single words |
| Maintenance windows of a store | 0 to 24, and each starts and ends at different times | Far more than one day needs |

The number of heartbeats in a file is not capped, because the replay needs all of them.

## Replay command

The `replay` command applies the rules to the files in `/data/data-b` in memory, without the database. The rules are plain Java in the `domain` package, so the live detector can use the same classes. The detector takes the instant up to which silence counts, which is the latest heartbeat in a replay and the clock in the live service.

1. Both reference files and every heartbeat are checked first. A missing field, a duplicate id or a reference to an unknown store or robot stops the command with the file and the problem.
2. Each heartbeat time is converted to UTC in the time zone of its robot. Duplicates are dropped, and late heartbeats are sorted into place.
3. A gap of more than 60 seconds creates an incident. A gap of exactly 60 seconds does not.
4. A robot silent for more than 60 seconds at the latest heartbeat in the file has an open incident.
5. A robot that never sent a heartbeat gets no incident.
6. Incidents and alerts are sorted by time and then by robot id.

### Alert decisions

| Decision | Reason | Rejected alternative |
| --- | --- | --- |
| Time online between two outages runs from `online_at` to the next `offline_at` | It matches how online and offline are defined | Measuring from the last heartbeat, which counts silent time as offline twice |
| Outages less than 10 minutes apart form one chain with at most one alert | A flickering network then alerts once, however long it flickers | Comparing only with the previous outage, which alerts again on the third |
| A group that maintenance kept quiet can still alert for a later outage | No alert has gone out for it yet | Marking the group as handled, which could hide a real failure |
| The start of a maintenance window belongs to it and the end does not | Two windows that touch leave no gap and do not overlap | Including both ends |
| An alert held past the end of the data is not reported | The robot may return before the window ends | Reporting an alert that has not happened |

### Time decisions

The data gives a time zone for each robot and none for a store. A maintenance window is therefore read in the zone of the robot, which stands in its store. Windows repeat every day and may cross midnight.

Heartbeat times have no offset. A time that the clocks skip is moved forward. A time that happens twice is read as the one nearest to the previous heartbeat of that robot, in the order of the file. Always taking the earlier one was rejected because it turns the repeated hour into a false outage.

## Schema

The schema is in [`db/schema.sql`](db/schema.sql). It runs after the task A schema.

| Table | Columns | Rules |
| --- | --- | --- |
| `stores` | Adds account manager id | Extends the existing table |
| `robots` | Adds time zone | Extends the existing table |
| `maintenance_windows` | Store id, local start, local end | Store local time |
| `robot_status` | Robot id, last seen, battery, state | One row for each robot |
| `incidents` | Robot id, offline at, online at | One open incident for each robot |
| `alerts` | Incident id, recipient, alert time, sent time | One alert for each incident |

### Keys

| Table | Primary key | Foreign keys | Unique |
| --- | --- | --- | --- |
| `stores` | `id` | `account_manager_id` to `users.id` | None |
| `robots` | `id` | None | `(id, company_id)` |
| `maintenance_windows` | `id` | `(store_id, company_id)` to `stores (id, company_id)` | None |
| `robot_status` | `robot_id` | `(robot_id, company_id)` to `robots (id, company_id)` | None |
| `incidents` | `id` | `(robot_id, company_id)` to `robots (id, company_id)` | `(robot_id, offline_at)`, `(id, company_id)`, `robot_id` while `online_at` is empty |
| `alerts` | `id` | `(incident_id, company_id)` to `incidents (id, company_id)`, `recipient_id` to `users.id` | `incident_id` |

For `stores` and `robots`, the table lists only the keys that this schema adds to the [task A keys](../a/ARCHITECTURE.md#keys).

Every new table carries the company id and has the same row level security as the task A tables. A composite foreign key stops a row from naming a robot or store of another company. Finding the company through a join in each policy was rejected because it is slower and harder to check.

A nightly job deletes incidents older than one year.
