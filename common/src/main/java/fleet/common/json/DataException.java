package fleet.common.json;

/** A data file is missing or cannot be understood. */
public class DataException extends RuntimeException {

    public DataException(String message, Throwable cause) {
        super(message, cause);
    }
}
