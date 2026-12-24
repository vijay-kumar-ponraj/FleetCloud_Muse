package fleet.releases.domain;

import fleet.releases.Constants;
import java.time.Instant;

/** The start times of a rollout that the planner and the database can work with. */
public final class StartTimes {

    private StartTimes() {}

    public static boolean isSupported(Instant start) {
        return !start.isBefore(Constants.StartTimes.EARLIEST) && !start.isAfter(Constants.StartTimes.LATEST);
    }
}
