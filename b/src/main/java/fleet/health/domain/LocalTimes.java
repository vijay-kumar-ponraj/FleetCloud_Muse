package fleet.health.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Turns the local time of a robot into an instant. A time that the clocks skip is moved forward. A time
 * that happens twice is read as the one nearest to the previous heartbeat of the robot.
 */
public final class LocalTimes {

    private LocalTimes() {}

    public static Instant toInstant(LocalDateTime local, ZoneId zone) {
        return ZonedDateTime.of(local, zone).toInstant();
    }

    public static Instant toInstant(LocalDateTime local, ZoneId zone, Instant previous) {
        ZonedDateTime first = ZonedDateTime.of(local, zone);
        Instant earlier = first.toInstant();
        Instant later = first.withLaterOffsetAtOverlap().toInstant();
        boolean laterIsNearer = Duration.between(previous, later).abs()
                        .compareTo(Duration.between(previous, earlier).abs())
                < 0;
        return laterIsNearer ? later : earlier;
    }
}
