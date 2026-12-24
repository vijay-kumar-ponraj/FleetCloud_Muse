# Task C: Releases

See the [system architecture](../ARCHITECTURE.md). The `diff` and `plan` commands and the rollout service are built. The robot software, IoT Jobs, CloudFront and signing are a design.

## Flow on AWS

```mermaid
flowchart LR
  build["Release build"] -->|"files named by sha256"| store[("S3")]
  build -->|"sign"| manifest["Manifest signed with KMS"]
  manifest --> rollout["Rollout service"]
  rollout -->|"one job for each wave"| jobs["IoT Jobs"]
  jobs --> robot["Robot"]
  store --> cdn["CloudFront"]
  cdn -->|"HTTP range requests"| robot
  robot -->|"job status"| jobs
  jobs -->|"results"| rollout
```

## Delivery and safety

| Requirement | How it is met |
| --- | --- |
| Only changed files are sent | The service lists only content that the robot does not hold |
| Every file is verified | The robot checks the signature of the manifest and the sha256 of every file |
| A broken download resumes | The robot continues each file with an HTTP range request |
| A release goes out in waves | A wave starts only after every robot of the waves before it has reported |
| A rollout stops on failures | It stops when more than 5 percent of a wave and at least 2 robots fail |
| Downloads only while the store is closed | The service and the robot both check the window |

The robot stages the new files and switches in one step, so a failed update keeps the old release.

## Download window

A store is closed from 22:00 to 07:00 local time. The end belongs to the open hours.

- The service gives a robot its file list only inside the window, and checks again for every page. The response says when the window closes.
- The robot stops at that time and resumes the next night. It checks its own clock too, because a download link outlives the check.
- The plan counts only hours inside the window when it estimates when a wave ends.

Trusting the plan alone was rejected. A wave spans time zones, so some of its stores are open when it starts.

## Input limits

| Input | Rule | Reason |
| --- | --- | --- |
| File path | Relative, with no `.` or `..` part, backslash or control character | A release cannot write outside its folder on a robot |
| File size | 0 to 10 GB | The sizes of a release add up without overflow |
| Files of a release | 1 to 20,000 | The brief has about 5,000 |
| Release size | At most 20 GB | The brief has 2 GB, and a robot downloads about 40 GB in one night at 10 Mbps |
| File path length | 1 to 512 characters | Deeper than any map or software tree |
| Failure reason | At most 500 characters | A message, not a log |
| Start time | Between the years 1970 and 9999 | The planner and the database can work with it |

The API and the data files follow the same rules for paths and sizes. The API and `c plan` follow the same rule for start times. Cleaning a bad path on the robot was rejected, because the signed manifest would then differ from what is installed.

## Store uplink

A store has about 20 Mbps, shared with the shop. Each robot is limited to 10 Mbps, and the robots of a store download one at a time, in id order. A robot gets its files only when no earlier robot of its store is still waiting in the wave. A full release of 2 GB takes about 27 minutes for each robot, so a night has room for about 19 full downloads in one store. Letting all robots download together was rejected because they would take the whole uplink.

## Difference command

The `diff` command compares the file lists of two releases by path. It prints `add`, `change` or `remove` before each affected path and sorts the lines by path. A file has changed when its sha256 differs. A moved file appears as one `remove` and one `add`.

## Plan command

The `plan` command takes a start time in UTC and reads the files in `/data/data-c`. It checks them first, and on bad data it names the file and the problem.

1. The plan rolls out the highest numbered release to every robot that does not have it yet.
2. Robots are ordered so that the first ones are in as many time zones and stores as possible.
3. The waves reach 1, 10, 50 and 100 percent of those robots, counted cumulatively and rounded up. An empty wave is left out.
4. Each download counts only the content that the robot does not hold, at 10 Mbps, which is half of the store uplink. A full release of 2 GB takes about 27 minutes.
5. Robots in one store download one at a time, between 22:00 and 07:00 local time. A download that does not finish resumes the next night.
6. The first wave starts at the first moment on or after the start time when one of its stores is closed.
7. Each later wave starts at the first such moment after all downloads of the previous wave are due to finish.

