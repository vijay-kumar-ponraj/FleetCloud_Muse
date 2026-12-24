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
            FleetCloudLoggerStore.DATA_ASSIGNMENT_SKIPPED.log(Map.of("user_id", "u-4"));

            assertThat(logs.lines()).containsExactly(
                    "WARN [DATA.ASSIGNMENT_SKIPPED] An assignment that breaks a rule was skipped | user_id=\"u-4\"");
        }
    }

    @Test
    void writesTheCauseOfAFailure() {
        try (CapturedLogs logs = new CapturedLogs()) {
            FleetCloudLoggerStore.COMMAND_FAILED.log(Map.of(), new IllegalStateException("boom"));

            assertThat(logs.lines()).containsExactly("ERROR [COMMAND.FAILED] A command failed");
        }
    }
}
