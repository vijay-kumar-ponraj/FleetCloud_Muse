package fleet.common.logging;

import java.util.Map;
import org.slf4j.event.Level;

/** Every log line of the application. A prefix names the area and the event, and never changes. */
public enum FleetCloudLoggerStore {
    DATA_LOADED("DATA.LOADED", Level.INFO, "The data files were loaded"),
    DATA_ASSIGNMENT_SKIPPED("DATA.ASSIGNMENT_SKIPPED", Level.WARN, "An assignment that breaks a rule was skipped"),
    COMMAND_RUN("COMMAND.RUN", Level.INFO, "Command finished"),
    COMMAND_UNKNOWN("COMMAND.UNKNOWN", Level.WARN, "Unknown command"),
    COMMAND_REJECTED("COMMAND.REJECTED", Level.WARN, "The arguments of a command were rejected"),
    COMMAND_DATA_REFUSED("COMMAND.DATA_REFUSED", Level.WARN, "A command refused the data"),
    COMMAND_FAILED("COMMAND.FAILED", Level.ERROR, "A command failed");

    private final String prefix;
    private final Level level;
    private final String message;

    FleetCloudLoggerStore(String prefix, Level level, String message) {
        this.prefix = prefix;
        this.level = level;
        this.message = message;
    }

    public String prefix() {
        return prefix;
    }

    public void log(Map<String, String> paramMap) {
        with(paramMap).write();
    }

    public void log(Map<String, String> paramMap, Throwable cause) {
        with(paramMap).write(cause);
    }

    public void logAfterCommit(Map<String, String> paramMap) {
        with(paramMap).writeAfterCommit();
    }

    private FleetCloudLogger with(Map<String, String> paramMap) {
        return new FleetCloudLogger(prefix, level, message, paramMap);
    }
}
