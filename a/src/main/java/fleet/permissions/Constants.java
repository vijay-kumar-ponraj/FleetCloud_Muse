package fleet.permissions;

import java.time.Duration;

/**
 * The constants of the permissions module. A constant that one class owns sits in the nested class of
 * the same name, and a constant that several classes share sits at the top level.
 */
public final class Constants {

    public static final String API_V1 = "/api/v1";
    public static final int DEFAULT_PAGE_SIZE = 50;
    public static final int MAX_PAGE_SIZE = 200;
    public static final int MIN_PAGE_SIZE = 1;
    public static final int MIN_ID_LENGTH = 1;
    public static final int MAX_ID_LENGTH = 64;
    public static final int MAX_NAME_LENGTH = 200;
    /** Room for the longest id after it is encoded. */
    public static final int MAX_CURSOR_LENGTH = 400;
    public static final String NO_SUCH_RECORD = "No such record";
    public static final String NOT_ALLOWED = "You may not change this record";
    public static final String ROLE_PATTERN = "admin|account_manager|company_admin|company_user";

    public static final String ID_TAKEN = "That id is already in use";
    public static final String TASK = "a";

    private Constants() {}

    public static final class CheckCommand {

        public static final String USAGE =
                "Usage: a check <user_id> <read|write> <company|store|robot|user> <id>";
        public static final int ARGUMENT_COUNT = 4;
        public static final int USER_ID_POSITION = 0;
        public static final int ACTION_POSITION = 1;
        public static final int TYPE_POSITION = 2;
        public static final int ID_POSITION = 3;

        private CheckCommand() {}
    }

    public static final class JdbcDataLoader {

        public static final String EMPTY_FILE = "the file is empty";
        public static final String MISSING_RECORD = "a record is missing";
        public static final String UNKNOWN_ROLE = "is not a known role";
        public static final String COMPANY_REQUIRED = "company_id is required for a company role";

        private JdbcDataLoader() {}
    }

    public static final class DevLoginController {

        public static final Duration TOKEN_LIFETIME = Duration.ofHours(1);

        private DevLoginController() {}
    }

    public static final class PrincipalService {

        public static final Duration CACHE_TIME = Duration.ofSeconds(30);
        public static final int CACHE_SIZE = 25_000;

        private PrincipalService() {}
    }

    public static final class VisibleCommand {

        public static final int ARGUMENT_COUNT = 2;
        public static final int USER_ID_POSITION = 0;
        public static final int TYPE_POSITION = 1;

        private VisibleCommand() {}
    }
}
