package fleet.permissions.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import fleet.common.cli.UsageException;
import fleet.permissions.service.DataLoader;
import fleet.permissions.service.VisibilityService;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import org.junit.jupiter.api.Test;

class VisibleCommandTest {

    private final VisibilityService visibility = mock(VisibilityService.class);
    private final DataLoader loader = mock(DataLoader.class);
    private final VisibleCommand command = new VisibleCommand(visibility, loader);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @Test
    void loadsTheDataAndPrintsOneIdPerLine() {
        when(visibility.visibleRobotIds("u-1")).thenReturn(List.of("rb-1", "rb-2"));

        command.run(List.of("u-1", "robot"), new PrintStream(out));

        assertThat(out.toString()).isEqualTo("rb-1\nrb-2\n");
        var order = inOrder(loader, visibility);
        order.verify(loader).load();
        order.verify(visibility).visibleRobotIds("u-1");
    }

    @Test
    void rejectsAnUnsupportedType() {
        assertThatThrownBy(() -> command.run(List.of("u-1", "store"), new PrintStream(out)))
                .isInstanceOf(UsageException.class);
    }

    @Test
    void rejectsAMissingType() {
        assertThatThrownBy(() -> command.run(List.of("u-1"), new PrintStream(out)))
                .isInstanceOf(UsageException.class);
    }

    @Test
    void isTheVisibleCommandOfTaskA() {
        assertThat(command.task()).isEqualTo("a");
        assertThat(command.name()).isEqualTo("visible");
    }
}
