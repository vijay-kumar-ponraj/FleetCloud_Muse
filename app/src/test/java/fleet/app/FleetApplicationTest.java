package fleet.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

/** Runs commands the way the container does, against the test database. */
class FleetApplicationTest extends DatabaseTest {

    @Value("${fleet.owner-datasource.url}")
    String url;

    @BeforeEach
    void pointANewApplicationAtTheTestDatabase() {
        System.setProperty("spring.datasource.url", url);
        System.setProperty("fleet.owner-datasource.url", url);
        System.setProperty("fleet.data-folder", "src/test/resources/fixtures");
    }

    @AfterEach
    void clearTheSettings() {
        System.clearProperty("spring.datasource.url");
        System.clearProperty("fleet.owner-datasource.url");
        System.clearProperty("fleet.data-folder");
    }

    @Test
    void runsACommandAndReturnsItsStatus() {
        assertThat(FleetApplication.runCommand(List.of("a", "check", "u-admin", "read", "robot", "rb-1")))
                .isZero();
        assertThat(FleetApplication.runCommand(List.of("a", "unknown"))).isEqualTo(2);
        assertThat(FleetApplication.runCommand(List.of("b", "replay"))).isZero();
        assertThat(FleetApplication.runCommand(List.of("c", "diff", "r-1", "r-2"))).isZero();
        assertThat(FleetApplication.runCommand(List.of("c", "plan", "2026-05-02T12:00:00Z"))).isZero();
    }
}
