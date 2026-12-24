package fleet.health.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class AlertPlannerTest {

    private static final Instant LATE = at("23:00");
    private static final MaintenanceWindow NOON = window("12:00", "13:00");

    private final AlertPlanner planner = new AlertPlanner();

    @Test
    void alertsTheAccountManagerWhenTheRobotGoesOffline() {
        assertThat(plan(LATE, List.of(), closed("10:00", "10:05")))
                .containsExactly(new Alert("rb-1", "u-am-1", at("10:00")));
    }

    @Test
    void sendsOneAlertForOutagesLessThanTenMinutesApart() {
        assertThat(times(plan(LATE, List.of(),
                        closed("10:00", "10:05"), closed("10:14", "10:20"), closed("10:29", "10:30"))))
                .containsExactly(at("10:00"));
    }

    @Test
    void alertsAgainAfterTenMinutesOnline() {
        assertThat(times(plan(LATE, List.of(), closed("10:00", "10:05"), closed("10:15", "10:20"))))
                .containsExactly(at("10:00"), at("10:15"));
    }

    @Test
    void sendsNothingForAnOutageThatEndsWithinMaintenance() {
        assertThat(plan(LATE, List.of(NOON), closed("12:10", "12:20"))).isEmpty();
    }

    @Test
    void alertsAtTheEndOfMaintenanceWhenTheRobotIsStillOffline() {
        assertThat(times(plan(LATE, List.of(NOON), closed("12:10", "13:05")))).containsExactly(at("13:00"));
        assertThat(times(plan(LATE, List.of(NOON), open("12:10")))).containsExactly(at("13:00"));
    }

    @Test
    void sendsNothingWhenTheRobotReturnsAsMaintenanceEnds() {
        assertThat(plan(LATE, List.of(NOON), closed("12:10", "13:00"))).isEmpty();
    }

    @Test
    void holdsTheAlertWhileMaintenanceOutlastsTheData() {
        assertThat(plan(at("12:30"), List.of(NOON), open("12:10"))).isEmpty();
    }

    @Test
    void alertsForTheNextOutageOfAGroupThatMaintenanceKeptQuiet() {
        assertThat(times(plan(LATE, List.of(NOON), closed("12:50", "12:55"), closed("13:02", "13:10"))))
                .containsExactly(at("13:02"));
    }

    @Test
    void waitsForTheNextWindowWhenOneFollowsAnother() {
        List<MaintenanceWindow> windows = List.of(NOON, window("13:00", "14:00"));

        assertThat(times(plan(LATE, windows, open("12:10")))).containsExactly(at("14:00"));
    }

    @Test
    void stopsLookingWhenWindowsCoverTheWholeDay() {
        List<MaintenanceWindow> allDay = List.of(window("00:00", "12:00"), window("12:00", "00:00"));

        assertThat(plan(LATE, allDay, open("10:00"))).isEmpty();
    }

    private List<Alert> plan(Instant end, List<MaintenanceWindow> windows, Incident... incidents) {
        return planner.plan(new AlertRoute("u-am-1", ZoneId.of("UTC"), windows), List.of(incidents), end);
    }

    private static List<Instant> times(List<Alert> alerts) {
        return alerts.stream().map(Alert::at).toList();
    }

    private static Incident closed(String offline, String online) {
        return new Incident.Closed("rb-1", at(offline), at(online));
    }

    private static Incident open(String offline) {
        return new Incident.Open("rb-1", at(offline));
    }

    private static MaintenanceWindow window(String start, String end) {
        return new MaintenanceWindow(LocalTime.parse(start), LocalTime.parse(end));
    }

    private static Instant at(String time) {
        return Instant.parse("2026-03-08T" + time + ":00Z");
    }
}
