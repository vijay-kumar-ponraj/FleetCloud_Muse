package fleet.releases.domain;

import fleet.releases.Constants;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Splits the robots into waves and works out when each wave starts. */
public final class RolloutPlanner {

    private final DownloadWindow window = new DownloadWindow();

    public List<Wave> plan(List<PlannedRobot> robots, Instant start) {
        List<PlannedRobot> order = spread(robots);
        List<Wave> waves = new ArrayList<>();
        Instant earliest = start;
        int planned = 0;
        for (int percentage : Constants.RolloutPlanner.WAVE_PERCENTAGES) {
            int reached = Math.ceilDiv(order.size() * percentage, Constants.RolloutPlanner.WHOLE_PERCENT);
            if (reached > planned) {
                List<PlannedRobot> members = order.subList(planned, reached);
                Instant startsAt = firstClosedStore(members, earliest);
                waves.add(new Wave(
                        waves.size() + 1,
                        startsAt,
                        members.stream().map(PlannedRobot::id).sorted().toList()));
                earliest = finished(members, startsAt);
                planned = reached;
            }
        }
        return List.copyOf(waves);
    }

    /** Orders the robots so that the first ones are in as many time zones and stores as possible. */
    private static List<PlannedRobot> spread(List<PlannedRobot> robots) {
        List<PlannedRobot> left = new ArrayList<>(robots);
        List<PlannedRobot> order = new ArrayList<>();
        Map<ZoneId, Integer> zones = new HashMap<>();
        Map<String, Integer> stores = new HashMap<>();
        Comparator<PlannedRobot> leastCovered = Comparator
                .<PlannedRobot>comparingInt(robot -> zones.getOrDefault(robot.zone(), 0))
                .thenComparingInt(robot -> stores.getOrDefault(robot.storeId(), 0))
                .thenComparing(PlannedRobot::storeId)
                .thenComparing(PlannedRobot::id);
        while (!left.isEmpty()) {
            PlannedRobot next = left.stream().min(leastCovered).orElseThrow();
            left.remove(next);
            order.add(next);
            zones.merge(next.zone(), 1, Integer::sum);
            stores.merge(next.storeId(), 1, Integer::sum);
        }
        return order;
    }

    private Instant firstClosedStore(List<PlannedRobot> members, Instant from) {
        return members.stream()
                .map(robot -> window.nextOpen(from, robot.zone()))
                .min(Instant::compareTo)
                .orElseThrow();
    }

    /** When every download of a wave is done. The robots of one store download one at a time. */
    private Instant finished(List<PlannedRobot> members, Instant startsAt) {
        Map<String, List<PlannedRobot>> byStore = members.stream()
                .sorted(Comparator.comparing(PlannedRobot::id))
                .collect(Collectors.groupingBy(PlannedRobot::storeId));
        Instant last = startsAt;
        for (List<PlannedRobot> queue : byStore.values()) {
            Instant cursor = startsAt;
            for (PlannedRobot robot : queue) {
                cursor = window.finish(cursor, robot.download(), robot.zone());
            }
            last = cursor.isAfter(last) ? cursor : last;
        }
        return last;
    }
}
