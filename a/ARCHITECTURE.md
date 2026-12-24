# Task A: Permissions

See the [system architecture](../ARCHITECTURE.md). The permission rules, schema and API run locally, and a key generated at startup stands in for Cognito.

## Request authorization

```mermaid
sequenceDiagram
  participant W as Web app
  participant C as Cognito
  participant L as Load balancer
  participant S as Service on Fargate
  participant D as Aurora PostgreSQL

  W->>C: Log in
  C-->>W: Signed token
  W->>L: Request with token
  L->>S: Forward request
  S->>S: Validate the token signature
  alt User is not in the cache
    S->>D: Load role, active flag and assignments
    D-->>S: User details, cached for 30 seconds
  end
  S->>S: Apply the permission rules
  S->>D: Begin transaction and set allowed companies
  S->>D: Run the scoped query
  D-->>S: Rows permitted by row-level security
  S-->>W: Response
```

The token carries only the identity of the user. The role and the active flag come from the database, so a changed or removed user loses access within 30 seconds.

## Rules

| Role | Read | Write |
| --- | --- | --- |
| `admin` | Everything | Everything |
| `account_manager` of a company | Company, stores, robots, users | Same as read |
| `account_manager` of a store | Store and its robots | Same as read |
| `company_admin` | Own company, stores, robots, users | Same as read |
| `company_user` | Assigned stores and robots | Robots in those stores |

An unknown user, an inactive user or an unknown target always gets `deny`. The API answers with status 404 for a record that the caller cannot read, so that ids do not leak.

## Validation limits

The shared limits are in the [system design](../ARCHITECTURE.md#validation-limits). The API and the data files follow the same ones.

| Value | Limit | Reason |
| --- | --- | --- |
| Companies assigned to a user | 0 to 1,000 | The brief has 300 companies |
| Stores assigned to a user | 0 to 10,000 | The brief has 5,000 stores |
| Serial | 1 to 64 characters on one line | As long as an id |

## Components

| Component | Responsibility |
| --- | --- |
| `AuthzPolicy` | The only place that holds the rules |
| `PrincipalService` | Loads and caches the user details |
| `Specifications` | Limits lists to what the caller can see |
| `TenantTransactionManager` | Sets the allowed companies for each transaction |
| Hibernate filter | Limits entity queries to allowed companies |
| Row-level security | Enforces the company boundary in PostgreSQL |

A test checks that `visible` lists exactly the robots that `check` allows.

A company user can create, change and delete robots in their assigned stores, because those are all writes to those robots. The company of a user never changes, and a role can change only between the two company roles or between the two staff roles. A person who moves to another company gets a new user. This keeps old assignments from following a person across companies.

## Row-level security

The policies on every table show a row only to an admin or to a caller whose allowed companies include that row. At the start of each transaction, the transaction manager stores the allowed companies with `set_config`. The setting ends with the transaction, so it cannot leak to the next request on the same connection. When nothing is set, no row is visible. The API connects as the restricted role `app_rw`, while the data loader connects as the owner.

The service must load the caller before it knows the allowed companies. It does this through one database function that returns only the details of that user.

## Data loading

Each task A command replaces the permission tables with the contents of `data/data-a` in one transaction. Both files are checked completely first, so bad data changes nothing. The checks cover required fields, known roles, unique ids and references to records that exist. Each refusal names the file and the problem. Leaving these checks to the database constraints was rejected because their errors do not name the file or explain the problem. The server does not load data when it starts, so it also starts without the data pack. A database lock stops two commands from loading at the same time. An assignment that breaks a rule, such as a store of another company for a company user, is skipped and logged. Merging the files into the existing rows was rejected because the files are the source of truth for the commands.

## Schema

The schema is in `a/db/schema.sql`.

| Table | Columns | Rules |
| --- | --- | --- |
| `companies` | Id, name, version | Given table with a version |
| `stores` | Id, company id, name, version | Id and company unique together |
| `robots` | Adds company id and version | Store and company must match |
| `users` | Id, role, company id, active, version | Company id for company roles only |
| `user_stores` | User, company and store ids | User and store share a company |
| `am_companies` | User and company ids | Companies of an account manager |
| `am_stores` | User, company and store ids | Single stores of an account manager |

### Keys

| Table | Primary key | Foreign keys | Unique |
| --- | --- | --- | --- |
| `companies` | `id` | None | None |
| `stores` | `id` | `company_id` to `companies.id` | `(id, company_id)` |
| `robots` | `id` | `(store_id, company_id)` to `stores (id, company_id)` | None |
| `users` | `id` | `company_id` to `companies.id` | `(id, company_id)` |
| `user_stores` | `(user_id, store_id)` | `(user_id, company_id)` to `users (id, company_id)`, `(store_id, company_id)` to `stores (id, company_id)` | None |
| `am_companies` | `(user_id, company_id)` | `user_id` to `users.id`, `company_id` to `companies.id` | None |
| `am_stores` | `(user_id, store_id)` | `user_id` to `users.id`, `(store_id, company_id)` to `stores (id, company_id)` | None |

A key of two columns that includes `company_id` stops a row from joining records of different companies. That is why `stores` and `users` are also unique on `(id, company_id)`.

Account manager assignments use two tables, so that each has real foreign keys. One table with an empty company or store column was rejected because it needs extra checks and maps poorly to Hibernate. The version columns stop two people from overwriting each other's changes.

## HTTP API

Every path below except `/dev/login` starts with `/api/v1`, and the [API design](../ARCHITECTURE.md#api-design) covers errors, validation and paging.

| Method and path | Access |
| --- | --- |
| `POST /dev/login` | Local profile only |
| `GET /companies`, `/stores`, `/robots` and `/{id}` | Scoped by the rules |
| `POST /companies` | Admin |
| `PATCH /companies/{id}` | Admin or assigned account manager |
| `POST`, `PATCH`, `DELETE` on `/stores` and `/robots` | Write rules |
| `GET` and `POST /users` | Admin, account manager, company admin |
| `PATCH /users/{id}` | Admin, account manager, company admin |
| `PUT /users/{id}/assignments` | Admin, account manager, company admin |

Account managers and company admins manage users only within their companies. Only an admin can create or edit staff users. A company admin cannot move a user to another company.
