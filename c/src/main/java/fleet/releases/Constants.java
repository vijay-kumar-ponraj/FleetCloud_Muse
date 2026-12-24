package fleet.releases;

import java.time.LocalTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The constants of the releases module. A constant that one class owns sits in the nested class of the
 * same name, and a constant that several classes share sits at the top level.
 */
public final class Constants {

    public static final String TASK = "c";

    private Constants() {}

    public static final class DownloadWindow {

        public static final LocalTime OPENS = LocalTime.of(22, 0);
        public static final LocalTime CLOSES = LocalTime.of(7, 0);

        private DownloadWindow() {}
    }

    public static final class RolloutPlanner {

        /** The share of the robots that has the release after each wave. */
        public static final List<Integer> WAVE_PERCENTAGES = List.of(1, 10, 50, 100);
        public static final int WHOLE_PERCENT = 100;

        private RolloutPlanner() {}
    }

    public static final class ReleaseService {

        public static final String STORES_FILE = "stores.json";
        public static final String ROBOTS_FILE = "robots.json";
        public static final String RELEASE_FOLDER = "releases";
        public static final String RELEASE_SUFFIX = ".json";
        /** Keeps a release name from pointing outside the release folder. */
        public static final String RELEASE_NAME = "[A-Za-z0-9][A-Za-z0-9._-]*";
        public static final String SHA256 = "[0-9a-f]{64}";
        public static final Pattern TRAILING_NUMBER = Pattern.compile("\\d+$");
        public static final String UNKNOWN_RELEASE = "Unknown release: ";
        public static final String NO_RELEASES = "no release files";
        public static final int BITS_PER_BYTE = 8;
        /** Half of a store uplink, so that the store keeps the other half. */
        public static final long DOWNLOAD_BITS_PER_SECOND = 10_000_000;

        private ReleaseService() {}
    }

    public static final class DiffCommand {

        public static final String NAME = "diff";
        public static final String USAGE = "Usage: c diff <old> <new>";
        public static final int ARGUMENT_COUNT = 2;
        public static final int OLD_POSITION = 0;
        public static final int NEW_POSITION = 1;

        private DiffCommand() {}
    }

    public static final class PlanCommand {

        public static final String NAME = "plan";
        public static final String USAGE = "Usage: c plan <start time, such as 2026-05-02T12:00:00Z>";
        public static final int ARGUMENT_COUNT = 1;
        public static final int START_POSITION = 0;

        private PlanCommand() {}
    }
}
