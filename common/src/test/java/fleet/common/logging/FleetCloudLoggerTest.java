package fleet.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.event.Level;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class FleetCloudLoggerTest {

    private final CapturedLogs logs = new CapturedLogs();

    @AfterEach
    void stopRecording() {
        logs.close();
    }

    @Test
    void writesThePrefixTheMessageAndTheParametersSortedByName() {
        logger(Map.of("status", "200", "method", "GET")).write();

        assertThat(logs.lines()).containsExactly("WARN [A.B] Done | method=\"GET\" status=\"200\"");
    }

    @Test
    void writesNoSeparatorWithoutParameters() {
        logger(Map.of()).write();

        assertThat(logs.lines()).containsExactly("WARN [A.B] Done");
    }

    @Test
    void keepsAValueOnOneLineSoThatItCannotForgeAnother() {
        logger(Map.of("path", "a\nWARN [A.B] \"forged\" \\")).write();

        assertThat(logs.lines()).containsExactly("WARN [A.B] Done | path=\"a WARN [A.B] \\\"forged\\\" \\\\\"");
    }

    @Test
    void cutsAVeryLongValue() {
        logger(Map.of("path", "x".repeat(600))).write();

        assertThat(logs.lines().getFirst()).endsWith("x".repeat(500) + "...\"").doesNotContain("x".repeat(501));
    }

    @Test
    void doesNotChangeWhenTheCallerChangesTheMapLater() {
        Map<String, String> params = new java.util.HashMap<>(Map.of("id", "1"));
        FleetCloudLogger logger = logger(params);

        params.put("id", "2");

        assertThat(logger.paramMap()).containsEntry("id", "1");
    }

    @Test
    void writesAtOnceAfterCommitWhenThereIsNoTransaction() {
        logger(Map.of()).writeAfterCommit();

        assertThat(logs.lines()).hasSize(1);
    }

    @Test
    void waitsForTheCommitOfATransaction() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            logger(Map.of()).writeAfterCommit();
            assertThat(logs.lines()).isEmpty();

            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);

            assertThat(logs.lines()).hasSize(1);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private static FleetCloudLogger logger(Map<String, String> params) {
        return new FleetCloudLogger("A.B", Level.WARN, "Done", params);
    }
}
