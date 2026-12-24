package fleet.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Checks the tables of task B and their row-level security, without Hibernate. */
class FleetHealthSchemaTest extends DatabaseTest {

    @Value("${fleet.owner-datasource.url}")
    String url;

    private JdbcTemplate owner;

    @BeforeEach
    void addOneRowOfEachKindForTheFirstRobot() {
        owner = template("postgres");
        owner.execute("""
                INSERT INTO maintenance_windows (store_id, company_id, local_start, local_end)
                    SELECT store_id, company_id, '13:00', '14:00' FROM robots WHERE id = 'rb-1';
                INSERT INTO robot_status (robot_id, company_id, last_seen, battery, state)
                    SELECT id, company_id, now(), 50, 'idle' FROM robots WHERE id = 'rb-1';
                INSERT INTO incidents (robot_id, company_id, offline_at)
                    SELECT id, company_id, now() FROM robots WHERE id = 'rb-1';
                INSERT INTO alerts (incident_id, company_id, recipient_id, alert_at)
                    SELECT i.id, i.company_id, u.id, now() FROM incidents i, users u WHERE u.id = 'u-am-company';
                """);
    }

    @ParameterizedTest
    @ValueSource(strings = {"maintenance_windows", "robot_status", "incidents", "alerts"})
    void showsNoRowWithoutACompanySetting(String table) {
        assertThat(template("app_rw").queryForObject("SELECT count(*) FROM " + table, Long.class))
                .isZero();
        assertThat(owner.queryForObject("SELECT count(*) FROM " + table, Long.class))
                .isOne();
    }

    @Test
    void allowsOneOpenIncidentForEachRobot() {
        assertThatThrownBy(() -> owner.update("INSERT INTO incidents (robot_id, company_id, offline_at) "
                        + "SELECT id, company_id, now() FROM robots WHERE id = 'rb-1'"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void allowsOneAlertForEachIncident() {
        assertThatThrownBy(() -> owner.update("INSERT INTO alerts (incident_id, company_id, recipient_id, alert_at) "
                        + "SELECT incident_id, company_id, recipient_id, now() FROM alerts"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void doesNotStopTheTaskADataFromLoadingAgain() {
        loader.load();

        assertThat(owner.queryForObject("SELECT count(*) FROM incidents", Long.class))
                .isZero();
    }

    private JdbcTemplate template(String user) {
        DataSource dataSource = new DriverManagerDataSource(url, user, "");
        return new JdbcTemplate(dataSource);
    }
}
