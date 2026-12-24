package fleet.common.domain;

/** The request is well formed but breaks a rule. */
public class InvalidRequestException extends FleetCloudException {

    public InvalidRequestException(String message) {
        super(ErrorKind.INVALID_REQUEST, message);
    }
}
