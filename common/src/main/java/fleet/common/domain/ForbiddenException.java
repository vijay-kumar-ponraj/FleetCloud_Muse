package fleet.common.domain;

/** The caller may read the record but may not make this change. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
