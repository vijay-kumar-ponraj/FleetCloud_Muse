package fleet.health.service;

import java.time.Instant;
import java.util.List;

/** The answer of the replay, with its fields in the order they are printed. */
public record ReplayReport(List<IncidentLine> incidents, List<AlertLine> alerts) {

    /** An incident that is still open has no online time, which is printed as null. */
    public record IncidentLine(String robotId, Instant offlineAt, Instant onlineAt) {}

    public record AlertLine(String robotId, String to, Instant at) {}
}
