package fleet.permissions.service;

import fleet.common.logging.FleetCloudLoggerStore;
import jakarta.validation.constraints.Size;
import fleet.common.json.CheckedData;
import fleet.common.json.JsonData;
import fleet.permissions.Constants;
import fleet.permissions.domain.Role;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Replaces the permission tables with the contents of {@code data-a}, as the database owner. The records
 * below are the only place that depends on the layout of the two files.
 */
@Component
public class JdbcDataLoader implements DataLoader {


    record Org(
            @NotNull List<@NotNull @Valid CompanyRecord> companies,
            @NotNull List<@NotNull @Valid StoreRecord> stores,
            @NotNull List<@NotNull @Valid RobotRecord> robots) {}

    record CompanyRecord(@NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id, @NotBlank @Size(max = fleet.common.Constants.MAX_NAME_LENGTH) @Pattern(regexp = fleet.common.Constants.LINE_PATTERN) String name) {}

    record StoreRecord(@NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id, @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String companyId, @NotBlank @Size(max = fleet.common.Constants.MAX_NAME_LENGTH) @Pattern(regexp = fleet.common.Constants.LINE_PATTERN) String name) {}

    record RobotRecord(@NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id, @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String storeId, @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = fleet.common.Constants.LINE_PATTERN) String serial) {}

    record UserRecord(
            @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id,
            @NotNull @Pattern(regexp = Constants.ROLE_PATTERN, message = Constants.JdbcDataLoader.UNKNOWN_ROLE)
                    String role,
            @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String companyId,
            @Valid Scope scope,
            Boolean active) {

        UserRecord {
            scope = Objects.requireNonNullElse(scope, new Scope(null, null));
            active = Objects.requireNonNullElse(active, true);
        }

        @AssertTrue(message = Constants.JdbcDataLoader.COMPANY_REQUIRED)
        boolean isCompanyGiven() {
            boolean companyRole = Role.COMPANY_ADMIN.text().equals(role) || Role.COMPANY_USER.text().equals(role);
            return !companyRole || companyId != null;
        }
    }

    /** The assignments of a user. Either list may be absent. */
    record Scope(
            @Size(max = Constants.MAX_ASSIGNED_COMPANIES) List<@NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String> companies,
            @Size(max = Constants.MAX_ASSIGNED_STORES) List<@NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String> stores) {

        Scope {
            companies = Objects.requireNonNullElse(companies, List.of());
            stores = Objects.requireNonNullElse(stores, List.of());
        }
    }

    private final FleetProperties properties;
    private final Validator validator;
    private final PrincipalService principals;

    public JdbcDataLoader(FleetProperties properties, Validator validator, PrincipalService principals) {
        this.properties = properties;
        this.validator = validator;
        this.principals = principals;
    }

    /** Checks both files completely before anything is changed. */
    @Override
    public void load() {
        JsonData data = new JsonData(properties.dataFolder().resolve("data-a"));
        Org org = CheckedData.present("org.json", data.read("org.json", Org.class));
        CheckedData.refuse("org.json", CheckedData.violations(validator, "", org));
        List<UserRecord> users = CheckedData.present("users.json", data.readList("users.json", UserRecord.class));
        CheckedData.refuse("users.json", IntStream.range(0, users.size())
                .boxed()
                .flatMap(index -> CheckedData.violations(validator, "[" + index + "]", users.get(index)).stream())
                .toList());
        CheckedData.refuse("org.json", DataReferences.problems(org));
        CheckedData.refuse("users.json", DataReferences.problems(org, users));

        var owner = new DriverManagerDataSource(
                properties.ownerDatasource().url(), properties.ownerDatasource().username(), "");
        JdbcTemplate jdbc = new JdbcTemplate(owner);
        new TransactionTemplate(new DataSourceTransactionManager(owner))
                .executeWithoutResult(status -> replace(jdbc, org, users));
        principals.forgetAll();
    }

    private void replace(JdbcTemplate jdbc, Org org, List<UserRecord> users) {
        // Two commands at the same time would otherwise load over each other.
        jdbc.query("SELECT pg_advisory_xact_lock(hashtext('load-data-a'))", row -> {});
        // Cascade, so that rows of other tasks that point at the replaced records go with them.
        jdbc.execute("TRUNCATE am_stores, am_companies, user_stores, users, robots, stores, companies CASCADE");

        Map<String, StoreRecord> stores = org.stores().stream()
                .collect(Collectors.toMap(StoreRecord::id, Function.identity()));
        jdbc.batchUpdate(
                "INSERT INTO companies (id, name) VALUES (?, ?)",
                org.companies().stream().map(c -> new Object[] {c.id(), c.name()}).toList());
        jdbc.batchUpdate(
                "INSERT INTO stores (id, company_id, name) VALUES (?, ?, ?)",
                org.stores().stream().map(s -> new Object[] {s.id(), s.companyId(), s.name()}).toList());
        jdbc.batchUpdate(
                "INSERT INTO robots (id, store_id, company_id, serial) VALUES (?, ?, ?, ?)",
                org.robots().stream()
                        .map(r -> new Object[] {
                            r.id(), r.storeId(), stores.get(r.storeId()).companyId(), r.serial()
                        })
                        .toList());
        users.forEach(user -> insert(jdbc, org, stores, user));
    }

    private void insert(JdbcTemplate jdbc, Org org, Map<String, StoreRecord> stores, UserRecord user) {
        Role role = Role.fromText(user.role());
        jdbc.update(
                "INSERT INTO users (id, role, company_id, active) VALUES (?, ?, ?, ?)",
                user.id(), role.name(), role.isStaff() ? null : user.companyId(), user.active());
        for (String storeId : user.scope().stores()) {
            StoreRecord store = stores.get(storeId);
            if (store != null && Role.ACCOUNT_MANAGER == role) {
                jdbc.update(
                        "INSERT INTO am_stores (user_id, company_id, store_id) VALUES (?, ?, ?)",
                        user.id(), store.companyId(), storeId);
            } else if (store != null && Role.COMPANY_USER == role && store.companyId().equals(user.companyId())) {
                jdbc.update(
                        "INSERT INTO user_stores (user_id, company_id, store_id) VALUES (?, ?, ?)",
                        user.id(), store.companyId(), storeId);
            } else {
                FleetCloudLoggerStore.DATA_ASSIGNMENT_SKIPPED.log(Map.of("target_user_id", user.id(), "store_id", storeId));
            }
        }
        for (String companyId : user.scope().companies()) {
            if (Role.ACCOUNT_MANAGER == role
                    && org.companies().stream().anyMatch(company -> company.id().equals(companyId))) {
                jdbc.update(
                        "INSERT INTO am_companies (user_id, company_id) VALUES (?, ?)", user.id(), companyId);
            } else {
                FleetCloudLoggerStore.DATA_ASSIGNMENT_SKIPPED.log(
                        Map.of("target_user_id", user.id(), "company_id", companyId));
            }
        }
    }
}
