package fleet.health.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IncidentTest {

    private static final Instant OFFLINE = Instant.parse("2026-03-08T00:01:00Z");
    private static final Instant ONLINE = Instant.parse("2026-03-08T00:05:00Z");

    @ParameterizedTest
    @CsvSource({
        "2026-03-08T00:00:59Z, false",
        "2026-03-08T00:01:00Z, true",
        "2026-03-08T00:04:59Z, true",
        "2026-03-08T00:05:00Z, false",
    })
    void isOfflineFromItsStartUntilTheRobotReturns(Instant instant, boolean offline) {
        assertThat(new Incident.Closed("rb-1", OFFLINE, ONLINE).isOfflineAt(instant)).isEqualTo(offline);
    }

    @ParameterizedTest
    @CsvSource({"2026-03-08T00:00:59Z, false", "2026-03-08T00:01:00Z, true", "2027-01-01T00:00:00Z, true"})
    void staysOfflineWhileItIsOpen(Instant instant, boolean offline) {
        assertThat(new Incident.Open("rb-1", OFFLINE).isOfflineAt(instant)).isEqualTo(offline);
    }
}
