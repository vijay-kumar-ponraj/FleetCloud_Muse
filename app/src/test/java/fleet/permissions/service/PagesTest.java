package fleet.permissions.service;

import static org.assertj.core.api.Assertions.assertThat;

import fleet.app.DatabaseTest;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** A list read must not run more queries, or join collections, when there are more rows. */
class PagesTest extends DatabaseTest {

    private static final int EXTRA = 20;

    // One statement sets the allowed companies, and one reads the page.
    private static final long STATEMENTS = 2;

    @Autowired
    CompanyService companies;

    @Autowired
    StoreService stores;

    @Autowired
    RobotService robots;

    @Autowired
    UserService users;

    @Autowired
    PrincipalService principals;

    @Autowired
    TenantContext context;

    @Autowired
    EntityManagerFactory factory;

    @Value("${fleet.owner-datasource.url}")
    String url;

    @ParameterizedTest
    @CsvSource({
        "companies, u-admin, 22", "stores, u-admin, 23", "robots, u-admin, 23", "users, u-admin, 26",
        "companies, u-ca, 1", "stores, u-ca, 22", "robots, u-ca, 22", "users, u-ca, 22"
    })
    void readsAPageWithOneQueryHoweverManyRowsItHas(String list, String user, int rows) {
        addRows();
        Statistics statistics = factory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        List<?> items = context.callAs(principals.find(user).orElseThrow(), lists(list)::get);

        assertThat(items).hasSize(rows).doesNotHaveDuplicates();
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(STATEMENTS);
        // The assignments of a user are collections. Joining them into a list would multiply its rows.
        assertThat(statistics.getCollectionFetchCount()).isZero();
        assertThat(statistics.getCollectionLoadCount()).isZero();
    }

    private Supplier<List<?>> lists(String name) {
        return switch (name) {
            case "companies" -> () -> companies.list(null, 200).items();
            case "stores" -> () -> stores.list(null, 200).items();
            case "robots" -> () -> robots.list(null, 200).items();
            case "users" -> () -> users.list(null, 200).items();
            default -> throw new IllegalArgumentException(name);
        };
    }

    /** Adds companies, and stores, robots and users with two assignments each in company co-1. */
    private void addRows() {
        JdbcTemplate owner = new JdbcTemplate(new DriverManagerDataSource(url, "postgres", ""));
        IntStream.range(0, EXTRA).forEach(number -> {
            String store = "st-x" + number;
            String user = "u-x" + number;
            owner.update("INSERT INTO companies (id, name) VALUES (?, 'x')", "co-x" + number);
            owner.update("INSERT INTO stores (id, company_id, name) VALUES (?, 'co-1', 'x')", store);
            owner.update(
                    "INSERT INTO robots (id, store_id, company_id, serial) VALUES (?, ?, 'co-1', 'x')",
                    "rb-x" + number, store);
            owner.update(
                    "INSERT INTO users (id, role, company_id, active) VALUES (?, 'COMPANY_USER', 'co-1', true)",
                    user);
            owner.update(
                    "INSERT INTO user_stores (user_id, company_id, store_id) VALUES (?, 'co-1', ?), (?, 'co-1', 'st-1')",
                    user, store, user);
        });
    }
}
