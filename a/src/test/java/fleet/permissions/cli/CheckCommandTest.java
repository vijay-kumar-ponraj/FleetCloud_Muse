package fleet.permissions.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import fleet.common.cli.UsageException;
import fleet.common.domain.AccessCheck;
import fleet.common.domain.Action;
import fleet.common.domain.ResourceRef;
import fleet.common.domain.ResourceType;
import fleet.permissions.service.DataLoader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CheckCommandTest {

    private final AccessCheck access = mock(AccessCheck.class);
    private final DataLoader loader = mock(DataLoader.class);
    private final CheckCommand command = new CheckCommand(access, loader);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @Test
    void printsAllow() {
        when(access.isAllowed("u-1", Action.WRITE, new ResourceRef(ResourceType.ROBOT, "rb-1")))
                .thenReturn(true);

        command.run(List.of("u-1", "write", "robot", "rb-1"), new PrintStream(out));

        assertThat(out.toString()).isEqualTo("allow\n");
    }

    @Test
    void printsDeny() {
        command.run(List.of("u-1", "read", "store", "st-1"), new PrintStream(out));

        assertThat(out.toString()).isEqualTo("deny\n");
    }

    @ParameterizedTest
    @ValueSource(strings = {"u-1 read robot", "u-1 erase robot rb-1", "u-1 read planet p-1"})
    void rejectsWrongArgumentsBeforeLoadingData(String line) {
        assertThatThrownBy(() -> command.run(List.of(line.split(" ")), new PrintStream(out)))
                .isInstanceOf(UsageException.class);
        verifyNoInteractions(loader);
    }

    @Test
    void rejectsABlankId() {
        assertThatThrownBy(() -> command.run(List.of("u-1", "read", "robot", " "), new PrintStream(out)))
                .isInstanceOf(UsageException.class);
    }

    @Test
    void isTheCheckCommandOfTaskA() {
        assertThat(command.task()).isEqualTo("a");
        assertThat(command.name()).isEqualTo("check");
    }
}
