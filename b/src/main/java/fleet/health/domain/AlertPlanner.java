package fleet.health.domain;

import fleet.health.Constants;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Decides which incidents of one robot raise an alert. Incidents with less than ten minutes online
 * between them form a group, which gets at most one alert. An alert that falls inside maintenance is held
 * back to the end of the window, and is sent only if the robot is still offline then.
 */
public final class AlertPlanner {

    /**
     * @param incidents the incidents of one robot, oldest first
     * @param now the instant up to which alerts are due
     */
    public List<Alert> plan(AlertRoute route, List<Incident> incidents, Instant now) {
        List<Alert> alerts = new ArrayList<>();
        Instant onlineSince = null;
        boolean groupAlerted = false;
        for (Incident incident : incidents) {
            if (onlineSince != null && isNewGroup(onlineSince, incident.offlineAt())) {
                groupAlerted = false;
            }
            if (!groupAlerted) {
                Instant due = afterMaintenance(route, incident.offlineAt(), now);
                if (!due.isAfter(now) && incident.isOfflineAt(due)) {
                    alerts.add(new Alert(incident.robotId(), route.accountManagerId(), due));
                    groupAlerted = true;
                }
            }
            onlineSince = incident instanceof Incident.Closed closed ? closed.onlineAt() : null;
        }
        return List.copyOf(alerts);
    }

    private static boolean isNewGroup(Instant onlineSince, Instant offlineAt) {
        return Duration.between(onlineSince, offlineAt).compareTo(Constants.AlertPlanner.NEW_GROUP_AFTER) >= 0;
    }

    /** The first instant from the given one that no window holds. The search stops after now. */
    private static Instant afterMaintenance(AlertRoute route, Instant from, Instant now) {
        Instant due = from;
        while (!due.isAfter(now)) {
            Instant candidate = due;
            Optional<Instant> windowEnd = route.windows().stream()
                    .flatMap(window -> window.endAfter(candidate, route.zone()).stream())
                    .max(Instant::compareTo);
            if (windowEnd.isEmpty()) {
                break;
            }
            due = windowEnd.get();
        }
        return due;
    }
}
