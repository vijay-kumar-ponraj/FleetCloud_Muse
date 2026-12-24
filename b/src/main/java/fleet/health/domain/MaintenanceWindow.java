package fleet.health.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Planned maintenance that repeats every day, in the local time of the store. The start belongs to the
 * window and the end does not.
 */
public record MaintenanceWindow(LocalTime start, LocalTime end) {

    /** The end of the window that holds the instant, if one does. */
    public Optional<Instant> endAfter(Instant instant, ZoneId zone) {
        LocalDate date = LocalDate.ofInstant(instant, zone);
        // The window that started the day before may cross midnight and still be running.
        return Stream.of(date.minusDays(1), date)
                .filter(day -> !instant.isBefore(startOn(day, zone)) && instant.isBefore(endOfStartOn(day, zone)))
                .map(day -> endOfStartOn(day, zone))
                .findFirst();
    }

    private Instant startOn(LocalDate day, ZoneId zone) {
        return ZonedDateTime.of(day, start, zone).toInstant();
    }

    private Instant endOfStartOn(LocalDate day, ZoneId zone) {
        LocalDate endDay = end.isAfter(start) ? day : day.plusDays(1);
        // When the clocks go back, the window lasts until the second time the end comes.
        return ZonedDateTime.of(endDay, end, zone).withLaterOffsetAtOverlap().toInstant();
    }
}