The output has the following form.

```json
{"waves":[{"wave":1,"starts_at":"2026-05-02T13:00:00Z","robots":["rb-1"]}]}
```

### Plan decisions

| Decision | Reason | Rejected alternative |
| --- | --- | --- |
| The target is the highest numbered release | The command names only a start time | A target argument, which would change the required command |
| Content that the robot already holds is not downloaded, even under a new path | It saves store bandwidth, and the robot can copy the file | Counting every added path, which sends some content twice |
| The time zone of the robot gives the local time of its store | The data gives stores no time zone | A time zone for each store, which the data lacks |
| A wave starts when the previous one is due to finish | The brief asks for start times in advance | Fixed times a day apart, which would slow small rollouts |

### Limits of the plan

- The start times are the earliest possible ones. The rollout service also waits for the results of the previous wave.
- A first wave of one robot can never meet the minimum of two failures, so it cannot stop a rollout by itself. At 2,000 robots the first wave has 20.
- The estimate ignores robots in other waves and other traffic in the store.

## Rollout service

| Decision | Reason | Rejected alternative |
| --- | --- | --- |
| One rollout runs at a time | A robot never has two releases on the way | Several rollouts with overlapping robots |
| A stopped rollout still records late results | A robot may already be downloading | Refusing them, which loses the failure reason |
| A robot without a registered time zone is not included | Its window is unknown | Assuming UTC, which could download while the store is open |
| Robot calls are made by an admin locally | Robots have no certificates here | A local robot login, which would invent a second identity scheme |

A robot that never reports holds back the next wave, and the other robots of its store. An operator reports it as failed, or stops the rollout.

## Schema

The schema is in [`db/schema.sql`](db/schema.sql). It runs after the task B schema.

| Table | Columns | Rules |
| --- | --- | --- |
| `releases` | Id, file count | Admin only |
| `release_files` | Release id, path, size, sha256 | One row for each path |
| `robot_releases` | Robot id, time zone, release id | One row for each robot |
| `rollouts` | Release id, status, start time | One running rollout |
| `rollout_robots` | Rollout id, robot id, wave, status, error | One row for each robot |

### Keys

| Table | Primary key | Foreign keys | Unique |
| --- | --- | --- | --- |
| `releases` | `id` | None | None |
| `release_files` | `(release_id, path)` | `release_id` to `releases.id` | None |
| `robot_releases` | `robot_id` | `(robot_id, company_id)` to `robots (id, company_id)`, `release_id` to `releases.id` | None |
| `rollouts` | `id` | `release_id` to `releases.id` | `status` while it is `RUNNING` |
| `rollout_robots` | `(rollout_id, robot_id)` | `rollout_id` to `rollouts.id`, `(robot_id, company_id)` to `robots (id, company_id)` | None |

Every table has row level security. Loading the task A data again removes the robot rows of these tables.

## HTTP API

Every path below starts with `/api/v1` and is for admins only. The [API design](../ARCHITECTURE.md#api-design) covers errors, validation and paging.

| Method and path | Purpose |
| --- | --- |
| `POST /releases`, `GET /releases/{id}` | Record a release and its files |
| `PUT /robots/{robotId}/release-state` | Record the time zone and release of a robot |
| `POST /rollouts` | Plan the waves and start a rollout |
| `GET /rollouts/{id}`, `GET /rollouts/{id}/robots` | Progress |
| `POST /rollouts/{id}/stop` | Stop a rollout |
| `GET /rollouts/{id}/robots/{robotId}/files` | The files a robot may download now |
| `POST /rollouts/{id}/robots/{robotId}/result` | The outcome of a robot |

A refused download returns status 409 with the reason, such as the time the store closes. On AWS, robots receive jobs and report results through IoT Jobs, and the manifest is signed with KMS.

## Open question

How robots are authorized to download from CloudFront is not decided. Signed URLs that expire when the window closes are the likely answer.
