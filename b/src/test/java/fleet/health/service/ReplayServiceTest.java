package fleet.health.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fleet.common.json.DataException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ReplayServiceTest {

    private static final String STORES = """
            [{"id": "st-1", "company_id": "co-1", "name": "Shinjuku", "account_manager": "u-am-1",
              "maintenance": [{"start": "13:00", "end": "14:00"}]}]""";
    private static final String ROBOTS = """
            [{"id": "rb-1", "store_id": "st-1", "serial": "s-1", "time_zone": "Asia/Tokyo"},
             {"id": "rb-2", "store_id": "st-1", "serial": "s-2", "time_zone": "UTC"}]""";
    private static final String BEATS = """
            {"robot_id": "rb-2", "at": "2026-03-08T00:00:00", "battery": 90, "state": "idle"}
            {"robot_id": "rb-1", "at": "2026-03-08T09:00:00", "battery": 90, "state": "idle"}

            {"robot_id": "rb-1", "at": "2026-03-08T09:05:00", "battery": 89, "state": "driving"}
            {"robot_id": "rb-2", "at": "2026-03-08T00:05:00", "battery": 89, "state": "driving"}
            """;

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @TempDir
    Path folder;

    @Test
    void reportsIncidentsAndAlertsSortedByTimeAndThenRobot() throws IOException {
        ReplayReport report = replay(STORES, ROBOTS, BEATS);

        assertThat(report.incidents()).containsExactly(
                new ReplayReport.IncidentLine(
                        "rb-1", Instant.parse("2026-03-08T00:01:00Z"), Instant.parse("2026-03-08T00:05:00Z")),
                new ReplayReport.IncidentLine(
                        "rb-2", Instant.parse("2026-03-08T00:01:00Z"), Instant.parse("2026-03-08T00:05:00Z")));
        assertThat(report.alerts()).extracting(ReplayReport.AlertLine::robotId).containsExactly("rb-1", "rb-2");
        assertThat(report.alerts()).extracting(ReplayReport.AlertLine::to).containsOnly("u-am-1");
    }

    @Test
    void leavesTheOnlineTimeEmptyForARobotThatStaysSilent() throws IOException {
        String beats = BEATS.replace(
                "{\"robot_id\": \"rb-1\", \"at\": \"2026-03-08T09:05:00\", \"battery\": 89, \"state\": \"driving\"}\n", "");

        assertThat(replay(STORES, ROBOTS, beats).incidents())
                .contains(new ReplayReport.IncidentLine("rb-1", Instant.parse("2026-03-08T00:01:00Z"), null));
    }

    @Test
    void reportsNothingWithoutHeartbeats() throws IOException {
        ReplayReport report = replay(STORES, ROBOTS, "");

        assertThat(report.incidents()).isEmpty();
        assertThat(report.alerts()).isEmpty();
    }

    static Stream<Arguments> badData() {
        return Stream.of(
                Arguments.of("null", ROBOTS, BEATS, "stores.json: the file is empty"),
                Arguments.of(STORES.replace("Shinjuku", "x".repeat(201)), ROBOTS, BEATS, "[0].name"),
                Arguments.of(STORES.replace("{\"start\": \"13:00\", \"end\": \"14:00\"}",
                        "{\"start\": \"13:00\", \"end\": \"14:00\"},".repeat(24)
                                + "{\"start\": \"15:00\", \"end\": \"16:00\"}"),
                        ROBOTS, BEATS, "[0].maintenance"),
                Arguments.of(STORES, ROBOTS.replace("s-1", "s".repeat(65)), BEATS, "[0].serial"),
                Arguments.of(STORES, ROBOTS, BEATS.replaceFirst("idle", "i".repeat(33)), "[0].state"),
                Arguments.of(STORES, "null", BEATS, "robots.json: the file is empty"),
                Arguments.of("[null]", ROBOTS, BEATS, "stores.json: [0]: a record is missing"),
                Arguments.of(STORES.replace("\"u-am-1\"", "\"\""), ROBOTS, BEATS, "[0].accountManager"),
                Arguments.of(STORES.replace("\"14:00\"", "\"13:00\""), ROBOTS, BEATS, "start and end"),
                Arguments.of(STORES.replace("\"start\": \"13:00\", ", ""), ROBOTS, BEATS, "maintenance[0].start"),
                Arguments.of(STORES.replace("\"13:00\"", "\"1 pm\""), ROBOTS, BEATS, "stores.json"),
                Arguments.of(STORES, ROBOTS.replace("Asia/Tokyo", "Mars/Base"), BEATS, "robots.json"),
                Arguments.of(STORES, ROBOTS.replace("\"store_id\": \"st-1\", \"serial\": \"s-2\"",
                        "\"store_id\": \"st-9\", \"serial\": \"s-2\""), BEATS,
                        "robot rb-2 names unknown store st-9"),
                Arguments.of(STORES, ROBOTS.replace("\"rb-2\"", "\"rb-1\""), BEATS, "duplicate robot id rb-1"),
                Arguments.of(STORES, ROBOTS, BEATS.replaceFirst("rb-2", "rb-9"),
                        "heartbeats.jsonl: unknown robot rb-9"),
                Arguments.of(STORES, ROBOTS, BEATS.replaceFirst("90", "101"), "heartbeats.jsonl: [0].battery"),
                Arguments.of(STORES, ROBOTS, BEATS.replaceFirst("2026-03-08T00:00:00", "today"), "at line 1"));
    }

    @ParameterizedTest
    @MethodSource("badData")
    void refusesBadDataAndNamesTheProblem(String stores, String robots, String beats, String problem) {
        assertThatThrownBy(() -> replay(stores, robots, beats))
                .isInstanceOf(DataException.class)
                .hasMessageContaining(problem);
    }

    private ReplayReport replay(String stores, String robots, String beats) throws IOException {
        Path data = Files.createDirectories(folder.resolve("data-b"));
        Files.writeString(data.resolve("stores.json"), stores);
        Files.writeString(data.resolve("robots.json"), robots);
        Files.writeString(data.resolve("heartbeats.jsonl"), beats);
        return new ReplayService(new FleetHealthProperties(folder), VALIDATOR).replay();
    }
}
