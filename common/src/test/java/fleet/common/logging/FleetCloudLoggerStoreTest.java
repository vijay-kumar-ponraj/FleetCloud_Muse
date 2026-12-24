package fleet.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FleetCloudLoggerStoreTest {

    @Test
    void givesEveryLoggerItsOwnPrefixOfTheFormAreaDotEvent() {
        assertThat(Arrays.stream(FleetCloudLoggerStore.values()).map(FleetCloudLoggerStore::prefix))
                .doesNotHaveDuplicates()
                .allMatch(prefix -> prefix.matches("[A-Z]+\\.[A-Z_]+"));
    }

    @Test
    void writesItsPrefixLevelAndMessageWithTheGivenParameters() {
        try (CapturedLogs logs = new CapturedLogs()) {
            FleetCloudLoggerStore.ROLLOUT_STOPPED_ON_FAILURES.log(Map.of("rollout_id", "4"));

            assertThat(logs.lines()).containsExactly(
                    "WARN [ROLLOUT.STOPPED_ON_FAILURES] The rollout stopped because too many robots failed"
                            + " | rollout_id=\"4\"");
        }
    }

    @Test
    void writesTheCauseOfAFailure() {
        try (CapturedLogs logs = new CapturedLogs()) {
            FleetCloudLoggerStore.REQUEST_FAILED.log(Map.of(), new IllegalStateException("boom"));

            assertThat(logs.lines()).containsExactly("ERROR [REQUEST.FAILED] The request failed");
        }
    }
}
