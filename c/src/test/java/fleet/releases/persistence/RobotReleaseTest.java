package fleet.releases.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class RobotReleaseTest {

    @Test
    void isEqualToOneWithTheSameId() {
        RobotRelease first = new RobotRelease("rb-1", "co-1", ZoneOffset.UTC, "r-1");

        assertThat(first).isEqualTo(first).isEqualTo(new RobotRelease("rb-1", "co-2", ZoneOffset.UTC, "r-2"));
        assertThat(first).hasSameHashCodeAs(new RobotRelease("rb-1", "co-2", ZoneOffset.UTC, "r-2"));
        assertThat(first).isNotEqualTo(new RobotRelease("rb-2", "co-1", ZoneOffset.UTC, "r-1")).isNotEqualTo("other");
    }
}
