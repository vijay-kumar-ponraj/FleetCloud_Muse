package fleet.health.domain;

import java.time.Instant;

/** One time a robot was offline. */
public sealed interface Incident {

    String robotId();

    Instant offlineAt();

    default boolean isOfflineAt(Instant instant) {
        return switch (this) {
            case Open open -> !instant.isBefore(open.offlineAt());
            case Closed closed -> !instant.isBefore(closed.offlineAt()) && instant.isBefore(closed.onlineAt());
        };
    }

    record Open(String robotId, Instant offlineAt) implements Incident {}

    record Closed(String robotId, Instant offlineAt, Instant onlineAt) implements Incident {}
}
