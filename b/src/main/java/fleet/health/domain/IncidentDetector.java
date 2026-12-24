package fleet.health.domain;

import fleet.health.Constants;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Finds the times a robot was offline, from the heartbeats it sent. */
public final class IncidentDetector {

    /**
     * Returns the incidents of one robot, oldest first.
     *
     * @param heartbeats the times of its heartbeats, in any order and possibly repeated
     * @param now the instant up to which silence counts
     */
    public List<Incident> detect(String robotId, Collection<Instant> heartbeats, Instant now) {
        List<Instant> times = heartbeats.stream().sorted().distinct().toList();
        Stream<Incident> closed = IntStream.range(1, times.size())
                .filter(index -> isTooLong(times.get(index - 1), times.get(index)))
                .mapToObj(index ->
                        new Incident.Closed(robotId, offlineAfter(times.get(index - 1)), times.get(index)));
        Stream<Incident> open = times.stream()
                .skip(Math.max(0, times.size() - 1))
                .filter(last -> isTooLong(last, now))
                .map(last -> new Incident.Open(robotId, offlineAfter(last)));
        return Stream.concat(closed, open).toList();
    }

    private static boolean isTooLong(Instant from, Instant to) {
        return Duration.between(from, to).compareTo(Constants.IncidentDetector.OFFLINE_AFTER) > 0;
    }

    private static Instant offlineAfter(Instant last) {
        return last.plus(Constants.IncidentDetector.OFFLINE_AFTER);
    }
}
