# Task C: Releases

> [!NOTE]
> Nothing is built yet. This is the planned design. See the [system architecture](../ARCHITECTURE.md) for the wider picture.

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

The `diff` command compares the two file lists by path. It prints `add`, `change` or `remove` before each affected path and sorts the lines by path. A file has changed when its sha256 differs.

## Plan command

1. The plan takes the robots that are not yet on the new release, and it orders them so that early waves cover different stores and time zones.
2. The waves reach 1, 10, 50 and 100 percent of those robots, counted cumulatively.
3. Each download is estimated at 10 Mbps, which is half of the store uplink, so a full release of 2 GB takes about 27 minutes.
4. Robots in one store download one at a time, between 22:00 and 07:00 local time, and any remaining work waits for the next night.
5. The first wave starts at the first moment on or after the given start time when one of its stores is closed.
6. Each later wave starts at the first such moment after all downloads of the previous wave are due to finish.

The output has the following form.

```json
{"waves":[{"wave":1,"starts_at":"...Z","robots":["rb-1"]}]}
```

## Schema

The schema belongs in `c/db/schema.sql`.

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
