package fleet.releases.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RolloutPlannerTest {

    private static final Instant NOON = Instant.parse("2026-05-02T12:00:00Z");
    private static final Instant NIGHT = Instant.parse("2026-05-02T22:00:00Z");

    private final RolloutPlanner planner = new RolloutPlanner();

    @Test
    void growsToOneTenFiftyAndOneHundredPercent() {
        List<PlannedRobot> robots = IntStream.range(0, 200)
                .mapToObj(number -> robot("rb-" + (1000 + number), "st-" + number, "UTC", 1))
                .toList();

        assertThat(planner.plan(robots, NOON)).extracting(wave -> wave.robots().size())
                .containsExactly(2, 18, 80, 100);
    }

    @Test
    void leavesOutEmptyWavesAndKeepsTheNumbersInOrder() {
        List<Wave> waves = planner.plan(List.of(robot("rb-1", "st-1", "UTC", 1)), NOON);

        assertThat(waves).containsExactly(new Wave(1, NIGHT, List.of("rb-1")));
    }

    @Test
    void plansNothingWithoutRobots() {
        assertThat(planner.plan(List.of(), NOON)).isEmpty();
    }

    @Test
    void putsDifferentZonesAndStoresInTheEarlyWaves() {
        List<PlannedRobot> robots = List.of(
                robot("rb-1", "st-1", "UTC", 1),
                robot("rb-2", "st-1", "UTC", 1),
                robot("rb-3", "st-2", "UTC", 1),
                robot("rb-4", "st-3", "Asia/Tokyo", 1));

        // One, one, none and two robots at 1, 10, 50 and 100 percent of four.
        assertThat(planner.plan(robots, NOON)).extracting(Wave::robots)
                .containsExactly(List.of("rb-1"), List.of("rb-4"), List.of("rb-2", "rb-3"));
    }

    @Test
    void startsEachWaveWhenOneOfItsStoresIsClosedAfterTheWaveBefore() {
        List<PlannedRobot> robots = List.of(
                robot("rb-1", "st-1", "UTC", 60), robot("rb-2", "st-2", "Asia/Tokyo", 60));

        assertThat(planner.plan(robots, NOON)).extracting(Wave::startsAt)
                // UTC closes at 22:00. Tokyo is open again by then and closes at 13:00 UTC the next day.
                .containsExactly(NIGHT, Instant.parse("2026-05-03T13:00:00Z"));
    }

    @Test
    void downloadsOneRobotAtATimeInAStore() {
        List<PlannedRobot> robots = IntStream.range(0, 6)
                .mapToObj(number -> robot("rb-" + number, "st-1", "UTC", 120))
                .toList();

        // The third wave holds two robots of two hours each, after one robot in each wave before it.
        assertThat(planner.plan(robots, NOON)).extracting(Wave::startsAt)
                .containsExactly(NIGHT, NIGHT.plus(Duration.ofHours(2)), NIGHT.plus(Duration.ofHours(8)));
    }

    private static PlannedRobot robot(String id, String store, String zone, long minutes) {
        return new PlannedRobot(id, store, ZoneId.of(zone), Duration.ofMinutes(minutes));
    }
}
