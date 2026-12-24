package fleet.app;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import ch.qos.logback.classic.util.LogbackMDCAdapter;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks the logging settings that the application ships with. */
class LogFileTest {

    @TempDir
    Path folder;

    @Test
    void writesEveryLineToTheFileAndOnlyErrorsToStandardError() throws Exception {
        Path file = folder.resolve("application-logs.txt");
        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        PrintStream standardError = System.err;
        System.setErr(new PrintStream(errors, true, StandardCharsets.UTF_8));
        LoggerContext context = new LoggerContext();
        try {
            // A context of its own has no holder for the request id until it is given one.
            context.setMDCAdapter(new LogbackMDCAdapter());
            context.putProperty("LOG_FILE", file.toString());
            JoranConfigurator configurator = new JoranConfigurator();
            configurator.setContext(context);
            configurator.doConfigure(getClass().getResource("/logback.xml"));

            context.getLogger("test").info("an ordinary line");
            context.getLogger("test").error("a failure");
        } finally {
            context.stop();
            System.setErr(standardError);
        }

        assertThat(Files.readString(file)).contains("an ordinary line", "a failure");
        assertThat(errors.toString(StandardCharsets.UTF_8))
                .contains("a failure")
                .doesNotContain("an ordinary line");
    }
}
