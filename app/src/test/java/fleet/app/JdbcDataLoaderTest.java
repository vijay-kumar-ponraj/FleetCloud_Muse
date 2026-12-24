package fleet.app;

import static org.assertj.core.api.Assertions.assertThat;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class JdbcDataLoaderTest extends DatabaseTest {

    @Value("${fleet.owner-datasource.url}")
    String url;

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
}
