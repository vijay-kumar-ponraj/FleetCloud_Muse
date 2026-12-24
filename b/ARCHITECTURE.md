# Task B: Fleet health

> [!NOTE]
> Nothing is built yet. This is the planned design. See the [system architecture](../ARCHITECTURE.md) for the wider picture.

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

Each robot may publish only under its own identity, which its IoT policy enforces. The consumer reads heartbeats in batches, keeps the latest one for each robot and writes them with one bulk upsert. The last seen time is the time the server received the heartbeat, and it never moves backwards. Locally, `POST /api/v1/heartbeats` stands in for IoT Core and the queue.

## Finding offline robots

A robot is offline when the service has received no heartbeat from it for 60 seconds. The `offline_at` time is 60 seconds after the last heartbeat, and the next heartbeat sets `online_at`.

The detector runs every 5 seconds and holds a database advisory lock, so only one instance does the work. If the oldest message in the queue is more than 30 seconds old, the detector pauses and pages the team. This avoids false alerts when the delay is in the cloud.

## Alerting

The alert goes to the account manager of the store at the `offline_at` time. Two rules limit alerts.

- Flapping incidents are grouped together when the robot was back online for less than 10 minutes between them, and each group gets at most one alert.
- No alert is sent when `offline_at` falls inside a maintenance window, but an alert is sent at the end of the window if the robot is still offline.

The detector saves each alert as a row before anything is sent. The alert sender then delivers the saved rows, so a failed delivery can be retried. A retry after a partial failure could send the same email twice. Locally, the sender only writes a log entry.

## Keeping the status page live

The status page asks `GET /api/v1/fleet/status` for one page of robots every 5 seconds. With 300 viewers this is about 60 requests a second, which needs no push channel.

Every path below starts with `/api/v1`, and the [API design](../ARCHITECTURE.md#api-design) covers errors, validation and paging.

| Method and path | Purpose |
| --- | --- |
| `POST /heartbeats` | Local heartbeat intake |
| `GET /fleet/status` | Current state of robots |
| `GET /incidents` | Offline history |
| `GET`, `POST`, `DELETE /maintenance-windows` | Planned maintenance |

## Replay command

The `replay` command applies the same rules to the files in `/data/data-b`, using an `IncidentDetector` class that takes a clock.

1. Each timestamp is converted to UTC, using the store time zone when it has no offset.
2. Duplicate heartbeats are dropped, and the rest are sorted for each robot.
3. A gap of more than 60 seconds creates an incident.
4. The replay ends at the latest timestamp in the file, and a robot silent for more than 60 seconds then has an open incident.
5. The flapping and maintenance rules decide which incidents raise an alert.
6. A robot that never sent a heartbeat gets no incident.

The output is sorted by time and then by robot id, with times in whole seconds. Java time zone support handles daylight saving, and a maintenance window may cross midnight.

## Schema

The schema belongs in `b/db/schema.sql`.

| Table | Columns | Rules |
| --- | --- | --- |
| `stores` | Adds time zone, account manager id | Extends the existing table |
| `maintenance_windows` | Store id, local start, local end | Store local time |
| `robot_status` | Robot id, last seen, battery, state | One row for each robot |
| `incidents` | Robot id, offline at, online at | One open incident for each robot |
| `alerts` | Incident id, recipient, time, sent time | One alert for each incident |

A nightly job deletes incidents older than one year.
