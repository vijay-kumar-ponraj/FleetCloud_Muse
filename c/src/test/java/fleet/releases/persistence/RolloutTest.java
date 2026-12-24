package fleet.releases.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class RolloutTest {

    @Test
    void isOnlyEqualToItselfBeforeItHasAnId() {
        Rollout rollout = new Rollout("r-1", Instant.EPOCH);

        assertThat(rollout).isEqualTo(rollout).isNotEqualTo(new Rollout("r-1", Instant.EPOCH)).isNotEqualTo("other");
    }
}
