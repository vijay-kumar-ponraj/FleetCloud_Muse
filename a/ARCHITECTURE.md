# Task A: Permissions

> [!NOTE]
> Nothing is built yet. This is the planned design. See the [system architecture](../ARCHITECTURE.md) for the wider picture.

## Request authorization

Every request has to answer whether this person may perform this action on this record.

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

The token carries only the identity of the user. The role and the active flag come from the database, so a changed or removed user loses access within 30 seconds. Locally, a key generated at startup signs the tokens in place of Cognito.

## Rules

| Role | Read | Write |
| --- | --- | --- |
| `admin` | Everything | Everything |
| `account_manager` of a company | Company, stores, robots, users | Same as read |
| `account_manager` of a store | Store and its robots | Same as read |
| `company_admin` | Own company, stores, robots, users | Same as read |
| `company_user` | Assigned stores and robots | Robots in those stores |

An unknown user, an inactive user or an unknown target always gets `deny`. The API answers with status 404 for a record that the caller cannot read, so that ids do not leak.

## Components

| Component | Responsibility |
| --- | --- |
| `AuthzPolicy` | The only place that holds the rules |
| `PrincipalService` | Loads and caches the user details |
| `ScopeSpecification` | Limits robot lists to the visible set |
| Hibernate filter | Limits entity queries to allowed companies |
| Row-level security | Enforces the company boundary in PostgreSQL |

The `AuthzPolicy` class takes the person, the action and the target, and it answers allow or deny. The `visible` command and the `check` command give consistent answers because both follow these rules.

## Row-level security

The policies on `companies`, `stores`, `robots` and `users` show a row only to an admin or to a caller whose allowed companies include that row. At the start of each transaction, a custom transaction manager stores the allowed companies with `set_config`. The setting ends with the transaction, so it cannot leak to the next request on the same connection. The API connects as the restricted role `app_rw`, while the data loader connects as the owner.

The service must load the caller before it knows the allowed companies. It does this through one narrow database function that returns only the caller's own details.

## Schema

The schema belongs in `a/db/schema.sql`.

| Table | Columns | Rules |
| --- | --- | --- |
| `stores` | Existing columns | Id and company unique together |
| `robots` | Adds company id | Store and company must match |
| `users` | Id, role, company id, active | Company id for company roles only |
| `user_stores` | User, company and store ids | User and store share a company |
| `am_assignments` | User id, company or store id | Exactly one target |

The foreign key columns are indexed. An assignment that breaks a constraint is skipped and logged.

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
