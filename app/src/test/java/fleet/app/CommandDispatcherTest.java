package fleet.app;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import fleet.common.logging.FleetCloudLogger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.slf4j.LoggerFactory;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fleet.common.cli.Command;
import fleet.common.cli.UsageException;
import fleet.common.json.DataException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CommandDispatcherTest {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private final Logger logger = (Logger) LoggerFactory.getLogger(FleetCloudLogger.class);
    private final ListAppender<ILoggingEvent> logged = new ListAppender<>();

    @BeforeEach
    void recordTheLog() {
        logged.start();
        logger.addAppender(logged);
    }

    @AfterEach
    void stopRecording() {
        logger.detachAppender(logged);
    }

    @Test
    void passesTheRemainingArgumentsToTheNamedCommand() {
        Command check = command("a", "check", (arguments, stream) -> stream.print(String.join(",", arguments)));

        int status = run(List.of(check), "a", "check", "u-1", "read");

        assertThat(status).isZero();
        assertThat(text(out)).isEqualTo("u-1,read");
        assertThat(text(err)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "a missing", "z check"})
    void rejectsAnUnknownOrIncompleteCommand(String line) {
        Command check = command("a", "check", (arguments, stream) -> stream.print("ran"));

        int status = run(List.of(check), line.split(" "));

        assertThat(status).isEqualTo(2);
        assertThat(text(out)).isEmpty();
        assertThat(text(err)).contains("a check");
    }

    @Test
    void reportsWrongArgumentsOnStandardError() {
        Command check = command("a", "check", (arguments, stream) -> {
            throw new UsageException("expected a user id");
        });

        int status = run(List.of(check), "a", "check");

        assertThat(status).isEqualTo(2);
        assertThat(text(out)).isEmpty();
        assertThat(text(err)).contains("expected a user id");
    }

    @Test
    void reportsBadDataOnStandardError() {
        Command check = command("a", "check", (arguments, stream) -> {
            throw new DataException("users.json: duplicate user id u-1");
        });

        int status = run(List.of(check), "a", "check");

        assertThat(status).isEqualTo(1);
        assertThat(text(out)).isEmpty();
        assertThat(text(err)).contains("duplicate user id u-1");
    }

    @Test
    void rejectsTwoCommandsWithTheSameName() {
        Command first = command("a", "check", (arguments, stream) -> {});
        Command second = command("a", "check", (arguments, stream) -> {});

        assertThatThrownBy(() -> new CommandDispatcher(List.of(first, second)))
                .isInstanceOf(IllegalStateException.class);
    }

    private int run(List<Command> commands, String... arguments) {
        return new CommandDispatcher(commands)
                .dispatch(List.of(arguments), new PrintStream(out), new PrintStream(err));
    }

    private static String text(ByteArrayOutputStream stream) {
        return stream.toString(StandardCharsets.UTF_8);
    }

    private static Command command(String task, String name, BiConsumer<List<String>, PrintStream> body) {
        return new Command() {
            @Override
            public String task() {
                return task;
            }

            @Override
            public String name() {
                return name;
            }

            @Override
            public void run(List<String> arguments, PrintStream stream) {
                body.accept(arguments, stream);
            }
        };
    }

    @Test
    void saysThatThereAreNoCommandsWhenNoneExist() {
        int status = run(List.of(), "a", "check");

        assertThat(status).isEqualTo(2);
        assertThat(text(err)).contains("none yet");
    }

    @Test
    void logsACommandThatRanAndOneThatWasRefused() {
        Command check = command("a", "check", (arguments, stream) -> stream.print("ran"));
        Command broken = command("b", "replay", (arguments, stream) -> {
            throw new fleet.common.json.DataException("bad file");
        });
        run(List.of(check, broken), "a", "check");
        run(List.of(check, broken), "b", "replay");
        run(List.of(check, broken), "z", "z");

        assertThat(logLines()).map(line -> line.split(" ")[1]).containsExactly(
                "[COMMAND.RUN]", "[COMMAND.DATA_REFUSED]", "[COMMAND.RUN]", "[COMMAND.UNKNOWN]");
        assertThat(text(err)).contains("bad file");
        assertThat(text(out)).isEqualTo("ran");
    }

    @Test
    void logsAnUnexpectedFailureAndPassesItOn() {
        Command broken = command("a", "check", (arguments, stream) -> {
            throw new IllegalStateException("boom");
        });
        assertThatThrownBy(() -> run(List.of(broken), "a", "check")).hasMessage("boom");

        assertThat(logLines()).anyMatch(line -> line.startsWith("ERROR [COMMAND.FAILED]"));
    }

    /** Each line as its level and text. */
    private List<String> logLines() {
        return logged.list.stream()
                .map(event -> event.getLevel() + " " + event.getFormattedMessage())
                .toList();
    }
}
