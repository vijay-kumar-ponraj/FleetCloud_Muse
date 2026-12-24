package fleet.app;

import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolationException;
import fleet.permissions.service.PrincipalService;
import fleet.permissions.service.JdbcDataLoader;
import fleet.permissions.service.FleetProperties;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class JdbcDataLoaderTest extends DatabaseTest {

    @Value("${fleet.owner-datasource.url}")
    String url;

    @Autowired
    Validator validator;

    @Autowired
    PrincipalService principals;

    @Test
    void replacesTheContentsOnEveryLoad() {
        loader.load();

        assertThat(count("robots")).isEqualTo(3);
        assertThat(count("users")).isEqualTo(6);
    }

    @Test
    void skipsAnAssignmentToAStoreOfAnotherCompany() {
        assertThat(owner().queryForList(
                        "SELECT store_id FROM user_stores WHERE user_id = 'u-cu'", String.class))
                .containsExactly("st-1");
    }

    private long count(String table) {
        return owner().queryForObject("SELECT count(*) FROM " + table, Long.class);
    }

    private JdbcTemplate owner() {
        DataSource dataSource = new DriverManagerDataSource(url, "postgres", "");
        return new JdbcTemplate(dataSource);
    }

    @Test
    void skipsEveryAssignmentThatBreaksARule(@TempDir Path folder) throws IOException {
        write(folder, "org.json", ORG);
        write(folder, "users.json", """
                [
                  {"id": "u-am", "role": "account_manager",
                   "scope": {"companies": ["co-1", "co-9"], "stores": ["st-9"]}},
                  {"id": "u-ca", "role": "company_admin", "company_id": "co-1",
                   "scope": {"companies": ["co-1"], "stores": ["st-1"]}}
                ]""");

        loaderFor(folder).load();

        assertThat(count("am_companies")).isEqualTo(1);
        assertThat(count("am_stores") + count("user_stores")).isZero();
    }

    @Test
    void refusesARobotInAnUnknownStoreAndKeepsTheOldData(@TempDir Path folder) throws IOException {
        write(folder, "org.json", ORG.replace("\"store_id\": \"st-1\"", "\"store_id\": \"st-9\""));
        write(folder, "users.json", "[]");

        assertThatThrownBy(() -> loaderFor(folder).load()).isInstanceOf(IllegalStateException.class);
        assertThat(count("robots")).isEqualTo(3);
    }

    @Test
    void refusesARecordWithABlankField(@TempDir Path folder) throws IOException {
        write(folder, "org.json", ORG.replace("\"One\"", "\" \""));
        write(folder, "users.json", "[]");

        assertThatThrownBy(() -> loaderFor(folder).load()).isInstanceOf(ConstraintViolationException.class);
    }

    private static void write(Path folder, String file, String content) throws IOException {
        Path data = Files.createDirectories(folder.resolve("data-a"));
        Files.writeString(data.resolve(file), content);
    }

    private JdbcDataLoader loaderFor(Path folder) {
        FleetProperties properties = new FleetProperties(folder, new FleetProperties.Owner(url, "postgres"));
        return new JdbcDataLoader(properties, validator, principals);
    }

    private static final String ORG = """
            {"companies": [{"id": "co-1", "name": "One"}],
             "stores": [{"id": "st-1", "company_id": "co-1", "name": "North"}],
             "robots": [{"id": "rb-1", "store_id": "st-1", "serial": "s-1"}]}""";
}
