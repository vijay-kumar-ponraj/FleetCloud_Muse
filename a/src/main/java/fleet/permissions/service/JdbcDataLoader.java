package fleet.permissions.service;

import fleet.common.json.JsonData;
import fleet.permissions.domain.Role;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger LOG = LoggerFactory.getLogger(JdbcDataLoader.class);

    record Org(
            @NotNull List<@Valid CompanyRecord> companies,
            @NotNull List<@Valid StoreRecord> stores,
            @NotNull List<@Valid RobotRecord> robots) {}

    record CompanyRecord(@NotBlank String id, @NotBlank String name) {}

    record StoreRecord(@NotBlank String id, @NotBlank String companyId, @NotBlank String name) {}

    record RobotRecord(@NotBlank String id, @NotBlank String storeId, @NotBlank String serial) {}

    record UserRecord(
            @NotBlank String id,
            @NotBlank String role,
            String companyId,
            Scope scope,
            Boolean active) {

        UserRecord {
            scope = Objects.requireNonNullElse(scope, new Scope(null, null));
            active = Objects.requireNonNullElse(active, true);
        }
    }

    /** The assignments of a user. Either list may be absent. */
    record Scope(List<String> companies, List<String> stores) {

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

    @Override
    public void load() {
        JsonData data = new JsonData(properties.dataFolder().resolve("data-a"));
        Org org = valid(data.read("org.json", Org.class));
        List<UserRecord> users = data.readList("users.json", UserRecord.class);
        users.forEach(this::valid);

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
        jdbc.execute("TRUNCATE am_stores, am_companies, user_stores, users, robots, stores, companies");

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
                            r.id(), r.storeId(), companyOf(stores, r), r.serial()
                        })
                        .toList());
        users.forEach(user -> insert(jdbc, org, stores, user));
    }

    private static String companyOf(Map<String, StoreRecord> stores, RobotRecord robot) {
        StoreRecord store = stores.get(robot.storeId());
        if (store == null) {
            throw new IllegalStateException("Robot " + robot.id() + " is in an unknown store");
        }
        return store.companyId();
    }

    private void insert(JdbcTemplate jdbc, Org org, Map<String, StoreRecord> stores, UserRecord user) {
        Role role = Role.fromText(user.role());
        jdbc.update(
                "INSERT INTO users (id, role, company_id, active) VALUES (?, ?, ?, ?)",
                user.id(), role.name(), role.isStaff() ? null : user.companyId(), user.active());
        for (String storeId : user.scope().stores()) {
            StoreRecord store = stores.get(storeId);
            if (store != null && role == Role.ACCOUNT_MANAGER) {
                jdbc.update(
                        "INSERT INTO am_stores (user_id, company_id, store_id) VALUES (?, ?, ?)",
                        user.id(), store.companyId(), storeId);
            } else if (store != null && role == Role.COMPANY_USER && store.companyId().equals(user.companyId())) {
                jdbc.update(
                        "INSERT INTO user_stores (user_id, company_id, store_id) VALUES (?, ?, ?)",
                        user.id(), store.companyId(), storeId);
            } else {
                LOG.warn("Skipped the assignment of store {} to user {}", storeId, user.id());
            }
        }
        for (String companyId : user.scope().companies()) {
            if (role == Role.ACCOUNT_MANAGER
                    && org.companies().stream().anyMatch(company -> company.id().equals(companyId))) {
                jdbc.update(
                        "INSERT INTO am_companies (user_id, company_id) VALUES (?, ?)", user.id(), companyId);
            } else {
                LOG.warn("Skipped the assignment of company {} to user {}", companyId, user.id());
            }
        }
    }

    private <T> T valid(T record) {
        var violations = validator.validate(record);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return record;
    }
}
