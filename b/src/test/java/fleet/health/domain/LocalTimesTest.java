package fleet.health.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class LocalTimesTest {

    private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");
    /** 01:30 happens twice in New York on this night, at 05:30Z and at 06:30Z. */
    private static final LocalDateTime REPEATED = LocalDateTime.parse("2026-11-01T01:30:00");

    @Test
    void usesTheZoneOfTheRobot() {
        assertThat(LocalTimes.toInstant(LocalDateTime.parse("2026-03-08T09:00:00"), ZoneId.of("Asia/Tokyo")))
                .isEqualTo(Instant.parse("2026-03-08T00:00:00Z"));
    }

    @Test
    void takesTheFirstOfARepeatedTimeWhenNothingCameBefore() {
        assertThat(LocalTimes.toInstant(REPEATED, NEW_YORK)).isEqualTo(Instant.parse("2026-11-01T05:30:00Z"));
    }

    @Test
    void takesTheRepeatedTimeNearestToThePreviousHeartbeat() {
        assertThat(LocalTimes.toInstant(REPEATED, NEW_YORK, Instant.parse("2026-11-01T05:29:50Z")))
                .isEqualTo(Instant.parse("2026-11-01T05:30:00Z"));
        assertThat(LocalTimes.toInstant(REPEATED, NEW_YORK, Instant.parse("2026-11-01T06:29:50Z")))
                .isEqualTo(Instant.parse("2026-11-01T06:30:00Z"));
    }

    @Test
    void movesASkippedTimeForward() {
        assertThat(LocalTimes.toInstant(LocalDateTime.parse("2026-03-08T02:30:00"), NEW_YORK))
                .isEqualTo(Instant.parse("2026-03-08T07:30:00Z"));
    }
}
