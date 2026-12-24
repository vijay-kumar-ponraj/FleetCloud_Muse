package fleet.common.domain;

/** The change does not fit the current state of the data. */
public class ConflictException extends FleetCloudException {

    public ConflictException(String message) {
        super(ErrorKind.CONFLICT, message);
    }
}
