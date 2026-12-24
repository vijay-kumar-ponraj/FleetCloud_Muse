package fleet.common.logging;

import fleet.common.Constants;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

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
        LOG.atLevel(level).log("{}", line());
    }

    public void write(Throwable cause) {
        LOG.atLevel(level).setCause(cause).log("{}", line());
    }

    /**
     * Writes once the current transaction has committed, so that a change that is rolled back is not
     * reported as made. Without a transaction it writes at once.
     */
    public void writeAfterCommit() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            write();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                write();
            }
        });
    }

    private String line() {
        String head = "[" + prefix + "] " + message;
        return paramMap.isEmpty()
                ? head
                : head + " | " + paramMap.entrySet().stream()
                        .map(param -> param.getKey() + "=\"" + safe(param.getValue()) + "\"")
                        .collect(Collectors.joining(" "));
    }

    /** Keeps a value on one line and inside its quotes, because it may come from a client. */
    private static String safe(String value) {
        String text = value.length() > Constants.FleetCloudLogger.MAX_VALUE_LENGTH
                ? value.substring(0, Constants.FleetCloudLogger.MAX_VALUE_LENGTH) + Constants.FleetCloudLogger.CUT
                : value;
        return text.replaceAll("[\\p{Cc}\\u2028\\u2029]", " ").replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
