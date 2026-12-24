package fleet.common.logging;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;

/**
 * One log line: a prefix to search and count by, a level, a message and named values. It reads
 * {@code [PREFIX] message | name="value"}, with the values sorted by name.
 */
public record FleetCloudLogger(String prefix, Level level, String message, Map<String, String> paramMap) {

    private static final Logger LOG = LoggerFactory.getLogger(FleetCloudLogger.class);

    public FleetCloudLogger {
        paramMap = Collections.unmodifiableMap(new TreeMap<>(paramMap));
    }

    public void write() {
        write(null);
    }

    public void write(Throwable cause) {
        LOG.atLevel(level).setCause(cause).log("{}", line());
    }

    private String line() {
        String head = "[" + prefix + "] " + message;
        return paramMap.isEmpty()
                ? head
                : head + " | " + paramMap.entrySet().stream()
                        .map(param -> param.getKey() + "=\"" + safe(param.getValue()) + "\"")
                        .collect(Collectors.joining(" "));
    }

    /** Keeps a value on one line and inside its quotes, because it may come from a data file or an argument. */
    private static String safe(String value) {
        return value.replaceAll("[\\p{Cc}\\u2028\\u2029]", " ").replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
