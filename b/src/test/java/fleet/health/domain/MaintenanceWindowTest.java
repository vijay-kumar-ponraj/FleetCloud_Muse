package fleet.health.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MaintenanceWindowTest {

    @ParameterizedTest
    @CsvSource({
        // Tokyo is nine hours ahead. The start is inside the window and the end is not.
        "13:00, 14:00, Asia/Tokyo, 2026-03-08T04:00:00Z, 2026-03-08T05:00:00Z",
        "13:00, 14:00, Asia/Tokyo, 2026-03-08T04:59:59Z, 2026-03-08T05:00:00Z",
        // A window that crosses midnight, on both sides of it.
        "23:00, 01:00, UTC, 2026-03-07T23:30:00Z, 2026-03-08T01:00:00Z",
        "23:00, 01:00, UTC, 2026-03-08T00:30:00Z, 2026-03-08T01:00:00Z",
        // Clocks jump from 02:00 to 03:00, so this window lasts one hour.
        "01:00, 03:00, America/New_York, 2026-03-08T06:30:00Z, 2026-03-08T07:00:00Z",
        // Clocks go back, and the window ends at the second 01:30.
        "01:00, 01:30, America/New_York, 2026-11-01T06:10:00Z, 2026-11-01T06:30:00Z",
    })
    void givesTheEndOfTheWindowThatHoldsAnInstant(
            LocalTime start, LocalTime end, ZoneId zone, Instant instant, Instant windowEnd) {
        assertThat(new MaintenanceWindow(start, end).endAfter(instant, zone)).contains(windowEnd);
    }

    @ParameterizedTest
    @CsvSource({
        "13:00, 14:00, Asia/Tokyo, 2026-03-08T03:59:59Z",
        "13:00, 14:00, Asia/Tokyo, 2026-03-08T05:00:00Z",
        "23:00, 01:00, UTC, 2026-03-08T12:00:00Z",
    })
    void givesNothingOutsideTheWindow(LocalTime start, LocalTime end, ZoneId zone, Instant instant) {
        assertThat(new MaintenanceWindow(start, end).endAfter(instant, zone)).isEmpty();
    }
}
