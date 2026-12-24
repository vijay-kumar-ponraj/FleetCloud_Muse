package fleet.app;

/**
 * The constants of the app module. A constant that one class owns sits in the nested class of the same
 * name.
 */
public final class Constants {

    private Constants() {}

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
