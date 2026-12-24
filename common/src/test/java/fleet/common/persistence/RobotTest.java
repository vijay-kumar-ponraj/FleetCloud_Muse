package fleet.common.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RobotTest {

    private final Store first = new Store("st-1", new Company("co-1", "One"), "North");

    @Test
    void takesTheCompanyOfItsStore() {
        Robot robot = new Robot("rb-1", first, "s-1");

        assertThat(robot.getStore()).isEqualTo(first);
        assertThat(robot.getCompanyId()).isEqualTo("co-1");
        assertThat(robot.getSerial()).isEqualTo("s-1");
    }

    @Test
    void isEqualToARobotWithTheSameId() {
        Robot robot = new Robot("rb-1", first, "s-1");

        assertThat(robot).isEqualTo(robot).isEqualTo(new Robot("rb-1", first, "other"));
        assertThat(robot).isNotEqualTo(new Robot("rb-2", first, "s-1")).isNotEqualTo("rb-1");
    }
}
