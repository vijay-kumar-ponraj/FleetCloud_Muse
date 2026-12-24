package fleet.common.domain;

/** The record does not exist, or the caller may not know that it does. */
public class NotFoundException extends FleetCloudException {

    public NotFoundException(String message) {
        super(ErrorKind.NOT_FOUND, message);
    }
}
