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
