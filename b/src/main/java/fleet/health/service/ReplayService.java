package fleet.health.service;

import jakarta.validation.constraints.Size;
import fleet.common.json.CheckedData;
import fleet.common.json.JsonData;
import fleet.health.Constants;
import fleet.health.domain.Alert;
import fleet.health.domain.AlertPlanner;
import fleet.health.domain.AlertRoute;
import fleet.health.domain.Incident;
import fleet.health.domain.IncidentDetector;
import fleet.health.domain.LocalTimes;
import fleet.health.domain.MaintenanceWindow;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

/**
 * Applies the offline and alert rules to the heartbeats in {@code data-b}, in memory. The records below
 * are the only place that depends on the layout of the three files.
 */
@Service
public class ReplayService {

    record StoreRecord(
            @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id,
            @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String companyId,
            @NotBlank @Size(max = fleet.common.Constants.MAX_NAME_LENGTH) String name,
            @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String accountManager,
            @NotNull @Size(max = Constants.MAX_MAINTENANCE_WINDOWS) List<@NotNull @Valid WindowRecord> maintenance) {}

    record WindowRecord(@NotNull LocalTime start, @NotNull LocalTime end) {

        @AssertTrue(message = Constants.ReplayService.SAME_START_AND_END)
        boolean isRange() {
            return start == null || !start.equals(end);
        }
    }

    record RobotRecord(
            @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id, @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String storeId, @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String serial, @NotNull ZoneId timeZone) {}

    record HeartbeatRecord(
            @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String robotId,
            @NotNull LocalDateTime at,
            @NotNull @Min(0) @Max(Constants.MAX_BATTERY) Integer battery,
            @NotBlank @Size(max = Constants.MAX_STATE_LENGTH) String state) {}

    private final FleetHealthProperties properties;
    private final Validator validator;
    private final IncidentDetector detector = new IncidentDetector();
    private final AlertPlanner planner = new AlertPlanner();

    public ReplayService(FleetHealthProperties properties, Validator validator) {
        this.properties = properties;
        this.validator = validator;
    }

    /** The replay ends at the latest heartbeat in the file. */
    public ReplayReport replay() {
        JsonData data = new JsonData(properties.dataFolder().resolve("data-b"));
        List<StoreRecord> stores = checked(Constants.ReplayService.STORES_FILE, data.readList(Constants.ReplayService.STORES_FILE, StoreRecord.class));
        List<RobotRecord> robots = checked(Constants.ReplayService.ROBOTS_FILE, data.readList(Constants.ReplayService.ROBOTS_FILE, RobotRecord.class));
        List<HeartbeatRecord> heartbeats =
                checked(Constants.ReplayService.HEARTBEATS_FILE, data.readLines(Constants.ReplayService.HEARTBEATS_FILE, HeartbeatRecord.class));
        refuseBrokenReferences(stores, robots, heartbeats);

        Map<String, StoreRecord> storesById =
                stores.stream().collect(Collectors.toMap(StoreRecord::id, Function.identity()));
        Map<String, List<Instant>> times = instants(robots, heartbeats);
        Instant end = times.values().stream()
                .flatMap(List::stream)
                .max(Instant::compareTo)
                .orElse(Instant.MIN);

        List<Incident> incidents = new ArrayList<>();
        List<Alert> alerts = new ArrayList<>();
        for (RobotRecord robot : robots) {
            List<Incident> found =
                    detector.detect(robot.id(), times.getOrDefault(robot.id(), List.of()), end);
            incidents.addAll(found);
            alerts.addAll(planner.plan(route(storesById.get(robot.storeId()), robot), found, end));
        }
        return report(incidents, alerts);
    }

    private <T> List<T> checked(String file, List<T> records) {
        List<T> present = CheckedData.present(file, records);
        CheckedData.refuse(file, IntStream.range(0, present.size())
                .boxed()
                .flatMap(index ->
                        CheckedData.violations(validator, "[" + index + "]", present.get(index)).stream())
                .toList());
        return present;
    }

    private static void refuseBrokenReferences(
            List<StoreRecord> stores, List<RobotRecord> robots, List<HeartbeatRecord> heartbeats) {
        var storeIds = stores.stream().map(StoreRecord::id).collect(Collectors.toSet());
        var robotIds = robots.stream().map(RobotRecord::id).collect(Collectors.toSet());
        CheckedData.refuse(Constants.ReplayService.STORES_FILE, CheckedData.duplicates("store", stores, StoreRecord::id));
        CheckedData.refuse(Constants.ReplayService.ROBOTS_FILE, Stream.concat(
                        CheckedData.duplicates("robot", robots, RobotRecord::id).stream(),
                        robots.stream()
                                .filter(robot -> !storeIds.contains(robot.storeId()))
                                .map(robot -> "robot " + robot.id() + " names unknown store " + robot.storeId()))
                .toList());
        CheckedData.refuse(Constants.ReplayService.HEARTBEATS_FILE, heartbeats.stream()
                .map(HeartbeatRecord::robotId)
                .filter(id -> !robotIds.contains(id))
                .distinct()
                .sorted()
                .map(id -> "unknown robot " + id)
                .toList());
    }

    /** The heartbeat times of each robot. The order of the file settles times that happen twice. */
    private static Map<String, List<Instant>> instants(
            List<RobotRecord> robots, List<HeartbeatRecord> heartbeats) {
        Map<String, ZoneId> zones =
                robots.stream().collect(Collectors.toMap(RobotRecord::id, RobotRecord::timeZone));
        Map<String, List<Instant>> times = new HashMap<>();
        for (HeartbeatRecord heartbeat : heartbeats) {
            ZoneId zone = zones.get(heartbeat.robotId());
            List<Instant> seen = times.computeIfAbsent(heartbeat.robotId(), id -> new ArrayList<>());
            seen.add(seen.isEmpty()
                    ? LocalTimes.toInstant(heartbeat.at(), zone)
                    : LocalTimes.toInstant(heartbeat.at(), zone, seen.getLast()));
        }
        return times;
    }

    private static AlertRoute route(StoreRecord store, RobotRecord robot) {
        return new AlertRoute(
                Objects.requireNonNull(store, "store").accountManager(),
                robot.timeZone(),
                store.maintenance().stream()
                        .map(window -> new MaintenanceWindow(window.start(), window.end()))
                        .toList());
    }

    private static ReplayReport report(List<Incident> incidents, List<Alert> alerts) {
        return new ReplayReport(
                incidents.stream()
                        .sorted(Comparator.comparing(Incident::offlineAt).thenComparing(Incident::robotId))
                        .map(incident -> new ReplayReport.IncidentLine(
                                incident.robotId(),
                                incident.offlineAt(),
                                incident instanceof Incident.Closed closed ? closed.onlineAt() : null))
                        .toList(),
                alerts.stream()
                        .sorted(Comparator.comparing(Alert::at).thenComparing(Alert::robotId))
                        .map(alert -> new ReplayReport.AlertLine(alert.robotId(), alert.recipientId(), alert.at()))
                        .toList());
    }
}
