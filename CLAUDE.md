# CLAUDE.md

These rules are mandatory for all work in this repository. If a task cannot be done without breaking a rule, stop and ask the user before you write anything. Only the user can change a rule, and the change belongs in this file.

The design is described in [ARCHITECTURE.md](ARCHITECTURE.md) and in the architecture file of each task. The assignment brief takes priority over the design. If they disagree, follow the brief and tell the user.

## Git workflow

### Do

- Start every change from an up to date `master` branch.
- Name a branch `feature_name` for a feature, `bugfix_name` for a bug fix and `patch_name` for a small change, where `name` describes the change.
- Commit with the configured git identity and write a clear message that says what changed and why.
- Push the branch and open a pull request against `master`. The user reviews it and merges it.

### Do not

- Do not commit to `master`, push to `master` or merge into `master`.
- Do not merge a pull request.
- Do not commit anything from `data/` or `docs/private/`, or any `.DS_Store` file.
- Do not force push unless the user asks for it.

## Project boundaries

### Do

- Start with `docker compose up --build` from a clean clone, with no manual step.
- Run every command as `docker compose run --rm app <task> <command>` and print the output in the required format.
- Read the data pack from `/data`.
- Record each new decision in the relevant architecture file, with its reason and the rejected alternative.

### Do not

- Do not add secrets, passwords or paid services.
- Do not deploy to AWS.
- Do not add a frontend.
- Do not claim that something works unless you have run it.

## Modules

| Folder | Module | Java package |
| --- | --- | --- |
| `common/` | `common` | `fleet.common` |
| `a/` | `permissions` | `fleet.permissions` |
| `b/` | `fleet-health` | `fleet.health` |
| `c/` | `releases` | `fleet.releases` |
| `app/` | `app` | `fleet.app` |

### Do

- Split each task module into `domain`, `persistence`, `service`, `web` and `cli` packages.
- Keep the `domain` package as plain Java.
- Let task modules depend only on `common`, and let `app` connect them.
- Check access from another module through the interface in `common`.

### Do not

- Do not let one task module depend on another.
- Do not import Spring or Hibernate in a `domain` package.
- Do not rename the folders `a/`, `b/` and `c/` or the command arguments.

## Java 25

### Do

- Use records for immutable values and data transfer objects.
- Use sealed types, enums and exhaustive switch expressions for fixed sets of cases.
- Use streams for declarative work such as filtering, mapping, grouping and collecting, when the steps inside have no side effects.
- Use a loop when a step has a side effect, when it can throw a checked exception or when the loop is easier to read.
- Use `Instant` for points in time, and use `LocalDateTime` with a `ZoneId` for store local time.
- Inject a `Clock` wherever the current time matters.
- Close resources with try-with-resources.
- Return an empty collection or an `Optional` instead of `null`.
- Put the constant on the left side of a comparison, such as `"robot".equals(type)` or `Role.ADMIN == role`, so that a `null` value cannot cause a `NullPointerException` in `equals`, and every comparison reads the same way.

### Do not

- Do not use preview or incubator features.
- Do not use `Optional` for fields or parameters.
- Do not use parallel streams, including `parallelStream()` and `parallel()`.
- Do not change a variable, a collection or other state from inside a stream step.
- Do not use `forEach` or `peek` in a stream to do work that changes state.
- Do not catch `Exception` or `Throwable` broadly, and never swallow an exception.
- Do not call `Instant.now()` or `LocalDateTime.now()` without a clock.
- Do not use `java.util.Date` or `Calendar`.
- Do not keep mutable static state.
- Do not put a constant, an enum value or a literal on the right side of `equals`, `==` or `!=`, such as `type.equals("robot")`. A check for `null`, such as `value == null`, is the exception.

## Constants

### Do

- Declare the constants of a module in one `Constants` class in the root package of that module, such as `fleet.common.Constants`.
- Group the constants of a class in a static nested class of `Constants` with the same name as that class, such as `Constants.TenantFilter`.
- Put a constant that several classes share at the top level of `Constants`.
- Make a literal a constant when it repeats or must match another value.
- Give every number with a meaning a named constant, such as an argument count, a position, a limit or a key size.

### Do not

- Do not declare `static final` constants in other classes. Loggers and test fixtures are the exception.
- Do not write magic numbers in code or annotations. The exceptions are `0` and `1` used to start, count or step, such as `limit + 1`, and the values that a test uses as data.
- Do not add an interface that only holds constants.
- Do not make a constant of a value that can change between environments. Use a `@ConfigurationProperties` record.

## Exceptions

### Do

- Extend `FleetCloudException`, which extends `RuntimeException`, for every custom exception.
- Give each exception an `ErrorKind`, so that the advice can choose the status.
- Handle all custom exceptions with the one `FleetCloudException` handler in the `@RestControllerAdvice` class.
- Use `ErrorKind.INTERNAL` for a failure on our side, so that its message is logged and not returned.
- Keep the cause when you wrap another exception.

