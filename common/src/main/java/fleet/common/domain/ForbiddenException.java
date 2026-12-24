package fleet.common.domain;

/** The caller may read the record but may not make this change. */
public class ForbiddenException extends FleetCloudException {

    public ForbiddenException(String message) {
        super(ErrorKind.FORBIDDEN, message);
    }
}
