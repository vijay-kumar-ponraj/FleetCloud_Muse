package fleet.common.domain;

/** The base of every custom exception in the project. */
public abstract class FleetCloudException extends RuntimeException {

    private final ErrorKind kind;

    protected FleetCloudException(ErrorKind kind, String message) {
        super(message);
        this.kind = kind;
    }

    protected FleetCloudException(ErrorKind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public ErrorKind kind() {
        return kind;
    }
}