### Do not

- Do not create a checked exception, and do not extend `Exception` or `Throwable`.
- Do not extend `RuntimeException` directly in a custom exception.
- Do not add a handler for each custom exception.
- Do not put an HTTP status in an exception, because `common` must not depend on the web layer.

## Spring Boot 4

### Do

- Use constructor injection with final fields.
- Put `@Transactional` on public service methods, and use read only transactions for reads.
- Keep controllers thin, with all business rules in services.
- Group settings in `@ConfigurationProperties` records.
- Use Jackson 3, whose core packages start with `tools.jackson`.
- Use `@MockitoBean` in Spring tests.
- Run every validation and database operation that belongs to startup in a listener for `ApplicationStartedEvent`, which Spring publishes after all `@PostConstruct` methods have run and the context is ready.
- Validate a data file completely before you change the database, and name the file and the problem when you refuse it.

### Do not

- Do not use field injection.
- Do not validate data or use the database in `@PostConstruct`, a constructor or a `@Bean` method. The `@Validated` check of a `@ConfigurationProperties` record is the exception.
- Do not call a `@Transactional` method from the same class and expect a new transaction.
- Do not assume that a checked exception rolls a transaction back.
- Do not set `spring.jpa.open-in-view` to `true`.
- Do not use `@MockBean`, because Spring Boot 4 removed it.
- Do not use `javax` packages where `jakarta` packages exist.

## REST API

### Do

- Put every endpoint under `/api/v1`, except the local `/dev/login`.
- Name resources with plural nouns, and use the HTTP method to express the action.
- Use request and response records, with field names in snake case.
- Write timestamps in ISO 8601 form in UTC.
- Mark every request body with `@Valid`, and put constraint annotations on the record fields.
- Put constraint annotations on path and query parameters, such as `@NotBlank`, `@Size` and `@Max`.
- Reject unknown fields in request bodies.
- Handle every exception in one `@RestControllerAdvice` class in `app`, which extends `ResponseEntityExceptionHandler`.
- Return every error as `ProblemDetail` with the media type `application/problem+json`.
- List each invalid field and the reason in a validation error.
- Return the same `ProblemDetail` form from the Spring Security handlers for status 401 and 403, because the advice does not see those errors.
- Return 201 with a `Location` header after a create, and 204 after a delete.
- Return 400 for invalid input, 401 without a valid token, 403 for a write that is not allowed on a readable record, 404 for a missing or unreadable record and 409 for a conflict.
- Page every list endpoint, including lists that are small today.
- Use cursor pagination that continues after the last sort key, so that the database reads it from an index.
- Sort by a unique key, or add the id as the last sort key.
- Make the cursor an opaque token that names its list and a version, and reject any other value with status 400.
- Accept a `limit` with a default of 50 and a maximum of 200, and reject a value outside that range.
- Return the records in `items` and the next position in `next_cursor`, which is null on the last page.
- Read one record more than the limit to find out whether another page follows.
- Apply the same permission conditions to every page, because a cursor grants no access.
- Test that walking all pages returns every record exactly once, and that a bad cursor is rejected.
- Check permissions on every endpoint, and deny any path that has no explicit rule.
- Make a repeated robot report or heartbeat safe to process twice.
- Give each request an id, and write it to the logs and to error responses.
- Test each endpoint for success, invalid input, a missing token and access by another company.

### Do not

- Do not expose entities in requests or responses.
- Do not put verbs in resource paths, except for an action such as stopping a rollout.
- Do not return status 200 for an error.
- Do not put stack traces, SQL, class names or internal messages in a response.
- Do not catch exceptions in controllers to build error responses.
- Do not put `@Validated` on a controller class, because Spring validates controller parameters itself.
- Do not change or remove a field in `v1` in a way that breaks a client. Add `/api/v2` for that.
- Do not take the company of the caller from a request parameter or body.
- Do not page with an offset or a page number.
- Do not return a whole list, and do not count all records for each page.
- Do not expose a database id as the cursor, and do not let clients build one.
- Do not load collections with a join in a paged query.
- Do not log tokens, request bodies with personal data or other secrets.

## Validation

### Do

- Use Spring validation with `@Valid` and Jakarta constraint annotations wherever it can express the rule, with `spring-boot-starter-validation`.
- Put `@Valid` on nested objects and on collection elements, so that they are validated too.
- Write a custom constraint with a `ConstraintValidator`, or a Spring `Validator`, for a rule that built in annotations cannot express, such as one across several fields.
- Put `@Validated` on `@ConfigurationProperties` records, so that the application fails at startup on a bad setting.
- Validate records read from data files with the same annotations and a `Validator`.

