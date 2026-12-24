package fleet.releases.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import fleet.common.cli.UsageException;
import fleet.releases.domain.FileChange;
import fleet.releases.service.ReleaseService;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class DiffCommandTest {

    private final ReleaseService service = mock(ReleaseService.class);
    private final DiffCommand command = new DiffCommand(service);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @Test
    void printsOneChangeOnEachLine() {
        when(service.diff("r-1", "r-2")).thenReturn(List.of(
                new FileChange(FileChange.Kind.ADD, "a"),
                new FileChange(FileChange.Kind.CHANGE, "b"),
                new FileChange(FileChange.Kind.REMOVE, "c")));

        command.run(List.of("r-1", "r-2"), new PrintStream(out));

        assertThat(out.toString(StandardCharsets.UTF_8)).isEqualTo("add a\nchange b\nremove c\n");
    }

    @Test
    void rejectsAWrongNumberOfArguments() {
        assertThatThrownBy(() -> command.run(List.of("r-1"), new PrintStream(out)))
                .isInstanceOf(UsageException.class);
    }

    @Test
    void isTheDiffCommandOfTaskC() {
        assertThat(command.task()).isEqualTo("c");
        assertThat(command.name()).isEqualTo("diff");
    }
}
