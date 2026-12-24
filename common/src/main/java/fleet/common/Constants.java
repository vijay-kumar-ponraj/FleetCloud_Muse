package fleet.common;

import java.util.List;

/**
 * The constants of the common module. A constant that one class owns sits in the nested class of the
 * same name, and a constant that several classes share sits at the top level.
 */
public final class Constants {

    public static final String COMPANY_ID_COLUMN = "company_id";
    public static final String BLANK_ID_MESSAGE = "id must not be blank";

    private Constants() {}

    /** An id that a client chooses. It has to fit in a URL path as it is. */
    public static final String ID_PATTERN = "[A-Za-z0-9][A-Za-z0-9._-]*";
    /** Text on one line, with at least one character that is not a space. */
    public static final String LINE_PATTERN = "(?=.*\\S)\\P{Cc}*";
    /** Any text that the database can store, which leaves out the zero character. */
    public static final String STORABLE_PATTERN = "[^\\x00]*";

    public static final int MAX_ID_LENGTH = 64;
    public static final int MAX_NAME_LENGTH = 200;

    public static final class FleetCloudLogger {

        /** Longer values are cut, so that one request cannot fill the log file. */
        public static final int MAX_VALUE_LENGTH = 500;
        public static final String CUT = "...";

        private FleetCloudLogger() {}
    }

    public static final class PageCursor {

        /** Changes when the content of a cursor changes, so that an old cursor is refused. */
        public static final String VERSION = "v1";
        public static final String INVALID = "The cursor is not valid for this list";

        private PageCursor() {}
    }

    public static final class TenantFilter {

        public static final String NAME = "tenant";
        public static final String PARAMETER = "companyIds";
        public static final String ID_CONDITION = "id in (:" + PARAMETER + ")";
        public static final String COMPANY_ID_CONDITION = COMPANY_ID_COLUMN + " in (:" + PARAMETER + ")";
        /** Hibernate cannot bind an empty list, so this id, which no company can have, stands for none. */
        public static final List<String> NO_COMPANY = List.of("");

        private TenantFilter() {}
    }

    public static final class CheckedData {

        public static final String EMPTY_FILE = "the file is empty";
        public static final String MISSING_RECORD = "a record is missing";

        private CheckedData() {}
    }

    public static final class JsonData {

        public static final String CANNOT_READ = "Cannot read ";

        private JsonData() {}
    }
}