### Do not

- Do not write manual `if` checks in a controller or service for a rule that a constraint can express.
- Do not rely on `@Valid` for permission checks or rules that need the database, which belong in services.

## Hibernate 7

### Do

- Set `spring.jpa.hibernate.ddl-auto` to `validate`, because the SQL files own the schema.
- Map associations as lazy, including `@ManyToOne` and `@OneToOne`.
- Load related data on purpose with a fetch join or an entity graph.
- Use `persist`, `merge` and `remove`.
- Use bound parameters in every query.
- Batch bulk writes and clear the persistence context between batches.
- Base `equals` and `hashCode` of an entity on a stable identifier.
- Use data transfer objects to carry data out of a service, and keep entities inside the transactional boundary.
- Map entities to data transfer objects while the transaction is still open.
- Select a data transfer object projection for read only queries that do not need whole entities.
- Use `@Version` for optimistic locking on records that users can edit.
- Change a loaded entity and let dirty checking write it, without a second save call.
- Use `getReference` when only the identifier of an associated record is needed.
- Call `persist` for a new entity with an assigned identifier, because a repository `save` runs `merge` and an extra query.
- Store enums with `@Enumerated(EnumType.STRING)`.
- Page large results in the database, and set `hibernate.query.fail_on_pagination_over_collection_fetch` to `true`.
- Keep transactions short.
- Check the number of queries in tests of list reads, to catch one query for each row.

### Do not

- Do not use eager fetching.
- Do not build a query by joining strings with input values.
- Do not use removed features such as `Session.save`, `Session.update` or `@Where`.
- Do not use Lombok `@Data` on an entity.
- Do not cascade removal across company, store and robot.
- Do not enable the second level cache, because it can serve stale access data.
- Do not return an entity from a service, and do not pass one to another thread.
- Do not rely on lazy loading after the transaction ends, and do not set `hibernate.enable_lazy_load_no_trans`.
- Do not call a remote service while a transaction is open.
- Do not use `@ManyToMany`. Map the join table as its own entity.
- Do not include lazy associations in `toString`, `equals` or `hashCode`.
- Do not use an entity after a bulk statement without clearing the persistence context.

## Tenant isolation and permissions

### Do

- Keep every permission rule in `AuthzPolicy`.
- Protect tenant data with both the Hibernate filter and PostgreSQL row-level security.
- Set `applyToLoadByKey` on the filter definition, because lookups by id otherwise skip the filter.
- Set the allowed companies with `set_config` at the start of each transaction, with the third argument `true`.
- Connect the API as the role `app_rw`, which is not a superuser and cannot bypass row-level security.
- Answer `deny` for an unknown user, an inactive user or an unknown target.
- Answer with status 404 for a record that the caller cannot read.
- Cache the user details for at most 30 seconds after they are written to the cache.

### Do not

- Do not rely on the Hibernate filter for native queries or bulk statements, because it does not apply to them.
- Do not use the owner connection outside the data loader.
- Do not read the role or the active flag from the token.
- Do not expire the permission cache by last access.
- Do not enable `POST /dev/login` outside the local profile.

## Fleet health

### Do

- Treat a robot as offline after 60 seconds without a heartbeat, and set `offline_at` to 60 seconds after the last one.
- Send at most one alert for a group of outages separated by less than 10 minutes online.
- Hold back an alert during a maintenance window, and send it at the end if the robot is still offline.
- Keep only the latest robot status, incidents and alerts in PostgreSQL.
- Save an alert as a row before sending it.
- Take a database advisory lock so that only one instance runs the detector.

### Do not

- Do not store raw heartbeats in PostgreSQL.
- Do not move the last seen time backwards.

## Releases

### Do

- Verify the manifest signature and every file hash before a robot switches releases.
- Download only between 22:00 and 07:00 store local time.
- Stop a rollout when more than 5 percent of a wave and at least 2 robots fail.

## Logging

### Do

- Log through `FleetCloudLoggerStore`, and add a constant there for a new event.
- Give each constant a unique prefix of the form `AREA.EVENT`, and never change a prefix, because searches and counts depend on it.
- Put values in the parameter map, not in the message.
- Use `logAfterCommit` for a change made inside a transaction.

### Do not

- Do not create a logger in another class.
- Do not log tokens, request bodies, query strings or names of people.
- Do not change a message that a client or a command user receives in order to log it.

## Command line

### Do

- Write only the answer to standard output, and keep complaints about a command on standard error.
- Write logs to `logs/application-logs.txt`, and send errors to standard error too.
- Exit after the command without starting a web server.
- Sort output so that the same input always gives the same result.

## Build

### Do

