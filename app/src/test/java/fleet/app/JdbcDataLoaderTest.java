package fleet.app;

import jakarta.validation.Validator;
import fleet.common.json.DataException;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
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

    static Stream<Arguments> badOrgFiles() {
        return Stream.of(
                Arguments.of("null", "org.json: the file is empty"),
                Arguments.of("[]", "org.json"),
                Arguments.of("{\"companies\": [", "at line 1"),
                Arguments.of(ORG.replace("\"robots\"", "\"rovers\""), "robots"),
                Arguments.of(ORG.replace("[{\"id\": \"co-1\"", "[null, {\"id\": \"co-1\""), "companies[0]"),
                Arguments.of(ORG.replace("\"One\"", "\" \""), "companies[0].name"),
                Arguments.of(ORG.replace("\"company_id\": \"co-1\"", "\"company_id\": \"co-9\""),
                        "store st-1 names unknown company co-9"),
                Arguments.of(ORG.replace("\"store_id\": \"st-1\"", "\"store_id\": \"st-9\""),
                        "robot rb-1 names unknown store st-9"),
                Arguments.of(ORG.replace("[{\"id\": \"co-1\"",
                                "[{\"id\": \"co-1\", \"name\": \"Twin\"}, {\"id\": \"co-1\""),
                        "duplicate company id co-1"),
                Arguments.of(ORG.replace("\"One\"", "\"" + "x".repeat(201) + "\""), "companies[0].name"),
                Arguments.of(ORG.replace("rb-1", "r".repeat(65)), "robots[0].id"),
                Arguments.of(ORG.replace("\"One\"", "\"One\\nTwo\""), "companies[0].name"),
                Arguments.of(ORG.replace("\"serial\": \"s-1\"", "\"serial\": \"a\\nb\""), "robots[0].serial"));
    }

    @ParameterizedTest
    @MethodSource("badOrgFiles")
    void refusesABadOrgFileAndKeepsTheOldData(String org, String problem, @TempDir Path folder)
            throws IOException {
        write(folder, "org.json", org);
        write(folder, "users.json", "[]");

        assertRefused(folder, problem);
    }

    static Stream<Arguments> badUserFiles() {
        return Stream.of(
                Arguments.of("null", "users.json: the file is empty"),
                Arguments.of("{}", "users.json"),
                Arguments.of("[null]", "users.json: [0]"),
                Arguments.of("""
                        [{"id": "u-1", "role": "owner"}]""", "[0].role"),
                Arguments.of("""
                        [{"id": "u-1", "role": "company_user"}]""", "company_id is required"),
                Arguments.of("""
                        [{"id": "u-1", "role": "company_admin", "company_id": "co-9"}]""",
                        "user u-1 names unknown company co-9"),
                Arguments.of("""
                        [{"id": "u-1", "role": "admin"}, {"id": "u-1", "role": "admin"}]""",
                        "duplicate user id u-1"),
                Arguments.of("""
                        [{"id": "u-1", "role": "account_manager", "scope": {"stores": [null]}}]""",
                        "[0].scope.stores[0]"));
    }

    @ParameterizedTest
    @MethodSource("badUserFiles")
    void refusesABadUsersFileAndKeepsTheOldData(String users, String problem, @TempDir Path folder)
            throws IOException {
        write(folder, "org.json", ORG);
        write(folder, "users.json", users);

        assertRefused(folder, problem);
    }

    @Test
    void refusesAMissingDataFolder(@TempDir Path folder) {
        assertRefused(folder, "org.json");
    }

    private void assertRefused(Path folder, String problem) {
        loader.load();

        assertThatThrownBy(() -> loaderFor(folder).load())
                .isInstanceOf(DataException.class)
                .hasMessageContaining(problem);
        assertThat(count("robots")).isEqualTo(3);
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
