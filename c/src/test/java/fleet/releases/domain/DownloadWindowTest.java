package fleet.releases.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DownloadWindowTest {

    private final DownloadWindow window = new DownloadWindow();

    @ParameterizedTest
    @CsvSource({
        "2026-05-02T21:59:59Z, UTC, 2026-05-02T22:00:00Z",
        "2026-05-02T22:00:00Z, UTC, 2026-05-02T22:00:00Z",
        "2026-05-03T06:59:59Z, UTC, 2026-05-03T06:59:59Z",
        "2026-05-03T07:00:00Z, UTC, 2026-05-03T22:00:00Z",
        // Tokyo is nine hours ahead, so its night starts at 13:00 UTC.
        "2026-05-02T00:00:00Z, Asia/Tokyo, 2026-05-02T13:00:00Z",
    })
    void opensFromTenAtNightUntilSevenInTheMorning(Instant from, ZoneId zone, Instant opens) {
        assertThat(window.nextOpen(from, zone)).isEqualTo(opens);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-05-02T21:59:59Z, UTC, false",
        "2026-05-02T22:00:00Z, UTC, true",
        "2026-05-03T06:59:59Z, UTC, true",
        "2026-05-03T07:00:00Z, UTC, false",
        "2026-05-02T13:00:00Z, Asia/Tokyo, true",
    })
    void isOpenOnlyWhileTheStoreIsClosed(Instant instant, ZoneId zone, boolean open) {
        assertThat(window.isOpen(instant, zone)).isEqualTo(open);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-05-02T22:00:00Z, UTC, 2026-05-03T07:00:00Z",
        "2026-05-03T06:00:00Z, UTC, 2026-05-03T07:00:00Z",
        // Clocks go forward in this night.
        "2026-03-08T04:00:00Z, America/New_York, 2026-03-08T11:00:00Z",
    })
    void closesWhenTheStoreOpensAgain(Instant instant, ZoneId zone, Instant closes) {
        assertThat(window.closesAt(instant, zone)).isEqualTo(closes);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-05-02T22:00:00Z, PT1H, UTC, 2026-05-02T23:00:00Z",
        // Ends exactly as the store opens.
        "2026-05-03T06:00:00Z, PT1H, UTC, 2026-05-03T07:00:00Z",
        // What does not fit waits for the next night.
        "2026-05-03T06:00:00Z, PT2H, UTC, 2026-05-03T23:00:00Z",
        // Longer than a whole night of nine hours.
        "2026-05-02T22:00:00Z, PT10H, UTC, 2026-05-03T23:00:00Z",
        // Clocks go forward in New York, and that night lasts eight hours.
        "2026-03-08T03:00:00Z, PT9H, America/New_York, 2026-03-09T03:00:00Z",
        // Clocks go back, and that night lasts ten hours.
        "2026-11-01T02:00:00Z, PT10H, America/New_York, 2026-11-01T12:00:00Z",
    })
    void finishesAfterTheWorkHasBeenDoneInOpenHours(Instant from, Duration work, ZoneId zone, Instant done) {
        assertThat(window.finish(from, work, zone)).isEqualTo(done);
    }
}
