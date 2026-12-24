package fleet.common.cli;

/** The command line arguments are wrong. The message says what was expected. */
public class UsageException extends RuntimeException {

    public UsageException(String message) {
        super(message);
    }
}
