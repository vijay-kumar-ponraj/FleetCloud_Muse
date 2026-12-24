package fleet.common.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RobotTest {

    private final Store first = new Store("st-1", new Company("co-1", "One"), "North");
    private final Store second = new Store("st-2", new Company("co-2", "Two"), "South");

    @Test
    void takesTheStoreAndCompanyItIsMovedTo() {
        Robot robot = new Robot("rb-1", first, "s-1");

        robot.moveTo(second);
        robot.changeSerial("s-2");

        assertThat(robot.getStore()).isEqualTo(second);
        assertThat(robot.getCompanyId()).isEqualTo("co-2");
        assertThat(robot.getSerial()).isEqualTo("s-2");
    }

    @Test
    void isEqualToARobotWithTheSameId() {
        Robot robot = new Robot("rb-1", first, "s-1");

        assertThat(robot).isEqualTo(robot).isEqualTo(new Robot("rb-1", second, "other"));
        assertThat(robot).isNotEqualTo(new Robot("rb-2", first, "s-1")).isNotEqualTo("rb-1");
    }
}
