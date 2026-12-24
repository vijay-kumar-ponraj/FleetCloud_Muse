package fleet.releases.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import fleet.common.cli.UsageException;
import fleet.releases.domain.Wave;
import fleet.releases.service.ReleaseService;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PlanCommandTest {

    private final ReleaseService service = mock(ReleaseService.class);
    private final PlanCommand command = new PlanCommand(service);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @Test
    void printsTheWavesAsOneLineOfJson() {
        when(service.plan(Instant.parse("2026-05-02T12:00:00Z")))
                .thenReturn(List.of(new Wave(1, Instant.parse("2026-05-02T13:00:00Z"), List.of("rb-1", "rb-2"))));

        command.run(List.of("2026-05-02T12:00:00Z"), new PrintStream(out));

        assertThat(out.toString(StandardCharsets.UTF_8)).isEqualTo(
                "{\"waves\":[{\"wave\":1,\"starts_at\":\"2026-05-02T13:00:00Z\",\"robots\":[\"rb-1\",\"rb-2\"]}]}\n");
    }

    @ParameterizedTest
    @ValueSource(strings = {"tomorrow", "2026-05-02T12:00:00", "2026-05-02"})
    void rejectsATimeThatIsNotAnInstant(String time) {
        assertThatThrownBy(() -> command.run(List.of(time), new PrintStream(out)))
                .isInstanceOf(UsageException.class);
    }

    @Test
    void rejectsAMissingTime() {
        assertThatThrownBy(() -> command.run(List.of(), new PrintStream(out)))
                .isInstanceOf(UsageException.class);
    }

    @Test
    void isThePlanCommandOfTaskC() {
        assertThat(command.task()).isEqualTo("c");
        assertThat(command.name()).isEqualTo("plan");
    }

    @ParameterizedTest
    @ValueSource(strings = {"+1000000000-12-31T23:59:59Z", "+10000-01-01T00:00:00Z", "1969-12-31T23:59:59Z"})
    void rejectsATimeOutOfRange(String time) {
        assertThatThrownBy(() -> command.run(List.of(time), new PrintStream(out)))
                .isInstanceOf(UsageException.class);
    }
}
