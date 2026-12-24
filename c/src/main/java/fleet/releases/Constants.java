package fleet.releases;

import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The constants of the releases module. A constant that one class owns sits in the nested class of the
 * same name, and a constant that several classes share sits at the top level.
 */
public final class Constants {

    public static final String TASK = "c";
    public static final String API_V1 = "/api/v1";
    public static final int DEFAULT_PAGE_SIZE = 50;
    public static final int MIN_PAGE_SIZE = 1;
    public static final int MAX_PAGE_SIZE = 200;
    public static final int MAX_PATH_LENGTH = 512;
    /** Room for the longest path after it is encoded. */
    public static final int MAX_CURSOR_LENGTH = 3000;
    public static final int MAX_FILES = 20_000;
    /** Far above a real file, and low enough that the sizes of a release add up without overflow. */
    public static final long MAX_FILE_BYTES = 10_000_000_000L;
    /** Ten times the release of the brief. A robot can still download it in one night. */
    public static final long MAX_RELEASE_BYTES = 20_000_000_000L;
    public static final String RELEASE_TOO_LARGE = "the files of a release add up to at most 20 GB";
    /** A relative path that stays inside the folder of the release. */
    public static final String FILE_PATH = "(?!/)(?!.*(?:^|/)\\.{1,2}(?:/|$))(?!.*//)(?!.*/$)[^\\\\\\p{Cc}]+";
    public static final int MAX_ERROR_LENGTH = 500;
    public static final String NO_SUCH_RECORD = "No such record";
    public static final String NOT_ALLOWED = "You may not change this record";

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

    public static final class StartTimes {

        public static final Instant EARLIEST = Instant.parse("1970-01-01T00:00:00Z");
        public static final Instant LATEST = Instant.parse("9999-12-31T23:59:59Z");
        public static final String OUT_OF_RANGE = "must be between the years 1970 and 9999";

        private StartTimes() {}
    }

    public static final class StopRule {

        public static final int PERCENT = 5;
        public static final int MINIMUM_FAILURES = 2;

        private StopRule() {}
    }

    public static final class ReleaseRegistry {

        public static final int BATCH_SIZE = 100;
        public static final String ID_TAKEN = "That release already exists";
        public static final String REPEATED_PATH = "A release names each path once";

        private ReleaseRegistry() {}
    }

    public static final class RolloutService {

        public static final String ROBOT_LIST = "rollout_robots";
        public static final String FILE_LIST = "rollout_files";
        public static final String ALREADY_RUNNING = "Another rollout is running";
        public static final String NOTHING_TO_DO = "Every registered robot already has this release";
        public static final String ALREADY_COMPLETED = "The rollout has completed";
        public static final String ALREADY_REPORTED = "This robot has already reported";
        public static final String NOT_RUNNING = "The rollout is ";
        public static final String NOT_STARTED = "The rollout has not started. It starts at ";
        public static final String STORE_OPEN = "The store is open. Downloads are allowed from ";
        public static final String WAIT_FOR_STORE = "Robots of a store download one at a time. It is the turn of ";
        public static final String WAIT_FOR_WAVE = "Robots must wait until every robot has reported in wave ";

        private RolloutService() {}
    }

    public static final class ReleaseService {

        public static final String STORES_FILE = "stores.json";
        public static final String ROBOTS_FILE = "robots.json";
        public static final String RELEASE_FOLDER = "releases";
        public static final String RELEASE_SUFFIX = ".json";
        /** Keeps a release name from pointing outside the release folder. */
        public static final String RELEASE_NAME = fleet.common.Constants.ID_PATTERN;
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
