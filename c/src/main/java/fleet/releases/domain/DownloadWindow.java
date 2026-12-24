package fleet.releases.domain;

import fleet.releases.Constants;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** The hours in which a robot may download: while its store is closed, 22:00 to 07:00 local time. */
public final class DownloadWindow {

    /** Whether a robot may download at this moment. */
    public boolean isOpen(Instant instant, ZoneId zone) {
        LocalTime local = instant.atZone(zone).toLocalTime();
        return !local.isBefore(Constants.DownloadWindow.OPENS) || local.isBefore(Constants.DownloadWindow.CLOSES);
    }

    /** The first moment on or after the given one at which the store is closed. */
    public Instant nextOpen(Instant from, ZoneId zone) {
        return isOpen(from, zone)
                ? from
                : ZonedDateTime.of(from.atZone(zone).toLocalDate(), Constants.DownloadWindow.OPENS, zone)
                        .toInstant();
    }

    /**
     * When a download that needs the given time is complete. It stops when the store opens and resumes
     * where it stopped the next night.
     */
    public Instant finish(Instant from, Duration work, ZoneId zone) {
        Instant cursor = nextOpen(from, zone);
        Duration left = work;
        Duration tonight = Duration.between(cursor, closesAt(cursor, zone));
        while (left.compareTo(tonight) > 0) {
            left = left.minus(tonight);
            cursor = nextOpen(closesAt(cursor, zone), zone);
            tonight = Duration.between(cursor, closesAt(cursor, zone));
        }
        return cursor.plus(left);
    }

    /** When the store opens again, for a moment at which it is closed. */
    public Instant closesAt(Instant open, ZoneId zone) {
        ZonedDateTime local = open.atZone(zone);
        LocalDate day = local.toLocalTime().isBefore(Constants.DownloadWindow.CLOSES)
                ? local.toLocalDate()
                : local.toLocalDate().plusDays(1);
        return ZonedDateTime.of(day, Constants.DownloadWindow.CLOSES, zone).toInstant();
    }
}
