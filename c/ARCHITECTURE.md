# Task C: Releases

> [!NOTE]
> The `diff` and `plan` commands are built. Delivery to robots, the rollout service, its schema and its API are a design only. See the [system architecture](../ARCHITECTURE.md) for the wider picture.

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

- The robot downloads only the files whose hashes differ from the files it already has.
- The robot checks the signature of the manifest and the hash of every file.
- A broken download resumes with an HTTP range request.
- The robot stages the new files and then switches in one step, so a failed update keeps the old release.
- The rollout stops when more than 5 percent of a wave fails and at least 2 robots have failed.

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

- The start times are the earliest possible ones. The rollout service must also wait for the results of the previous wave before it starts the next.
- A first wave of one robot can never meet the minimum of two failures, so it cannot stop a rollout by itself. At 2,000 robots the first wave has 20.
- The estimate ignores robots in other waves and other traffic in the store.

## Schema

The rollout service would keep the following tables. They are not created, because the two commands work in memory.

| Table | Columns |
| --- | --- |
| `releases` | `id`, `created_at`, `manifest_sha256` |
| `release_files` | `release_id`, `path`, `size`, `sha256` |
| `rollouts` | `id`, `release_id`, `status`, `start_at` |
| `rollout_robots` | `rollout_id`, `robot_id`, `wave`, `status`, `error` |

## HTTP API

Every path below starts with `/api/v1`, and the [API design](../ARCHITECTURE.md#api-design) covers errors, validation and paging.

| Method and path | Access |
| --- | --- |
| `POST /releases` | Admin |
| `POST /rollouts` | Admin |
| `GET /rollouts/{id}` | Admin |
| `POST /rollouts/{id}/stop` | Admin |
| `POST /rollouts/{id}/robots/{robotId}/result` | Robot |

On AWS, robots report results through IoT Jobs. The result endpoint stands in for that path locally.

## Open question

How robots are authorized to download from CloudFront is not decided. Signed URLs placed in the job document are the likely answer.