- Use Gradle with the Kotlin DSL and the committed wrapper, in version 9.1 or later.
- Declare dependency versions in `gradle/libs.versions.toml`, and let the Spring Boot BOM manage the versions it covers.
- Keep a `.gitignore` exception for `gradle/wrapper/gradle-wrapper.jar`.
- Update the wrapper with the `gradle wrapper` task, and commit all its files.
- Use `implementation` for a dependency unless its types are part of the module interface, which needs `api`.
- Declare repositories only in `settings.gradle.kts`.
- Use the Java 25 toolchain in every module.
- Run `./gradlew clean test` before you push.

### Do not

- Do not add Maven files.
- Do not use dynamic or snapshot dependency versions.
- Do not write dependency versions in module build scripts.

## Docker

### Do

- Use a multi-stage build, with a JDK to build and only a Java runtime in the final image.
- Pin base images to a specific version, and use the same PostgreSQL version in Compose and in the tests.
- Copy the build files before the sources, so that dependencies stay cached.
- Use a BuildKit cache mount for the Gradle home, and use the Gradle build cache.
- Extract the application jar into layers, and copy them from the least to the most often changed.
- Add the source folder of a module to the Dockerfile when the module gets sources.
- Run the application as a user that is not root.
- Start the application with the exec form of `ENTRYPOINT`, so that it receives stop signals and arguments.
- Keep `.dockerignore` as a list of allowed build inputs, which leaves out `data/`, `docs/private/` and build output.
- Define the compose services `db` and `app`, and start `app` only after the health check of `db` passes.
- Mount the data folder at `/data` as read only.
- Publish the API port on `127.0.0.1` only.
- Keep the database files in memory, so that a new container runs the current schema files.
- Build the image and run it from a clean clone after you change a Docker file.

### Do not

- Do not use the `latest` image tag.
- Do not copy the data pack, private documents or any secret into an image.
- Do not pass secrets through `ARG` or `ENV`.
- Do not publish the database port.
- Do not run Gradle or keep sources in the final image.
- Do not run tests in the image build, because the database tests need Docker.
- Do not install packages in the final image that the application does not need.
- Do not let a command write anything except its answer to standard output.

## Testing

### Do

- Write a failing test before the code that makes it pass.
- Test domain rules without Spring or a database.
- Run integration tests with the `test` profile against PostgreSQL in Testcontainers.
- Test row-level security on its own, with the Hibernate filter turned off.
- Test the boundaries of every time rule, including daylight saving changes.

### Do not

- Do not replace PostgreSQL with H2 or another in memory database.
- Do not delete, skip or weaken a test to make a build pass.
- Do not use sleeps to wait for time to pass. Use a test clock.

## Unit tests

### Do

- Name a unit test class after the class it tests, followed by `Test`, such as `CompanyControllerTest` for `CompanyController`.
- Put the test in the same package as the class, under `src/test/java`.
- Name each test method after the behaviour it checks, such as `rejectsABlankId`.
- Use JUnit Jupiter for tests and AssertJ for assertions.
- Check one behaviour in each test, and arrange, act and assert in that order.
- Make every test independent, so that tests pass alone and in any order.
- Cover success, failure, empty input and boundary values.
- Use parameterized tests when only the inputs and expected results differ.
- Mock only the collaborators of the class under test, with Mockito.
- Test a controller with `@WebMvcTest` and mock its services with `@MockitoBean`.
- Assert the exception type and, where it matters to the caller, its message.
- Add a test that fails before you fix a bug.

### Do not

- Do not mock the class under test, records or entities.
- Do not load the whole application with `@SpringBootTest` in a unit test.
- Do not use a real database, network or clock in a unit test.
- Do not test private methods directly.
- Do not put conditions or loops in a test to decide what it asserts.
- Do not share mutable state between tests.
- Do not write a test without an assertion or a verification.

## Code coverage

Line coverage and branch coverage must each be at least 98 percent, measured with JaCoCo across all modules together. The build fails when either number is lower.

### Do

- Run `./gradlew clean test` before every push, and check both numbers in the report.
- State both numbers in the pull request.
- Read the report in `app/build/reports/jacoco/testCodeCoverageReport/html` and test the uncovered paths.
- Add tests with each change, so that new code is covered when it is pushed.

### Do not

- Do not exclude classes or packages from the measurement without asking the user.
- Do not lower the limit to make a build pass.
- Do not write a test without a meaningful assertion only to raise the number.

## Writing style for Markdown

### Do

- Write clear and complete sentences in plain English, including in bullet points.
- Keep architecture files limited to architecture decisions and designs.
- Use one H1 per file, language tags on code blocks and relative links between files.
- Check links, anchors and Mermaid diagrams before you commit.

### Do not

- Do not use em dashes, en dashes or a hyphen as punctuation.
- Do not put build order, task planning or other implementation plans in architecture files.
- Do not use inline HTML.
