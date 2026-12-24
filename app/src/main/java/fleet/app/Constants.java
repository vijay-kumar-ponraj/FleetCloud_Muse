package fleet.app;

/**
 * The constants of the app module. A constant that one class owns sits in the nested class of the same
 * name.
 */
public final class Constants {

    private Constants() {}

    public static final class ApiExceptionHandler {

        public static final String CONFLICT = "The change conflicts with the current data";
        public static final String UNEXPECTED = "The request could not be handled";
        public static final String INVALID_FIELDS = "Some fields are not valid";

        private ApiExceptionHandler() {}
    }

    public static final class LocalTokenConfig {

        public static final int KEY_BITS = 2048;

        private LocalTokenConfig() {}
    }

    public static final class RequestSizeFilter {

        /** Room for a release of 20,000 files with the longest paths. */
        public static final int MAX_BODY_BYTES = 16 * 1024 * 1024;
        public static final String TOO_LARGE = "The request body is larger than the limit";

        private RequestSizeFilter() {}
    }

    public static final class RequestIdFilter {

        public static final String LOG_KEY = "request_id";
        public static final String HEADER = "X-Request-Id";
        public static final String USER_LOG_KEY = "user_id";
        /** Carries the caller from the security filters back to this one, for the request line. */
        public static final String USER_ATTRIBUTE = "fleet.user_id";

        private RequestIdFilter() {}
    }

    public static final class CommandDispatcher {

        public static final int SUCCESS = 0;
        public static final int DATA_ERROR = 1;
        public static final int USAGE_ERROR = 2;
        public static final String UNKNOWN_COMMAND = "Unknown command: ";
        public static final String AVAILABLE_COMMANDS = "Available commands: ";
        public static final String NO_COMMANDS = "none yet";
        public static final int TASK_POSITION = 0;
        public static final int NAME_POSITION = 1;
        /** The task and the name of a command come first, and its own arguments follow. */
        public static final int COMMAND_WORDS = 2;

        private CommandDispatcher() {}
    }
}
