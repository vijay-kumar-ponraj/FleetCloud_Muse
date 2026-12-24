package fleet.releases.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StopRuleTest {

    @ParameterizedTest
    @CsvSource({
        // One failure never stops a rollout, however small the wave.
        "1, 1, false",
        "1, 10, false",
        "2, 10, true",
        // Exactly 5 percent is not more than 5 percent.
        "2, 40, false",
        "3, 40, true",
        "5, 100, false",
        "6, 100, true",
    })
    void stopsWhenMoreThanFivePercentAndAtLeastTwoRobotsFail(long failed, long waveSize, boolean stops) {
        assertThat(StopRule.stops(failed, waveSize)).isEqualTo(stops);
    }
}
