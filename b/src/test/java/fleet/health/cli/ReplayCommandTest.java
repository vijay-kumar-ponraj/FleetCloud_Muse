package fleet.health.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import fleet.common.cli.UsageException;
import fleet.health.service.ReplayReport;
import fleet.health.service.ReplayService;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReplayCommandTest {

    private final ReplayService service = mock(ReplayService.class);
    private final ReplayCommand command = new ReplayCommand(service);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @Test
    void printsOneLineOfJsonInTheRequiredShape() {
        Instant offline = Instant.parse("2026-05-02T10:14:09Z");
        when(service.replay()).thenReturn(new ReplayReport(
                List.of(new ReplayReport.IncidentLine("rb-12", offline, null)),
                List.of(new ReplayReport.AlertLine("rb-12", "u-am-3", offline))));

        command.run(List.of(), new PrintStream(out));

        assertThat(out.toString(StandardCharsets.UTF_8)).isEqualTo(
                "{\"incidents\":[{\"robot_id\":\"rb-12\",\"offline_at\":\"2026-05-02T10:14:09Z\",\"online_at\":null}],"
                        + "\"alerts\":[{\"robot_id\":\"rb-12\",\"to\":\"u-am-3\",\"at\":\"2026-05-02T10:14:09Z\"}]}\n");
    }

    @Test
    void rejectsArguments() {
        assertThatThrownBy(() -> command.run(List.of("now"), new PrintStream(out)))
                .isInstanceOf(UsageException.class);
    }

    @Test
    void isTheReplayCommandOfTaskB() {
        assertThat(command.task()).isEqualTo("b");
        assertThat(command.name()).isEqualTo("replay");
    }
}
