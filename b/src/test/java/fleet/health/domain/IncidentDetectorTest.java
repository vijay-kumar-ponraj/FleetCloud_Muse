package fleet.health.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class IncidentDetectorTest {

    private static final Instant START = Instant.parse("2026-03-08T00:00:00Z");

    private final IncidentDetector detector = new IncidentDetector();

    @Test
    void ignoresAGapOfSixtySeconds() {
        assertThat(detect(60, 0, 59, 119)).isEmpty();
    }

    @Test
    void opensAnIncidentSixtySecondsAfterTheLastHeartbeatOfALongerGap() {
        assertThat(detect(61, 0, 61)).containsExactly(new Incident.Closed("rb-1", at(60), at(61)));
    }

    @Test
    void sortsLateHeartbeatsAndDropsRepeatedOnes() {
        assertThat(detect(100, 100, 0, 50, 50, 0)).isEmpty();
    }

    @Test
    void leavesAnIncidentOpenWhenTheRobotIsSilentAtTheEnd() {
        assertThat(detect(61, 0)).containsExactly(new Incident.Open("rb-1", at(60)));
    }

    @Test
    void hasNoIncidentAfterExactlySixtySilentSecondsAtTheEnd() {
        assertThat(detect(60, 0)).isEmpty();
    }

    @Test
    void hasNoIncidentForARobotThatNeverSentAHeartbeat() {
        assertThat(detect(1000)).isEmpty();
    }

    private List<Incident> detect(long end, long... beats) {
        return detector.detect("rb-1", LongStream.of(beats).mapToObj(IncidentDetectorTest::at).toList(), at(end));
    }

    private static Instant at(long seconds) {
        return START.plusSeconds(seconds);
    }
}
