package fleet.health;

import java.time.Duration;

/**
 * The constants of the fleet health module. A constant that one class owns sits in the nested class of
 * the same name, and a constant that several classes share sits at the top level.
 */
public final class Constants {

    public static final String TASK = "b";
    public static final int MAX_BATTERY = 100;
    /** Far more than one store plans in a day. */
    public static final int MAX_MAINTENANCE_WINDOWS = 24;
    public static final int MAX_STATE_LENGTH = 32;

    private Constants() {}

    public static final class IncidentDetector {

        /** A robot is offline when it has been silent for longer than this. */
        public static final Duration OFFLINE_AFTER = Duration.ofSeconds(60);

        private IncidentDetector() {}
    }

    public static final class AlertPlanner {

        /** Outages with less time online than this between them share one alert. */
        public static final Duration NEW_GROUP_AFTER = Duration.ofMinutes(10);

        private AlertPlanner() {}
    }

    public static final class ReplayCommand {

        public static final String NAME = "replay";
        public static final String USAGE = "Usage: b replay";

        private ReplayCommand() {}
    }

    public static final class ReplayService {

        public static final String STORES_FILE = "stores.json";
        public static final String ROBOTS_FILE = "robots.json";
        public static final String HEARTBEATS_FILE = "heartbeats.jsonl";
        public static final String SAME_START_AND_END = "start and end of a window must differ";

        private ReplayService() {}
    }
}
