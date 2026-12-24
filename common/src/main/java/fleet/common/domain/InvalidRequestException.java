package fleet.common.domain;

/** The request is well formed but breaks a rule. */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
